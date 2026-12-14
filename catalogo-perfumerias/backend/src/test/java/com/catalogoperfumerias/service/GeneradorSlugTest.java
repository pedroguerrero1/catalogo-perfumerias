package com.catalogoperfumerias.service;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Set;
import java.util.function.Predicate;

import static org.assertj.core.api.Assertions.assertThat;

/** Tests de GeneradorSlug: código puro, sin Spring ni mocks. "existe" se simula con un Set. */
class GeneradorSlugTest {

    private static final int LARGO_PRODUCTO = 180;

    @Nested
    class Normalizar {

        @ParameterizedTest
        @CsvSource(delimiter = '|', value = {
                "Dior Sauvage EDP 100ml          | dior-sauvage-edp-100ml",
                "Lancôme La Vie Est Belle        | lancome-la-vie-est-belle",
                "Ñandú Perfumes                  | nandu-perfumes",
                "Dolce & Gabbana - Light Blue    | dolce-gabbana-light-blue",
                "'  Body   Splash!!  '           | body-splash",
                "CAROLINA HERRERA 212 VIP        | carolina-herrera-212-vip",
        })
        void pasaAMinusculasSinTildesYConGuiones(String texto, String esperado) {
            assertThat(GeneradorSlug.normalizar(texto, LARGO_PRODUCTO)).isEqualTo(esperado);
        }

        @Test
        void unTextoSinLetrasNiNumerosNoDejaElSlugVacio() {
            assertThat(GeneradorSlug.normalizar("★ ★ ★", LARGO_PRODUCTO)).isEqualTo(GeneradorSlug.SLUG_POR_DEFECTO);
        }

        @Test
        void cortaEnElLargoMaximoSinDejarUnGuionAlFinal() {
            // "perfume-de-" mide 11: al cortar en 11 quedaría un guion colgando.
            assertThat(GeneradorSlug.normalizar("Perfume de prueba", 11)).isEqualTo("perfume-de");
        }
    }

    @Nested
    class GenerarUnico {

        @Test
        void siNoExisteDevuelveElSlugSinSufijo() {
            String slug = GeneradorSlug.generarUnico("Dior Sauvage", LARGO_PRODUCTO, existentes());

            assertThat(slug).isEqualTo("dior-sauvage");
        }

        @Test
        void siYaExisteAgregaElPrimerSufijoLibre() {
            String slug = GeneradorSlug.generarUnico("Dior Sauvage", LARGO_PRODUCTO,
                    existentes("dior-sauvage", "dior-sauvage-2"));

            assertThat(slug).isEqualTo("dior-sauvage-3");
        }

        @Test
        void elSufijoEntraSinPasarseDelLargoDeLaColumna() {
            // "perfume-de" (10) ya existe: "perfume-de-2" mediría 12, así que se recorta la base.
            String slug = GeneradorSlug.generarUnico("Perfume de prueba", 10, existentes("perfume-de"));

            assertThat(slug).isEqualTo("perfume-2").hasSizeLessThanOrEqualTo(10);
        }
    }

    private static Predicate<String> existentes(String... slugs) {
        return Set.of(slugs)::contains;
    }
}
