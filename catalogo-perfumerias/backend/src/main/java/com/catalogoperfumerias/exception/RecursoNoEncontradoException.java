package com.catalogoperfumerias.exception;

/**
 * El recurso no existe o pertenece a otra perfumería: la API responde 404 en los dos casos,
 * así no revela que existe (D-013). El @RestControllerAdvice la traduce a 404 en la Etapa 6.
 */
public class RecursoNoEncontradoException extends RuntimeException {

    public RecursoNoEncontradoException(String recurso, Long id) {
        super(recurso + " con id " + id + " no encontrado");
    }

    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
