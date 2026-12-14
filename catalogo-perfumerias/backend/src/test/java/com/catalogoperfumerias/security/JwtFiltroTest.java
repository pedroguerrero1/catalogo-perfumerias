package com.catalogoperfumerias.security;

import com.catalogoperfumerias.entity.Perfumeria;
import com.catalogoperfumerias.entity.Usuario;
import com.catalogoperfumerias.repository.UsuarioRepository;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * JwtFiltro dentro de la cadena real de SecurityConfig. JwtService y el repositorio están mockeados:
 * la validación del token ya se prueba en JwtServiceTest; acá se prueba qué hace el filtro con cada resultado.
 */
@WebMvcTest(controllers = JwtFiltroTest.ControladorDePrueba.class)
@SeguridadDePrueba
@Import(JwtFiltroTest.ControladorDePrueba.class)
class JwtFiltroTest {

    private static final String PANEL = "/api/admin/prueba";
    private static final String TOKEN = "token-de-prueba";
    private static final Long USUARIO_ID = 7L;
    private static final Long PERFUMERIA_ID = 5L;

    @Autowired
    private MockMvc mockMvc;

    // Son los mocks que crea @SeguridadDePrueba.
    @Autowired
    private JwtService jwtService;

    @Autowired
    private UsuarioRepository usuarioRepository;

    private static Usuario usuario(boolean activo) {
        Perfumeria perfumeria = new Perfumeria();
        ReflectionTestUtils.setField(perfumeria, "id", PERFUMERIA_ID);
        Usuario usuario = new Usuario();
        ReflectionTestUtils.setField(usuario, "id", USUARIO_ID);
        usuario.setPerfumeria(perfumeria);
        usuario.setActivo(activo);
        return usuario;
    }

    private void tokenValidoDe(Usuario usuario) {
        given(jwtService.obtenerUsuarioId(TOKEN)).willReturn(Optional.of(USUARIO_ID));
        given(usuarioRepository.findById(USUARIO_ID)).willReturn(Optional.of(usuario));
    }

    @Nested
    class ConTokenValido {

        @Test
        void elPanelRecibeElUsuarioYLaPerfumeriaDeLaBase() throws Exception {
            tokenValidoDe(usuario(true));

            mockMvc.perform(get(PANEL).header("Authorization", "Bearer " + TOKEN))
                    .andExpect(status().isOk())
                    .andExpect(content().string(USUARIO_ID + "-" + PERFUMERIA_ID));
        }

        @Test
        void elEsquemaBearerNoDistingueMayusculas() throws Exception {
            tokenValidoDe(usuario(true));

            mockMvc.perform(get(PANEL).header("Authorization", "bearer " + TOKEN))
                    .andExpect(status().isOk());
        }
    }

    @Nested
    class SinUsuarioAutenticado {

        @Test
        void sinHeaderResponde401() throws Exception {
            mockMvc.perform(get(PANEL)).andExpect(status().isUnauthorized());
            verify(jwtService, never()).obtenerUsuarioId(anyString());
        }

        @Test
        void tokenInvalidoOVencidoResponde401SinConsultarLaBase() throws Exception {
            given(jwtService.obtenerUsuarioId(TOKEN)).willReturn(Optional.empty());

            mockMvc.perform(get(PANEL).header("Authorization", "Bearer " + TOKEN))
                    .andExpect(status().isUnauthorized());
            verify(usuarioRepository, never()).findById(anyLong());
        }

        @Test
        void tokenDeUnUsuarioQueYaNoExisteResponde401() throws Exception {
            given(jwtService.obtenerUsuarioId(TOKEN)).willReturn(Optional.of(USUARIO_ID));
            given(usuarioRepository.findById(USUARIO_ID)).willReturn(Optional.empty());

            mockMvc.perform(get(PANEL).header("Authorization", "Bearer " + TOKEN))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        void usuarioDesactivadoConTokenVigenteResponde401() throws Exception {
            // El caso que justifica ir a la base en cada petición (D-002).
            tokenValidoDe(usuario(false));

            mockMvc.perform(get(PANEL).header("Authorization", "Bearer " + TOKEN))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        void otroEsquemaDeAutenticacionSeIgnora() throws Exception {
            mockMvc.perform(get(PANEL).header("Authorization", "Basic YWRtaW46ZGVtbzEyMzQ="))
                    .andExpect(status().isUnauthorized());
            verify(jwtService, never()).obtenerUsuarioId(anyString());
        }
    }

    @Test
    void unTokenInvalidoNoRompeElCatalogoPublico() throws Exception {
        // Un token vencido guardado en el navegador no tiene que impedir ver el catálogo.
        given(jwtService.obtenerUsuarioId(TOKEN)).willReturn(Optional.empty());

        mockMvc.perform(get("/api/publico/prueba").header("Authorization", "Bearer " + TOKEN))
                .andExpect(status().isOk());
    }

    @RestController
    static class ControladorDePrueba {

        @GetMapping(PANEL)
        String panel(@AuthenticationPrincipal UsuarioActual usuario) {
            return usuario.usuarioId() + "-" + usuario.perfumeriaId();
        }

        @GetMapping("/api/publico/prueba")
        void publico() {
        }
    }
}
