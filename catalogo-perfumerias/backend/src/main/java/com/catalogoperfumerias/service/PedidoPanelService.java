package com.catalogoperfumerias.service;

import com.catalogoperfumerias.dto.PedidoResponseDTO;
import com.catalogoperfumerias.dto.PedidoResumenResponseDTO;
import com.catalogoperfumerias.entity.EstadoPedido;
import com.catalogoperfumerias.entity.Pedido;
import com.catalogoperfumerias.exception.ConflictoException;
import com.catalogoperfumerias.exception.RecursoNoEncontradoException;
import com.catalogoperfumerias.mapper.PedidoMapper;
import com.catalogoperfumerias.repository.PagoRepository;
import com.catalogoperfumerias.repository.PedidoRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Locale;

/**
 * Pedidos en el panel: listado, detalle y cambios de estado. La perfumería sale del usuario autenticado (D-021).
 * Va separado de PedidoService (catálogo público) por lo mismo que ProductoService y ProductoPublicoService:
 * otras reglas y otros datos (acá sí se ven los del comprador).
 */
@Service
public class PedidoPanelService {

    private final PedidoRepository pedidoRepository;
    private final PagoRepository pagoRepository;
    private final PedidoMapper pedidoMapper;
    private final Clock reloj;

    public PedidoPanelService(PedidoRepository pedidoRepository, PagoRepository pagoRepository,
                              PedidoMapper pedidoMapper, Clock reloj) {
        this.pedidoRepository = pedidoRepository;
        this.pagoRepository = pagoRepository;
        this.pedidoMapper = pedidoMapper;
        this.reloj = reloj;
    }

    /** Página y orden los arma el controller (D-025). estado es opcional: null trae todos. */
    @Transactional(readOnly = true)
    public Page<PedidoResumenResponseDTO> listar(Long perfumeriaId, EstadoPedido estado, Pageable pageable) {
        Page<Pedido> pedidos = estado == null
                ? pedidoRepository.findByPerfumeriaId(perfumeriaId, pageable)
                : pedidoRepository.findByPerfumeriaIdAndEstado(perfumeriaId, estado, pageable);
        return pedidos.map(pedidoMapper::aResumen);
    }

    @Transactional(readOnly = true)
    public PedidoResponseDTO obtener(Long id, Long perfumeriaId) {
        return pedidoRepository.findByIdAndPerfumeriaId(id, perfumeriaId)
                .map(pedido -> detalle(pedido, perfumeriaId))
                .orElseThrow(() -> new RecursoNoEncontradoException("Pedido", id));
    }

    /**
     * Solo los cambios que admite el diagrama para el admin (EstadoPedido.admiteCambioDelAdminA); cualquier otro → 409.
     * El pedido se lee bloqueado (buscarParaActualizar) para no pisarse con el webhook de Mercado Pago.
     * No toca el stock: cancelar un pedido sin pagar no tiene nada que devolver (D-017), y al resolver una revisión
     * el admin ajusta el stock a mano, porque sabe si consiguió el producto aparte.
     */
    @Transactional
    public PedidoResponseDTO cambiarEstado(Long id, EstadoPedido destino, Long perfumeriaId) {
        Pedido pedido = pedidoRepository.buscarParaActualizar(id, perfumeriaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Pedido", id));
        EstadoPedido actual = pedido.getEstado();
        if (!actual.admiteCambioDelAdminA(destino)) {
            throw new ConflictoException("Un pedido " + nombre(actual) + " no se puede pasar a " + nombre(destino));
        }
        pedido.setEstado(destino);
        // Desde REQUIERE_REVISION el pago ya estaba aprobado: el pedido queda pagado desde que el admin lo resuelve.
        if (destino == EstadoPedido.PAGADO && pedido.getPagadoEn() == null) {
            pedido.setPagadoEn(LocalDateTime.now(reloj));
        }
        return detalle(pedido, perfumeriaId);
    }

    /** Los pagos se piden aparte y no con el pedido: el listado del panel no los necesita. */
    private PedidoResponseDTO detalle(Pedido pedido, Long perfumeriaId) {
        return pedidoMapper.aResponse(pedido,
                pagoRepository.findByPedidoIdAndPerfumeriaIdOrderByIdAsc(pedido.getId(), perfumeriaId));
    }

    /** PENDIENTE_PAGO → "pendiente pago": el mensaje se lee en el panel. */
    private static String nombre(EstadoPedido estado) {
        return estado.name().toLowerCase(Locale.ROOT).replace('_', ' ');
    }
}
