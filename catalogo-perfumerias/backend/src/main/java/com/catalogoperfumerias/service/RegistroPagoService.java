package com.catalogoperfumerias.service;

import com.catalogoperfumerias.entity.EstadoPago;
import com.catalogoperfumerias.entity.EstadoPedido;
import com.catalogoperfumerias.entity.ItemPedido;
import com.catalogoperfumerias.entity.Pago;
import com.catalogoperfumerias.entity.Pedido;
import com.catalogoperfumerias.entity.Producto;
import com.catalogoperfumerias.repository.PagoRepository;
import com.catalogoperfumerias.repository.PedidoRepository;
import com.catalogoperfumerias.repository.ProductoRepository;
import com.catalogoperfumerias.service.ClienteMercadoPago.PagoMercadoPago;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

/**
 * Lo que hace el webhook con un pago ya consultado a Mercado Pago (modelo-datos.md, pasos 3.3 a 3.5; D-016, D-017):
 * guarda el pago y, si corresponde, cambia el estado del pedido y descuenta el stock. Todo en una transacción.
 *
 * Idempotente: el pedido se bloquea primero (SELECT ... FOR UPDATE), así que dos avisos del mismo pago se procesan
 * uno detrás del otro. El segundo encuentra el pago ya guardado (mp_pago_id único) y el pedido fuera de
 * PENDIENTE_PAGO, y no descuenta stock otra vez.
 */
@Service
public class RegistroPagoService {

    private static final Logger log = LoggerFactory.getLogger(RegistroPagoService.class);

    /** Estados en los que un pago aprobado todavía cambia el pedido (modelo-datos.md, "Estados del pedido"). */
    private static final Set<EstadoPedido> ESPERAN_PAGO =
            EnumSet.of(EstadoPedido.PENDIENTE_PAGO, EstadoPedido.VENCIDO, EstadoPedido.CANCELADO);

    /** Estados desde los que un reembolso o contracargo pasa el pedido a REEMBOLSADO. */
    private static final Set<EstadoPedido> ADMITEN_REEMBOLSO =
            EnumSet.of(EstadoPedido.PAGADO, EstadoPedido.REQUIERE_REVISION);

    private final PedidoRepository pedidoRepository;
    private final PagoRepository pagoRepository;
    private final ProductoRepository productoRepository;
    private final Clock reloj;

    public RegistroPagoService(PedidoRepository pedidoRepository,
                               PagoRepository pagoRepository,
                               ProductoRepository productoRepository,
                               Clock reloj) {
        this.pedidoRepository = pedidoRepository;
        this.pagoRepository = pagoRepository;
        this.productoRepository = productoRepository;
        this.reloj = reloj;
    }

    /**
     * @param perfumeriaId la perfumería del webhook: el pedido se busca solo en ella
     * @param pagoMp       el pago tal como lo devolvió la API de Mercado Pago, nunca el body del aviso
     */
    @Transactional
    public void registrar(Long perfumeriaId, PagoMercadoPago pagoMp) {
        String codigo = pagoMp.referenciaExterna();
        // Primero el bloqueo del pedido: después de esperarlo, la búsqueda del pago ya ve lo que guardó un aviso
        // anterior del mismo pago.
        Optional<Pedido> encontrado = codigo == null || codigo.isBlank()
                ? Optional.empty()
                : pedidoRepository.buscarPorCodigoParaActualizar(codigo, perfumeriaId);
        if (encontrado.isEmpty()) {
            // Un pago que no es de un pedido de esta perfumería: reintentar no lo arregla (D-038).
            log.warn("Pago {} de Mercado Pago sin un pedido de la perfumería {} (referencia {}): no se procesa",
                    pagoMp.id(), perfumeriaId, codigo);
            return;
        }
        Pedido pedido = encontrado.get();

        Optional<Pago> guardado = pagoRepository.findByMpPagoId(pagoMp.id());
        if (guardado.isPresent() && !guardado.get().getPedido().getId().equals(pedido.getId())) {
            // mp_pago_id es único: un pago ya guardado para otro pedido no puede pasar a ser de este.
            log.error("Pago {} de Mercado Pago ya registrado en otro pedido; ahora apunta al pedido {}: no se procesa",
                    pagoMp.id(), pedido.getCodigo());
            return;
        }
        boolean yaEstabaAprobado = guardado.map(pago -> pago.getEstado() == EstadoPago.APROBADO).orElse(false);
        Pago pago = guardado.orElseGet(() -> nuevoPago(pedido, pagoMp.id()));
        actualizar(pago, pagoMp);
        pagoRepository.save(pago);

        switch (pago.getEstado()) {
            case APROBADO -> aplicarAprobado(pedido, pago, yaEstabaAprobado);
            case REEMBOLSADO, CONTRACARGO -> aplicarDevolucion(pedido, pago);
            // Pendiente, en proceso, rechazado...: el pedido no cambia y el comprador puede reintentar hasta que vence.
            default -> log.info("Pago {} del pedido {} en estado {}: el pedido sigue {}",
                    pago.getMpPagoId(), pedido.getCodigo(), pago.getEstado(), pedido.getEstado());
        }
    }

    private void aplicarAprobado(Pedido pedido, Pago pago, boolean yaEstabaAprobado) {
        if (!ESPERAN_PAGO.contains(pedido.getEstado())) {
            if (yaEstabaAprobado) {
                // El mismo aviso otra vez: ya se procesó.
                log.info("Pago {} del pedido {} ya procesado", pago.getMpPagoId(), pedido.getCodigo());
            } else {
                // Otro pago aprobado para un pedido ya resuelto (por ejemplo, pagó en dos pestañas): queda guardado
                // y el admin lo ve en el detalle del pedido para reembolsarlo.
                log.warn("Pago {} aprobado para el pedido {}, que ya estaba {}: revisar si hay que reembolsarlo",
                        pago.getMpPagoId(), pedido.getCodigo(), pedido.getEstado());
            }
            return;
        }
        if (pedido.getEstado() == EstadoPedido.CANCELADO) {
            // El admin lo canceló mientras el comprador pagaba: decide él si lo entrega o lo reembolsa.
            pasarARevision(pedido, pago, "el pedido estaba cancelado");
            return;
        }
        if (pago.getMonto().compareTo(pedido.getTotal()) != 0) {
            pasarARevision(pedido, pago, "el monto (" + pago.getMonto() + ") no coincide con el total ("
                    + pedido.getTotal() + ")");
            return;
        }
        if (!descontarStock(pedido)) {
            pasarARevision(pedido, pago, "no alcanza el stock");
            return;
        }
        pedido.setEstado(EstadoPedido.PAGADO);
        pedido.setPagadoEn(LocalDateTime.now(reloj));
        log.info("Pedido {} pagado con el pago {}", pedido.getCodigo(), pago.getMpPagoId());
    }

    /**
     * Todo o nada (D-017): bloquea los productos del pedido, verifica que alcance el stock de todos y recién ahí
     * descuenta.
     *
     * @return false si algún producto no alcanza; en ese caso no se descontó nada
     */
    private boolean descontarStock(Pedido pedido) {
        // Ordenado por producto, igual que el bloqueo: los UPDATE siguen el mismo orden.
        // Un producto va una sola vez por pedido (UNIQUE pedido_id, producto_id).
        Map<Long, Integer> cantidades = new TreeMap<>();
        for (ItemPedido item : pedido.getItems()) {
            cantidades.put(item.getProducto().getId(), item.getCantidad());
        }
        List<Producto> productos = productoRepository.bloquearParaDescontar(
                cantidades.keySet(), pedido.getPerfumeria().getId());
        boolean alcanza = productos.size() == cantidades.size()
                && productos.stream().allMatch(producto -> producto.getStock() >= cantidades.get(producto.getId()));
        if (!alcanza) {
            return false;
        }
        cantidades.forEach((productoId, cantidad) -> {
            if (productoRepository.descontarStock(productoId, cantidad) != 1) {
                // No debería pasar con los productos bloqueados. Si pasa, la excepción deshace toda la transacción
                // (también lo ya descontado) y Mercado Pago reintenta el aviso.
                throw new IllegalStateException("No se pudo descontar el stock del producto " + productoId
                        + " del pedido " + pedido.getCodigo());
            }
        });
        return true;
    }

    private void aplicarDevolucion(Pedido pedido, Pago pago) {
        if (!ADMITEN_REEMBOLSO.contains(pedido.getEstado())) {
            // Por ejemplo, un contracargo de un pedido ya entregado: el pago queda guardado y el admin lo ve.
            log.warn("Pago {} {} para el pedido {}, que está {}: el pedido no cambia",
                    pago.getMpPagoId(), pago.getEstado(), pedido.getCodigo(), pedido.getEstado());
            return;
        }
        // Sin devolver stock (D-017): el producto pudo haberse entregado; el admin lo ajusta a mano.
        pedido.setEstado(EstadoPedido.REEMBOLSADO);
        log.info("Pedido {} reembolsado ({} del pago {})", pedido.getCodigo(), pago.getEstado(), pago.getMpPagoId());
    }

    private static void pasarARevision(Pedido pedido, Pago pago, String motivo) {
        pedido.setEstado(EstadoPedido.REQUIERE_REVISION);
        log.warn("Pedido {} requiere revisión: pago {} aprobado, pero {}", pedido.getCodigo(), pago.getMpPagoId(), motivo);
    }

    private static Pago nuevoPago(Pedido pedido, String mpPagoId) {
        Pago pago = new Pago();
        pago.setPerfumeria(pedido.getPerfumeria());
        pago.setPedido(pedido);
        pago.setMpPagoId(mpPagoId);
        return pago;
    }

    private void actualizar(Pago pago, PagoMercadoPago pagoMp) {
        pago.setEstado(pagoMp.estado());
        pago.setEstadoDetalle(pagoMp.estadoDetalle());
        pago.setMonto(pagoMp.monto());
        pago.setMedioPago(pagoMp.medioPago());
        pago.setAprobadoEn(pagoMp.aprobadoEn() == null
                ? null
                : pagoMp.aprobadoEn().atZoneSameInstant(reloj.getZone()).toLocalDateTime());
    }
}
