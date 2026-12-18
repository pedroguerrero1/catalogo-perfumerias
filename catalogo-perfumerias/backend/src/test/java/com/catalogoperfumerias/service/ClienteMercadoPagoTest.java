package com.catalogoperfumerias.service;

import com.catalogoperfumerias.entity.EstadoPago;
import com.catalogoperfumerias.service.ClienteMercadoPago.ItemPreferencia;
import com.catalogoperfumerias.service.ClienteMercadoPago.NuevaPreferencia;
import com.catalogoperfumerias.service.ClienteMercadoPago.PagoMercadoPago;
import com.mercadopago.client.preference.PreferenceItemRequest;
import com.mercadopago.client.preference.PreferencePaymentTypeRequest;
import com.mercadopago.client.preference.PreferenceRequest;
import com.mercadopago.resources.payment.Payment;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Cómo se arma la preferencia para el SDK y cómo se lee un pago, sin red: armarPedido y aPago son las partes de
 * ClienteMercadoPago con decisiones.
 * Las llamadas reales a Mercado Pago se prueban a mano en modo prueba (tarea 13.10).
 */
class ClienteMercadoPagoTest {

    private static final OffsetDateTime VENCE = OffsetDateTime.parse("2026-12-17T12:30:00-03:00");
    private static final String RETORNO = "https://sitio.ejemplo.test/lumiere/pedido/K7MQ4XHT2P";
    private static final String WEBHOOK = "https://api.ejemplo.test/api/publico/webhooks/mercadopago/1?source_news=webhooks";

    private static NuevaPreferencia nueva(String urlNotificacion, boolean volverSolo) {
        return new NuevaPreferencia("K7MQ4XHT2P",
                List.of(new ItemPreferencia("10", "Sauvage 100 ml", 2, new BigDecimal("150000.50")),
                        new ItemPreferencia("11", "Light Blue 50 ml", 1, new BigDecimal("99999.99"))),
                VENCE, urlNotificacion, RETORNO, volverSolo);
    }

    @Test
    void unItemPorProductoConPrecioCantidadYPesos() {
        PreferenceRequest pedido = ClienteMercadoPago.armarPedido(nueva(WEBHOOK, true));

        assertThat(pedido.getItems())
                .extracting(PreferenceItemRequest::getId, PreferenceItemRequest::getTitle,
                        PreferenceItemRequest::getQuantity, PreferenceItemRequest::getUnitPrice,
                        PreferenceItemRequest::getCurrencyId)
                .containsExactly(
                        tuple("10", "Sauvage 100 ml", 2, new BigDecimal("150000.50"), "ARS"),
                        tuple("11", "Light Blue 50 ml", 1, new BigDecimal("99999.99"), "ARS"));
    }

    @Test
    void elCodigoDelPedidoEsLaReferenciaExterna() {
        // El webhook busca el pedido por este valor (external_reference) y la perfumería.
        assertThat(ClienteMercadoPago.armarPedido(nueva(WEBHOOK, true)).getExternalReference()).isEqualTo("K7MQ4XHT2P");
    }

    @Test
    void excluyeLosPagosEnEfectivo() {
        PreferenceRequest pedido = ClienteMercadoPago.armarPedido(nueva(WEBHOOK, true));

        assertThat(pedido.getPaymentMethods().getExcludedPaymentTypes())
                .extracting(PreferencePaymentTypeRequest::getId)
                .containsExactly("ticket", "atm");
    }

    @Test
    void venceALaMismaHoraQueElPedido() {
        PreferenceRequest pedido = ClienteMercadoPago.armarPedido(nueva(WEBHOOK, true));

        assertThat(pedido.getExpires()).isTrue();
        assertThat(pedido.getExpirationDateTo()).isEqualTo(VENCE);
    }

    @Test
    void lasTresVueltasLlevanALaPaginaDelPedido() {
        PreferenceRequest pedido = ClienteMercadoPago.armarPedido(nueva(WEBHOOK, true));

        assertThat(pedido.getBackUrls().getSuccess()).isEqualTo(RETORNO);
        assertThat(pedido.getBackUrls().getPending()).isEqualTo(RETORNO);
        assertThat(pedido.getBackUrls().getFailure()).isEqualTo(RETORNO);
    }

    @Test
    void conHttpsLlevaWebhookYVuelveSoloDespuesDeUnPagoAprobado() {
        PreferenceRequest pedido = ClienteMercadoPago.armarPedido(nueva(WEBHOOK, true));

        assertThat(pedido.getNotificationUrl()).isEqualTo(WEBHOOK);
        assertThat(pedido.getAutoReturn()).isEqualTo("approved");
    }

    @Test
    void enDesarrolloLocalSaleSinWebhookNiVueltaAutomatica() {
        PreferenceRequest pedido = ClienteMercadoPago.armarPedido(nueva(null, false));

        assertThat(pedido.getNotificationUrl()).isNull();
        assertThat(pedido.getAutoReturn()).isNull();
    }

    @Test
    void unPagoSeLeeConSuEstadoTraducido() {
        PagoMercadoPago pago = ClienteMercadoPago.aPago(pago("approved"));

        assertThat(pago).isEqualTo(new PagoMercadoPago("123456789", EstadoPago.APROBADO, "accredited",
                new BigDecimal("301001.00"), "visa", OffsetDateTime.parse("2026-12-17T12:10:00-04:00"), "K7MQ4XHT2P"));
    }

    @Test
    void unEstadoDesconocidoNoSeGuardaInventado() {
        // El webhook responde 500 y Mercado Pago reintenta, en lugar de guardar un estado que no existe.
        assertThatThrownBy(() -> ClienteMercadoPago.aPago(pago("estado_nuevo")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    /** Payment no tiene setters: el SDK lo completa desde el JSON de Mercado Pago. */
    private static Payment pago(String estado) {
        Payment pago = new Payment();
        ReflectionTestUtils.setField(pago, "id", 123456789L);
        ReflectionTestUtils.setField(pago, "status", estado);
        ReflectionTestUtils.setField(pago, "statusDetail", "accredited");
        ReflectionTestUtils.setField(pago, "transactionAmount", new BigDecimal("301001.00"));
        ReflectionTestUtils.setField(pago, "paymentMethodId", "visa");
        ReflectionTestUtils.setField(pago, "dateApproved", OffsetDateTime.parse("2026-12-17T12:10:00-04:00"));
        ReflectionTestUtils.setField(pago, "externalReference", "K7MQ4XHT2P");
        return pago;
    }
}
