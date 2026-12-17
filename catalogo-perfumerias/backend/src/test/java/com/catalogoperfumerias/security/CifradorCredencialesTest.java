package com.catalogoperfumerias.security;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Tests de CifradorCredenciales: código puro, sin Spring. */
class CifradorCredencialesTest {

    // 32 bytes en Base64, la misma de application-test.yml.
    private static final String CLAVE = "Y2xhdmUtZGUtdGVzdHMtY3JlZGVuY2lhbGVzLTMyYi4=";
    private static final String OTRA_CLAVE = "b3RyYS1jbGF2ZS1kZS10ZXN0cy1jcmVkZW5jaWFsMzI=";
    // Con la forma de un access token de Mercado Pago, inventado.
    private static final String TOKEN = "APP_USR-1234567890123456-121712-abcdef0123456789abcdef0123456789-123456789";

    private final CifradorCredenciales cifrador = new CifradorCredenciales(CLAVE);

    @Nested
    class CifrarYDescifrar {

        @Test
        void descifrarDevuelveElTextoOriginal() {
            String cifrado = cifrador.cifrar(TOKEN);

            assertThat(cifrador.descifrar(cifrado)).isEqualTo(TOKEN);
        }

        @Test
        void elTextoCifradoNoContieneElOriginal() {
            assertThat(cifrador.cifrar(TOKEN)).doesNotContain(TOKEN).doesNotContain("APP_USR");
        }

        @Test
        void elMismoTextoCifradoDosVecesDaResultadosDistintos() {
            // IV aleatorio: mirando la base no se puede saber si dos perfumerías tienen el mismo token.
            assertThat(cifrador.cifrar(TOKEN)).isNotEqualTo(cifrador.cifrar(TOKEN));
        }

        @Test
        void otraInstanciaConLaMismaClaveDescifra() {
            // Lo que pasa al reiniciar la aplicación: el texto guardado se descifra con una instancia nueva.
            String cifrado = cifrador.cifrar(TOKEN);

            assertThat(new CifradorCredenciales(CLAVE).descifrar(cifrado)).isEqualTo(TOKEN);
        }

        @Test
        void unTokenLargoEntraEnLaColumna() {
            // La columna es VARCHAR(512). Un access token real mide menos de 100 caracteres; con 300 sobra margen.
            String largo = "x".repeat(300);

            assertThat(cifrador.cifrar(largo)).hasSizeLessThanOrEqualTo(512);
        }
    }

    @Nested
    class TextoInvalido {

        @Test
        void unTextoAlteradoFalla() {
            byte[] datos = Base64.getDecoder().decode(cifrador.cifrar(TOKEN));
            datos[datos.length - 1] ^= 1;  // cambia un bit del tag
            String alterado = Base64.getEncoder().encodeToString(datos);

            assertThatThrownBy(() -> cifrador.descifrar(alterado))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("CREDENCIALES_CLAVE");
        }

        @Test
        void conOtraClaveFalla() {
            String cifrado = new CifradorCredenciales(OTRA_CLAVE).cifrar(TOKEN);

            assertThatThrownBy(() -> cifrador.descifrar(cifrado)).isInstanceOf(IllegalStateException.class);
        }

        @Test
        void unTextoQueNoEsBase64Falla() {
            assertThatThrownBy(() -> cifrador.descifrar("no es base64 !!")).isInstanceOf(IllegalStateException.class);
        }

        @Test
        void unTextoMasCortoQueElIvFalla() {
            String corto = Base64.getEncoder().encodeToString(new byte[5]);

            assertThatThrownBy(() -> cifrador.descifrar(corto)).isInstanceOf(IllegalStateException.class);
        }

        @Test
        void elErrorNoMuestraElTextoCifrado() {
            String cifrado = new CifradorCredenciales(OTRA_CLAVE).cifrar(TOKEN);

            assertThatThrownBy(() -> cifrador.descifrar(cifrado))
                    .satisfies(e -> assertThat(e.getMessage()).doesNotContain(cifrado));
        }
    }

    @Nested
    class ClaveInvalida {

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = "   ")
        void sinClaveNoArranca(String clave) {
            assertThatThrownBy(() -> new CifradorCredenciales(clave))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Falta la variable de entorno CREDENCIALES_CLAVE");
        }

        @Test
        void unaClaveQueNoEsBase64NoArranca() {
            assertThatThrownBy(() -> new CifradorCredenciales("no-es-base64!"))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Base64");
        }

        @ParameterizedTest
        @ValueSource(ints = {16, 31, 33, 64})
        void unaClaveQueNoMide32BytesNoArranca(int bytes) {
            String clave = Base64.getEncoder().encodeToString(new byte[bytes]);

            assertThatThrownBy(() -> new CifradorCredenciales(clave))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("32 bytes");
        }
    }
}
