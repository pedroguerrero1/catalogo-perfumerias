package com.catalogoperfumerias.exception;

/**
 * Mercado Pago no respondió o rechazó la llamada: sin conexión, un token inválido o un error de su lado.
 * Se traduce a 502 (Bad Gateway), igual que ServicioImagenesException: la petición del comprador era válida,
 * falló el servicio externo del que dependemos. La causa va al log, nunca a la respuesta.
 */
public class ServicioPagosException extends RuntimeException {

    public ServicioPagosException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
