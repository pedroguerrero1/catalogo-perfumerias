package com.catalogoperfumerias.exception;

/**
 * Un aviso al webhook de Mercado Pago sin firma, con una firma mal formada o que no coincide con el secreto
 * de la perfumería. Se responde 401 y no se procesa (D-038). El motivo va al log, nunca a la respuesta:
 * a quien está probando firmas falsas no se le dice qué parte falló.
 */
public class FirmaWebhookInvalidaException extends RuntimeException {

    public FirmaWebhookInvalidaException(String motivo) {
        super(motivo);
    }
}
