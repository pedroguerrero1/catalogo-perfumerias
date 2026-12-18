package com.catalogoperfumerias.service;

import com.catalogoperfumerias.entity.EstadoPago;
import com.catalogoperfumerias.exception.ServicioPagosException;
import com.mercadopago.client.payment.PaymentClient;
import com.mercadopago.client.preference.PreferenceBackUrlsRequest;
import com.mercadopago.client.preference.PreferenceClient;
import com.mercadopago.client.preference.PreferenceItemRequest;
import com.mercadopago.client.preference.PreferencePaymentMethodsRequest;
import com.mercadopago.client.preference.PreferencePaymentTypeRequest;
import com.mercadopago.client.preference.PreferenceRequest;
import com.mercadopago.core.MPRequestOptions;
import com.mercadopago.exceptions.MPApiException;
import com.mercadopago.exceptions.MPException;
import com.mercadopago.resources.payment.Payment;
import com.mercadopago.resources.preference.Preference;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

/**
 * La única clase que conoce el SDK de Mercado Pago (D-038). El resto del backend habla con records propios,
 * así los services se prueban con Mockito y ningún test llama a Mercado Pago.
 *
 * El access token se pasa en cada llamada (MPRequestOptions), nunca con MercadoPagoConfig.setAccessToken:
 * esa configuración es estática, y con dos perfumerías cobrando a la vez una podría usar la cuenta de la otra.
 * El SDK no loguea nada por defecto (nivel OFF), así que el token tampoco termina en los logs.
 */
@Component
public class ClienteMercadoPago {

    /** Las perfumerías cobran en pesos. */
    static final String MONEDA = "ARS";

    /**
     * Sin medios de pago en efectivo (D-016): "ticket" (Rapipago, Pago Fácil) y "atm" (cajero) se acreditan
     * horas o días después, cuando el pedido ya venció.
     */
    static final List<String> TIPOS_DE_PAGO_EXCLUIDOS = List.of("ticket", "atm");

    /** 10 s: el comprador está esperando para ir a pagar. Por defecto el SDK espera 20 s. */
    private static final int TIMEOUT_MS = 10_000;

    /** Mercado Pago responde 404 cuando el pago no existe en la cuenta del token. */
    private static final int NO_ENCONTRADO = 404;

    private final PreferenceClient preferencias = new PreferenceClient();
    private final PaymentClient pagos = new PaymentClient();

    /** Un producto del pedido, con el precio que se le cobra. */
    public record ItemPreferencia(String id, String titulo, int cantidad, BigDecimal precioUnitario) {
    }

    /**
     * Lo que se manda a Checkout Pro.
     *
     * @param referenciaExterna el código del pedido: Mercado Pago lo devuelve en cada pago (external_reference)
     * @param venceEn           después de esta hora la preferencia no acepta pagos (la misma que el pedido)
     * @param urlNotificacion   la URL del webhook, o null si no hay una URL pública con HTTPS (desarrollo local)
     * @param urlRetorno        a dónde vuelve el comprador después de pagar (o de cancelar)
     * @param volverSolo        auto_return: vuelve solo después de un pago aprobado, sin tocar "Volver al sitio"
     */
    public record NuevaPreferencia(String referenciaExterna,
                                   List<ItemPreferencia> items,
                                   OffsetDateTime venceEn,
                                   String urlNotificacion,
                                   String urlRetorno,
                                   boolean volverSolo) {
    }

    /** Una preferencia creada: su id y la URL de Checkout Pro a la que se redirige al comprador. */
    public record Preferencia(String id, String urlPago) {
    }

    /**
     * Un pago tal como lo informa la API de Mercado Pago: lo único en lo que confía el webhook (D-016).
     *
     * @param referenciaExterna el código del pedido que se mandó en la preferencia (puede faltar en un pago ajeno)
     * @param aprobadoEn        null si el pago no se aprobó
     */
    public record PagoMercadoPago(String id,
                                  EstadoPago estado,
                                  String estadoDetalle,
                                  BigDecimal monto,
                                  String medioPago,
                                  OffsetDateTime aprobadoEn,
                                  String referenciaExterna) {
    }

    public Preferencia crearPreferencia(NuevaPreferencia nueva, String accessToken) {
        try {
            return aPreferencia(preferencias.create(armarPedido(nueva), opciones(accessToken)));
        } catch (MPApiException e) {
            throw new ServicioPagosException("Mercado Pago rechazó la preferencia (HTTP " + e.getStatusCode() + ")", e);
        } catch (MPException e) {
            throw new ServicioPagosException("No se pudo conectar con Mercado Pago para crear la preferencia", e);
        }
    }

    /** Para volver a mandar al comprador a una preferencia ya creada (D-038): Mercado Pago tiene su URL. */
    public Preferencia obtenerPreferencia(String id, String accessToken) {
        try {
            return aPreferencia(preferencias.get(id, opciones(accessToken)));
        } catch (MPApiException e) {
            throw new ServicioPagosException("Mercado Pago rechazó la consulta de la preferencia (HTTP "
                    + e.getStatusCode() + ")", e);
        } catch (MPException e) {
            throw new ServicioPagosException("No se pudo conectar con Mercado Pago para consultar la preferencia", e);
        }
    }

    /**
     * Consulta un pago con el token de la perfumería (webhook, D-038). Con ese token Mercado Pago solo devuelve
     * pagos cobrados en su cuenta.
     *
     * @return vacío si el pago no existe en esa cuenta: reintentar no lo va a arreglar
     * @throws ServicioPagosException Mercado Pago no respondió o respondió otro error: el webhook responde 5xx
     *                                y Mercado Pago reintenta
     */
    public Optional<PagoMercadoPago> obtenerPago(Long id, String accessToken) {
        try {
            return Optional.of(aPago(pagos.get(id, opciones(accessToken))));
        } catch (MPApiException e) {
            if (e.getStatusCode() == NO_ENCONTRADO) {
                return Optional.empty();
            }
            throw new ServicioPagosException("Mercado Pago rechazó la consulta del pago (HTTP " + e.getStatusCode() + ")", e);
        } catch (MPException e) {
            throw new ServicioPagosException("No se pudo conectar con Mercado Pago para consultar el pago", e);
        }
    }

    /**
     * Arma el pedido para el SDK. Separado de la llamada para probarlo sin red.
     * Un item por producto (no uno solo con el total): el comprador ve en Mercado Pago qué está pagando.
     */
    static PreferenceRequest armarPedido(NuevaPreferencia nueva) {
        List<PreferenceItemRequest> items = nueva.items().stream()
                .map(item -> PreferenceItemRequest.builder()
                        .id(item.id())
                        .title(item.titulo())
                        .quantity(item.cantidad())
                        .unitPrice(item.precioUnitario())
                        .currencyId(MONEDA)
                        .build())
                .toList();
        PreferencePaymentMethodsRequest mediosDePago = PreferencePaymentMethodsRequest.builder()
                .excludedPaymentTypes(TIPOS_DE_PAGO_EXCLUIDOS.stream()
                        .map(tipo -> PreferencePaymentTypeRequest.builder().id(tipo).build())
                        .toList())
                .build();
        // Las tres vuelven a la página del pedido: ahí se ve el estado real, que confirma solo el webhook.
        PreferenceBackUrlsRequest retorno = PreferenceBackUrlsRequest.builder()
                .success(nueva.urlRetorno())
                .pending(nueva.urlRetorno())
                .failure(nueva.urlRetorno())
                .build();

        return PreferenceRequest.builder()
                .externalReference(nueva.referenciaExterna())
                .items(items)
                .paymentMethods(mediosDePago)
                .backUrls(retorno)
                .autoReturn(nueva.volverSolo() ? "approved" : null)
                .notificationUrl(nueva.urlNotificacion())
                .expires(true)
                .expirationDateTo(nueva.venceEn())
                .build();
    }

    private static MPRequestOptions opciones(String accessToken) {
        return MPRequestOptions.builder()
                .accessToken(accessToken)
                .connectionTimeout(TIMEOUT_MS)
                .connectionRequestTimeout(TIMEOUT_MS)
                .socketTimeout(TIMEOUT_MS)
                .build();
    }

    /**
     * init_point es la URL de Checkout Pro. También en modo prueba: se paga con los usuarios de prueba de
     * Mercado Pago (se confirma en la prueba manual de la tarea 13.10).
     */
    private static Preferencia aPreferencia(Preference preferencia) {
        return new Preferencia(preferencia.getId(), preferencia.getInitPoint());
    }

    /**
     * Separado de la llamada para probarlo sin red. Un status que no conocemos lanza IllegalArgumentException
     * (EstadoPago.desdeMercadoPago): el webhook responde 500 y Mercado Pago reintenta, en vez de guardar un estado
     * inventado.
     */
    static PagoMercadoPago aPago(Payment pago) {
        return new PagoMercadoPago(
                String.valueOf(pago.getId()),
                EstadoPago.desdeMercadoPago(pago.getStatus()),
                pago.getStatusDetail(),
                pago.getTransactionAmount(),
                pago.getPaymentMethodId(),
                pago.getDateApproved(),
                pago.getExternalReference());
    }
}
