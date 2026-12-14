package com.catalogoperfumerias.mapper;

/** Limpieza de textos que comparten los mappers. */
final class Textos {

    private Textos() {
    }

    /** "   " o "" → null; si no, sin espacios en los bordes. Un campo opcional en blanco no es un dato. */
    static String opcional(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }
}
