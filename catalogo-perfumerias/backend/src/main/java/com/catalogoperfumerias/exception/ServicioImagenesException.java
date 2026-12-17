package com.catalogoperfumerias.exception;

/**
 * Cloudinary no pudo subir la imagen: sin conexión, credenciales mal configuradas o un error de su lado.
 * Se traduce a 502 (Bad Gateway): la petición era válida, falló el servicio externo del que dependemos.
 * La causa original va al log, nunca a la respuesta.
 */
public class ServicioImagenesException extends RuntimeException {

    public ServicioImagenesException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
