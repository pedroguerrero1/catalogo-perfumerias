package com.catalogoperfumerias.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Tests de JwtService: código puro, sin Spring. El tiempo se controla con un Clock fijo. */
class JwtServiceTest {

    // 40 bytes en Base64: suficiente para HS256.
    private static final String SECRETO = "dGVzdHMtY2F0YWxvZ28tcGVyZnVtZXJpYXMtY2xhdmUtMzJieXRlcw==";
    private static final String OTRO_SECRETO = "b3RyYS1jbGF2ZS1kaXN0aW50YS1wYXJhLWxvcy10ZXN0cy0zMmI=";
    private static final Duration OCHO_HORAS = Duration.ofHours(8);
    private static final Instant AHORA = Instant.parse("2026-12-14T12:00:00Z");

    private static JwtService servicioEn(Instant instante) {
        return new JwtService(SECRETO, OCHO_HORAS, Clock.fixed(instante, ZoneOffset.UTC));
    }

    private final JwtService jwtService = servicioEn(AHORA);

    @Nested
    class TokenValido {

        @Test
        void devuelveElIdDelUsuarioDelToken() {
            String token = jwtService.generarToken(42L);

            assertThat(jwtService.obtenerUsuarioId(token)).contains(42L);
        }

        @Test
        void sigueValidoUnMinutoAntesDeVencer() {
            String token = jwtService.generarToken(42L);

            JwtService casiOchoHorasDespues = servicioEn(AHORA.plus(OCHO_HORAS).minusSeconds(60));
            assertThat(casiOchoHorasDespues.obtenerUsuarioId(token)).contains(42L);
        }
    }

    @Nested
    class TokenRechazado {

        @Test
        void vencido() {
            String token = jwtService.generarToken(42L);

            JwtService nueveHorasDespues = servicioEn(AHORA.plus(Duration.ofHours(9)));
            assertThat(nueveHorasDespues.obtenerUsuarioId(token)).isEmpty();
        }

        @Test
        void firmadoConOtraClave() {
            JwtService otroServidor = new JwtService(OTRO_SECRETO, OCHO_HORAS, Clock.fixed(AHORA, ZoneOffset.UTC));
            String token = otroServidor.generarToken(42L);

            assertThat(jwtService.obtenerUsuarioId(token)).isEmpty();
        }

        @Test
        void sinFirma() {
            // alg "none": el ataque clásico de cambiar el payload y sacar la firma.
            String token = Jwts.builder().subject("42").compact();

            assertThat(jwtService.obtenerUsuarioId(token)).isEmpty();
        }

        @Test
        void conElPayloadModificado() {
            String token = jwtService.generarToken(42L);
            String[] partes = token.split("\\.");
            // Mismo header y firma, payload de otro token (otro usuario): la firma ya no coincide.
            String payloadDeOtro = jwtService.generarToken(7L).split("\\.")[1];

            assertThat(jwtService.obtenerUsuarioId(partes[0] + "." + payloadDeOtro + "." + partes[2])).isEmpty();
        }

        @Test
        void conUnSubQueNoEsUnNumero() {
            String token = Jwts.builder()
                    .subject("admin@lumiere.test")
                    .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(SECRETO)))
                    .compact();

            assertThat(jwtService.obtenerUsuarioId(token)).isEmpty();
        }

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"   ", "no-es-un-jwt", "a.b.c"})
        void malformadoOVacio(String token) {
            assertThat(jwtService.obtenerUsuarioId(token)).isEmpty();
        }
    }

    @Nested
    class ClaveInvalida {

        @ParameterizedTest
        @NullAndEmptySource
        void faltaLaClave(String secreto) {
            assertThatThrownBy(() -> new JwtService(secreto, OCHO_HORAS))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("JWT_SECRETO");
        }

        @Test
        void claveCorta() {
            // "corta" en Base64: 5 bytes, muy lejos de los 32 que exige HS256.
            assertThatThrownBy(() -> new JwtService("Y29ydGE=", OCHO_HORAS))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("32 bytes");
        }

        @Test
        void claveQueNoEsBase64() {
            assertThatThrownBy(() -> new JwtService("esto no es base64 !!!", OCHO_HORAS))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Base64");
        }
    }
}
