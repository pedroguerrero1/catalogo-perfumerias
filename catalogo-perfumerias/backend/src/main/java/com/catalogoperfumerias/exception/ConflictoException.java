package com.catalogoperfumerias.exception;

/**
 * La operación choca con el estado actual de los datos: un nombre repetido en la perfumería,
 * o eliminar una marca o categoría que tiene productos (D-009). Se traduce a 409 en la Etapa 6.
 */
public class ConflictoException extends RuntimeException {

    public ConflictoException(String mensaje) {
        super(mensaje);
    }
}
