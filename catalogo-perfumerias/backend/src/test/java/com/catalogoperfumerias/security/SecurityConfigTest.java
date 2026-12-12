package com.catalogoperfumerias.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Prueba las reglas por ruta de SecurityConfig con un controller de prueba (como en ManejadorGlobalErroresTest).
 * Los tests de cada controller del panel solo verifican su propio 401; las reglas se prueban una vez acá.
 */
@WebMvcTest(controllers = SecurityConfigTest.ControladorDePrueba.class)
@Import({SecurityConfig.class, SecurityConfigTest.ControladorDePrueba.class})
class SecurityConfigTest {

    private static final String PROBLEM_JSON = MediaType.APPLICATION_PROBLEM_JSON_VALUE;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void elPanelSinAutenticarResponde401ConProblemDetail() throws Exception {
        mockMvc.perform(get("/api/admin/prueba"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"))
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.title").value("No autenticado"));
    }

    @Test
    void elPanelConAdminRespondeYRecibeLaPerfumeriaDelUsuarioAutenticado() throws Exception {
        mockMvc.perform(get("/api/admin/prueba").with(UsuarioDePrueba.admin(3L)))
                .andExpect(status().isOk())
                .andExpect(content().string("3"));
    }

    @Test
    void elPanelAutenticadoSinRolAdminResponde403() throws Exception {
        mockMvc.perform(get("/api/admin/prueba").with(UsuarioDePrueba.sinRol(3L)))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Acceso denegado"));
    }

    @Test
    void unPostDelPanelNoPideTokenCsrf() throws Exception {
        // Sin CSRF (D-002): un POST autenticado pasa sin token CSRF. Con CSRF activo respondería 403.
        mockMvc.perform(post("/api/admin/prueba").with(UsuarioDePrueba.admin(3L)))
                .andExpect(status().isOk());
    }

    @Test
    void lasRutasPublicasNoPidenAutenticacion() throws Exception {
        mockMvc.perform(get("/api/publico/prueba"))
                .andExpect(status().isOk());
    }

    @Test
    void elLoginNoPideAutenticacion() throws Exception {
        mockMvc.perform(post("/api/auth/login").with(csrf()))
                .andExpect(status().isOk());
    }

    @Test
    void unaRutaNoListadaQuedaCerrada() throws Exception {
        mockMvc.perform(get("/api/otra"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void noSeCreaSesionEnElServidor() throws Exception {
        mockMvc.perform(get("/api/admin/prueba").with(UsuarioDePrueba.admin(3L)))
                .andExpect(header().doesNotExist("Set-Cookie"));
    }

    @RestController
    static class ControladorDePrueba {

        // Igual que los controllers reales: la perfumería sale del principal, no de la petición.
        @GetMapping("/api/admin/prueba")
        Long panel(@AuthenticationPrincipal UsuarioActual usuario) {
            return usuario.perfumeriaId();
        }

        @PostMapping("/api/admin/prueba")
        void panelPost() {
        }

        @GetMapping("/api/publico/prueba")
        void publico() {
        }

        @PostMapping("/api/auth/login")
        void login() {
        }

        @GetMapping("/api/otra")
        void otra() {
        }
    }
}
