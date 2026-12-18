package com.catalogoperfumerias.service;

import com.catalogoperfumerias.exception.FirmaWebhookInvalidaException;
import com.mercadopago.exceptions.MPInvalidWebhookSignatureException;
import com.mercadopago.webhook.WebhookSignatureValidator;
import org.springframework.stereotype.Component;

/**
 * Valida la firma de los avisos de Mercado Pago al webhook (D-039), con el validador del SDK.
 * Como ClienteMercadoPago, es la única clase que lo conoce: el resto del backend recibe una excepción propia.
 *
 * Mercado Pago manda el header x-signature ("ts=1704908010,v1=<hash>") y x-request-id. El hash es
 * HMAC-SHA256, con el secreto del webhook de la perfumería, de "id:{data.id};request-id:{x-request-id};ts:{ts};".
 * El SDK lo recalcula y compara en tiempo constante (no deja adivinar el hash midiendo cuánto tarda la respuesta).
 *
 * Sin tolerancia de tiempo (tolerance null): el SDK toma "ts" como segundos y no está confirmado contra un aviso real
 * (Etapa 15). Reenviar un aviso válido no hace daño: el webhook consulta el pago a la API y es idempotente.
 */
@Component
public class ValidadorFirmaWebhook {

    /**
     * @param xSignature el header x-signature, o null si no vino
     * @param xRequestId el header x-request-id
     * @param dataId     el parámetro data.id de la URL: el id del pago
     * @param secreto    el secreto del webhook de la perfumería, descifrado
     * @throws FirmaWebhookInvalidaException sin firma, mal formada o que no coincide
     */
    public void validar(String xSignature, String xRequestId, String dataId, String secreto) {
        try {
            WebhookSignatureValidator.validate(xSignature, xRequestId, dataId, secreto, null);
        } catch (MPInvalidWebhookSignatureException e) {
            // El motivo (MISSING_SIGNATURE_HEADER, SIGNATURE_MISMATCH...) es para el log: ayuda a ver si el secreto
            // cargado en el panel es el de la aplicación correcta.
            throw new FirmaWebhookInvalidaException("Firma del webhook inválida: " + e.getReason());
        }
    }
}
