package com.catalogoperfumerias.security;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.cors.CorsConfiguration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * CORS dentro de la cadena real de SecurityConfig. Dos orígenes configurados, con un espacio después
 * de la coma como lo escribiría alguien en la variable de entorno.
 */
@WebMvcTest(controllers = CorsTest.ControladorDePrueba.class)
@SeguridadDePrueba
@Import(CorsTest.ControladorDePrueba.class)
@TestPropertySource(properties = "cors.origenes-permitidos=http://localhost:3000, https://panel.ejemplo.com")
class CorsTest {

    private static final String PANEL = "/api/admin/prueba";
    private static final String FRONTEND = "http://localhost:3000";

    @Autowired
    private MockMvc mockMvc;

    @Nested
    class Preflight {

        @Test
        void unOrigenPermitidoPasaSinTokenAunqueLaRutaSeaDelPanel() throws Exception {
            // El navegador manda el preflight sin el header Authorization: si respondiera 401, el panel no funcionaría.
            mockMvc.perform(options(PANEL)
                            .header("Origin", FRONTEND)
                            .header("Access-Control-Request-Method", "PUT")
                            .header("Access-Control-Request-Headers", "authorization, content-type"))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Access-Control-Allow-Origin", FRONTEND))
                    .andExpect(header().string("Access-Control-Allow-Methods", containsString("PUT")))
                    .andExpect(header().string("Access-Control-Allow-Headers", containsString("authorization")))
                    .andExpect(header().string("Access-Control-Max-Age", "3600"))
                    // Sin cookies (D-002): el navegador no tiene que mandar credenciales.
                    .andExpect(header().doesNotExist("Access-Control-Allow-Credentials"));
        }

        @Test
        void elSegundoOrigenDeLaListaTambienEstaPermitido() throws Exception {
            mockMvc.perform(options(PANEL)
                            .header("Origin", "https://panel.ejemplo.com")
                            .header("Access-Control-Request-Method", "DELETE"))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Access-Control-Allow-Origin", "https://panel.ejemplo.com"));
        }

        @Test
        void unOrigenNoPermitidoSeRechaza() throws Exception {
            mockMvc.perform(options(PANEL)
                            .header("Origin", "https://sitio-malicioso.com")
                            .header("Access-Control-Request-Method", "DELETE"))
                    .andExpect(status().isForbidden())
                    .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
        }

        @Test
        void unHeaderNoPermitidoSeRechaza() throws Exception {
            mockMvc.perform(options(PANEL)
                            .header("Origin", FRONTEND)
                            .header("Access-Control-Request-Method", "GET")
                            .header("Access-Control-Request-Headers", "x-perfumeria-id"))
                    .andExpect(status().isForbidden());
        }
    }

    @Nested
    class PeticionReal {

        @Test
        void desdeUnOrigenPermitidoLlevaElHeaderYExponeLocation() throws Exception {
            mockMvc.perform(get("/api/publico/prueba").header("Origin", FRONTEND))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Access-Control-Allow-Origin", FRONTEND))
                    .andExpect(header().string("Access-Control-Expose-Headers", containsString("Location")));
        }

        @Test
        void desdeUnOrigenNoPermitidoSeRechaza() throws Exception {
            mockMvc.perform(get("/api/publico/prueba").header("Origin", "https://sitio-malicioso.com"))
                    .andExpect(status().isForbidden());
        }

        @Test
        void sinOrigenNoSeAplicaCors() throws Exception {
            // Así llama el servidor de Next al renderizar el catálogo público: sin header Origin.
            mockMvc.perform(get("/api/publico/prueba"))
                    .andExpect(status().isOk())
                    .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
        }

        @Test
        void conOrigenPermitidoElPanelSigueExigiendoToken() throws Exception {
            // CORS no es autenticación: un origen permitido no abre el panel.
            mockMvc.perform(get(PANEL).header("Origin", FRONTEND))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Test
    void sinLaVariableNoSeAceptaNingunOrigen() {
        var fuente = new SecurityConfig().corsConfigurationSource("");
        CorsConfiguration configuracion = fuente.getCorsConfiguration(new MockHttpServletRequest("GET", PANEL));

        assertThat(configuracion).isNotNull();
        assertThat(configuracion.getAllowedOrigins()).isEmpty();
        assertThat(configuracion.checkOrigin(FRONTEND)).isNull();
    }

    @RestController
    static class ControladorDePrueba {

        @GetMapping(PANEL)
        void panel() {
        }

        @PostMapping(PANEL)
        void panelPost() {
        }

        @GetMapping("/api/publico/prueba")
        void publico() {
        }
    }
}
