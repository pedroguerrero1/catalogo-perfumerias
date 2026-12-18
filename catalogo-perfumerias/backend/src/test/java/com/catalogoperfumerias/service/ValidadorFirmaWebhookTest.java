package com.catalogoperfumerias.service;

import com.catalogoperfumerias.exception.FirmaWebhookInvalidaException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Validación de la firma del webhook. Las firmas de los tests se calculan acá, a mano, con la fórmula que documenta
 * Mercado Pago: así el test también comprueba que el validador del SDK sigue esa fórmula.
 */
class ValidadorFirmaWebhookTest {

    private static final String SECRETO = "secreto-del-webhook-de-lumiere";
    private static final String PAGO_ID = "1234567890";
    private static final String REQUEST_ID = "bb56a2f1-6aae-46ac-982e-9dcd3581d08e";
    private static final String TS = "1766070000";

    private final ValidadorFirmaWebhook validador = new ValidadorFirmaWebhook();

    /** HMAC-SHA256 en hexadecimal de "id:{data.id};request-id:{x-request-id};ts:{ts};". */
    private static String firmar(String dataId, String requestId, String ts, String secreto) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secreto.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            String manifiesto = "id:" + dataId + ";request-id:" + requestId + ";ts:" + ts + ";";
            return HexFormat.of().formatHex(mac.doFinal(manifiesto.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static String header(String hash) {
        return "ts=" + TS + ",v1=" + hash;
    }

    private static final String FIRMA_VALIDA = header(firmar(PAGO_ID, REQUEST_ID, TS, SECRETO));

    @Test
    void unaFirmaCalculadaConElSecretoDeLaPerfumeriaEsValida() {
        assertThatCode(() -> validador.validar(FIRMA_VALIDA, REQUEST_ID, PAGO_ID, SECRETO)).doesNotThrowAnyException();
    }

    @Test
    void aceptaEspaciosEntreLasPartesDelHeader() {
        String conEspacios = "ts=" + TS + ", v1=" + firmar(PAGO_ID, REQUEST_ID, TS, SECRETO);

        assertThatCode(() -> validador.validar(conEspacios, REQUEST_ID, PAGO_ID, SECRETO)).doesNotThrowAnyException();
    }

    @Test
    void conElSecretoDeOtraPerfumeriaNoEsValida() {
        // Un aviso firmado por la aplicación de otra perfumería, mandado a la URL de esta (su id en la URL).
        String firmadaPorOtra = header(firmar(PAGO_ID, REQUEST_ID, TS, "secreto-de-ambar"));

        assertThatThrownBy(() -> validador.validar(firmadaPorOtra, REQUEST_ID, PAGO_ID, SECRETO))
                .isInstanceOf(FirmaWebhookInvalidaException.class)
                .hasMessageContaining("SIGNATURE_MISMATCH");
    }

    @Test
    void siCambiaElIdDelPagoNoEsValida() {
        // Alguien reusa una firma válida para hacer consultar otro pago.
        assertThatThrownBy(() -> validador.validar(FIRMA_VALIDA, REQUEST_ID, "9999999999", SECRETO))
                .isInstanceOf(FirmaWebhookInvalidaException.class);
    }

    @Test
    void siCambiaElRequestIdNoEsValida() {
        assertThatThrownBy(() -> validador.validar(FIRMA_VALIDA, "otro-request-id", PAGO_ID, SECRETO))
                .isInstanceOf(FirmaWebhookInvalidaException.class);
    }

    @ParameterizedTest
    @NullAndEmptySource
    void sinElHeaderDeFirmaNoEsValida(String xSignature) {
        assertThatThrownBy(() -> validador.validar(xSignature, REQUEST_ID, PAGO_ID, SECRETO))
                .isInstanceOf(FirmaWebhookInvalidaException.class)
                .hasMessageContaining("MISSING_SIGNATURE_HEADER");
    }

    @ParameterizedTest
    @ValueSource(strings = {"cualquier-cosa", "ts=1766070000", "v1=abc123", "ts=no-es-numero,v1=abc123"})
    void unHeaderMalFormadoNoEsValido(String xSignature) {
        assertThatThrownBy(() -> validador.validar(xSignature, REQUEST_ID, PAGO_ID, SECRETO))
                .isInstanceOf(FirmaWebhookInvalidaException.class);
    }

    @Test
    void elMensajeNoIncluyeElSecreto() {
        assertThatThrownBy(() -> validador.validar(header("abc123"), REQUEST_ID, PAGO_ID, SECRETO))
                .satisfies(e -> assertThat(e.getMessage()).doesNotContain(SECRETO));
    }
}
