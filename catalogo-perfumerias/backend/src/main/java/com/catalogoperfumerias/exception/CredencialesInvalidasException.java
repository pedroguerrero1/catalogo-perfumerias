package com.catalogoperfumerias.exception;

/**
 * Login fallido: email inexistente, contraseña incorrecta o usuario desactivado.
 * Es una sola excepción, con un solo mensaje, a propósito (D-027): la respuesta no revela
 * cuál de los tres casos fue, así nadie puede averiguar qué emails están registrados.
 */
public class CredencialesInvalidasException extends RuntimeException {

    public CredencialesInvalidasException() {
        super("Email o contraseña incorrectos");
    }
}
