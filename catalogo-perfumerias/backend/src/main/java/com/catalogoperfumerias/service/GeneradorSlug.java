package com.catalogoperfumerias.service;

import java.text.Normalizer;
import java.util.Locale;
import java.util.function.Predicate;

/**
 * Genera los slugs de categorías y productos (D-014): "Lancôme La Vie Est Belle" → "lancome-la-vie-est-belle".
 * El slug se genera una sola vez, al crear; editar el nombre no lo cambia.
 *
 * No consulta la base: quien lo usa le pasa cómo saber si un slug ya existe en su perfumería,
 * así sirve para categorías y productos y se prueba sin mocks.
 */
public final class GeneradorSlug {

    /** Para un nombre sin letras ni números ("★★★"): el slug no puede quedar vacío. */
    static final String SLUG_POR_DEFECTO = "sin-nombre";

    private GeneradorSlug() {
    }

    /**
     * Devuelve un slug que todavía no existe: el slug del texto, o con sufijo -2, -3… si ya está usado.
     *
     * @param largoMaximo el largo de la columna (90 en categorías, 180 en productos)
     * @param existe      true si el slug ya está usado en la perfumería
     */
    public static String generarUnico(String texto, int largoMaximo, Predicate<String> existe) {
        String base = normalizar(texto, largoMaximo);
        if (!existe.test(base)) {
            return base;
        }
        for (int numero = 2; ; numero++) {
            String sufijo = "-" + numero;
            // Se recorta la base para que el sufijo entre sin pasarse del largo de la columna.
            String candidato = recortar(base, largoMaximo - sufijo.length()) + sufijo;
            if (!existe.test(candidato)) {
                return candidato;
            }
        }
    }

    /** "  Dolce & Gabbana — Light Blue  " → "dolce-gabbana-light-blue", cortado en largoMaximo. */
    static String normalizar(String texto, int largoMaximo) {
        String slug = Normalizer.normalize(texto, Normalizer.Form.NFD) // "ô" → "o" + acento suelto
                .replaceAll("\\p{M}", "")                               // quita los acentos sueltos
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")                          // espacios, símbolos y "&" → un solo guion
                .replaceAll("^-|-$", "");                               // sin guiones en los bordes
        if (slug.isEmpty()) {
            slug = SLUG_POR_DEFECTO;
        }
        return recortar(slug, largoMaximo);
    }

    /** Corta en el largo pedido sin dejar un guion colgando al final. */
    private static String recortar(String slug, int largo) {
        if (slug.length() <= largo) {
            return slug;
        }
        return slug.substring(0, largo).replaceAll("-+$", "");
    }
}
