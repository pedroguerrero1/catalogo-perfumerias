package com.catalogoperfumerias.exception;

/**
 * El archivo que subió el admin no es una imagen aceptada: vacío, o no es JPG, PNG ni WEBP (D-003).
 * Se traduce a 400. El tamaño máximo lo controla Spring antes de llegar acá (413).
 */
public class ImagenInvalidaException extends RuntimeException {

    public ImagenInvalidaException(String mensaje) {
        super(mensaje);
    }
}
