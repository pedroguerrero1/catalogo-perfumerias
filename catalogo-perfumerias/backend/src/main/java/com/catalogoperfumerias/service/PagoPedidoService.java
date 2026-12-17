package com.catalogoperfumerias.service;

import com.catalogoperfumerias.dto.PagoPedidoResponseDTO;
import com.catalogoperfumerias.entity.EstadoPedido;
import com.catalogoperfumerias.entity.ItemPedido;
import com.catalogoperfumerias.entity.Pedido;
import com.catalogoperfumerias.exception.ConflictoException;
import com.catalogoperfumerias.exception.RecursoNoEncontradoException;
import com.catalogoperfumerias.repository.PedidoRepository;
import com.catalogoperfumerias.service.ClienteMercadoPago.ItemPreferencia;
import com.catalogoperfumerias.service.ClienteMercadoPago.NuevaPreferencia;
import com.catalogoperfumerias.service.ClienteMercadoPago.Preferencia;
import com.catalogoperfumerias.service.CredencialesMercadoPagoService.ParaCobrar;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

/**
 * Pagar un pedido con Checkout Pro (D-016, D-038): crea la preferencia en Mercado Pago, o reutiliza la que ya tiene,
 * y devuelve la URL a la que el navegador manda al comprador. No confirma ningún pago: eso lo hace solo el webhook.
 *
 * Tres pasos, y la llamada a Mercado Pago queda fuera de toda transacción: así una demora de Mercado Pago
 * no deja una conexión a la base tomada, y si Mercado Pago falla, el pedido sigue intacto y se puede reintentar.
 * Por eso las transacciones son explícitas (TransactionOperations) y no un @Transactional en el método entero.
 */
@Service
public class PagoPedidoService {

    private final PerfumeriaService perfumeriaService;
    private final PedidoRepository pedidoRepository;
    private final CredencialesMercadoPagoService credencialesService;
    private final ClienteMercadoPago clienteMercadoPago;
    private final TransactionOperations transacciones;
    private final Clock reloj;
    private final String urlSitio;
    private final String urlApiPublica;

    public PagoPedidoService(PerfumeriaService perfumeriaService,
                             PedidoRepository pedidoRepository,
                             CredencialesMercadoPagoService credencialesService,
                             ClienteMercadoPago clienteMercadoPago,
                             TransactionOperations transacciones,
                             Clock reloj,
                             @Value("${sitio.url}") String urlSitio,
                             @Value("${mercadopago.url-api-publica}") String urlApiPublica) {
        this.perfumeriaService = perfumeriaService;
        this.pedidoRepository = pedidoRepository;
        this.credencialesService = credencialesService;
        this.clienteMercadoPago = clienteMercadoPago;
        this.transacciones = transacciones;
        this.reloj = reloj;
        this.urlSitio = sinBarraFinal(urlSitio);
        this.urlApiPublica = sinBarraFinal(urlApiPublica);
    }

    /** Lo que se leyó de la base en el primer paso: alcanza para hablar con Mercado Pago sin volver a la base. */
    private record PagoAPreparar(Long pedidoId, String preferenciaExistente, NuevaPreferencia nueva, ParaCobrar credenciales) {
    }

    /**
     * @throws RecursoNoEncontradoException perfumería inexistente o inactiva, o código que no es de esa perfumería
     * @throws ConflictoException           el pedido ya no espera pago (pagado, vencido, cancelado...) o la perfumería
     *                                      no tiene pagos habilitados
     * @throws com.catalogoperfumerias.exception.ServicioPagosException Mercado Pago falló (502)
     */
    public PagoPedidoResponseDTO iniciarPago(String slugPerfumeria, String codigo) {
        // 1. Leer y validar, en una transacción (los items del pedido y el token se leen juntos).
        PagoAPreparar pago = transacciones.execute(estado -> preparar(slugPerfumeria, codigo));

        // 2. Mercado Pago, sin transacción abierta.
        String token = pago.credenciales().accessToken();
        if (pago.preferenciaExistente() != null) {
            return new PagoPedidoResponseDTO(
                    clienteMercadoPago.obtenerPreferencia(pago.preferenciaExistente(), token).urlPago());
        }
        Preferencia creada = clienteMercadoPago.crearPreferencia(pago.nueva(), token);

        // 3. Guardar el id, en otra transacción. Si dos pestañas pagan a la vez, queda la primera (ver el repositorio):
        // la otra preferencia igual sirve, apunta al mismo pedido y vence a la misma hora.
        transacciones.executeWithoutResult(estado -> pedidoRepository.guardarPreferencia(pago.pedidoId(), creada.id()));
        return new PagoPedidoResponseDTO(creada.urlPago());
    }

    private PagoAPreparar preparar(String slugPerfumeria, String codigo) {
        Long perfumeriaId = perfumeriaService.obtenerIdPublico(slugPerfumeria);
        // Mismo criterio que la página del pedido: el código se busca dentro de la perfumería del slug.
        Pedido pedido = pedidoRepository.findByCodigoAndPerfumeriaId(codigo.strip().toUpperCase(Locale.ROOT), perfumeriaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Pedido no encontrado: " + codigo));

        // El vencimiento también se mira por hora: la tarea programada pasa a VENCIDO cada tanto, no en el instante.
        LocalDateTime ahora = LocalDateTime.now(reloj);
        if (pedido.getEstado() != EstadoPedido.PENDIENTE_PAGO || !pedido.getVenceEn().isAfter(ahora)) {
            throw new ConflictoException("El pedido ya no se puede pagar");
        }
        ParaCobrar credenciales = credencialesService.paraCobrar(perfumeriaId)
                .orElseThrow(() -> new ConflictoException("Esta perfumería no tiene compras online habilitadas"));

        return new PagoAPreparar(pedido.getId(), pedido.getMpPreferenciaId(),
                nuevaPreferencia(pedido, slugPerfumeria, perfumeriaId), credenciales);
    }

    /**
     * Los datos de la preferencia salen del pedido guardado (precios de la base), nunca del navegador.
     * Mercado Pago solo acepta HTTPS para avisar pagos y volver solo al sitio: en desarrollo local (http://localhost)
     * la preferencia sale sin webhook y el comprador vuelve con el botón "Volver al sitio" (D-038, webhook en la Etapa 15).
     */
    private NuevaPreferencia nuevaPreferencia(Pedido pedido, String slugPerfumeria, Long perfumeriaId) {
        List<ItemPreferencia> items = pedido.getItems().stream().map(PagoPedidoService::aItem).toList();
        // source_news=webhooks: Mercado Pago avisa solo por webhook (con firma), no además por el sistema viejo (IPN).
        String urlNotificacion = esHttps(urlApiPublica)
                ? urlApiPublica + "/api/publico/webhooks/mercadopago/" + perfumeriaId + "?source_news=webhooks"
                : null;
        String urlRetorno = urlSitio + "/" + slugPerfumeria + "/pedido/" + pedido.getCodigo();
        return new NuevaPreferencia(
                pedido.getCodigo(),
                items,
                pedido.getVenceEn().atZone(reloj.getZone()).toOffsetDateTime(),
                urlNotificacion,
                urlRetorno,
                esHttps(urlSitio));
    }

    /** "Sauvage 100 ml": el nombre y los mililitros copiados al pedido, lo que se cobró. */
    private static ItemPreferencia aItem(ItemPedido item) {
        return new ItemPreferencia(
                item.getProducto().getId().toString(),
                item.getNombreProducto() + " " + item.getMililitros() + " ml",
                item.getCantidad(),
                item.getPrecioUnitario());
    }

    private static boolean esHttps(String url) {
        return url.startsWith("https://");
    }

    private static String sinBarraFinal(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
