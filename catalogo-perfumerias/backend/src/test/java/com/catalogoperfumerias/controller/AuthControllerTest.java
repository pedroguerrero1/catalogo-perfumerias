package com.catalogoperfumerias.controller;

import com.catalogoperfumerias.dto.LoginRequestDTO;
import com.catalogoperfumerias.dto.LoginResponseDTO;
import com.catalogoperfumerias.exception.CredencialesInvalidasException;
import com.catalogoperfumerias.security.SecurityConfig;
import com.catalogoperfumerias.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** El service está mockeado: acá se prueba que la ruta es pública, la validación y el formato del 401. */
@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
class AuthControllerTest {

    private static final String URL = "/api/auth/login";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    private static String body(String email, String contrasena) {
        return """
                {"email": "%s", "contrasena": "%s"}
                """.formatted(email, contrasena);
    }

    @Test
    void loginCorrectoDevuelveElTokenSinEstarAutenticado() throws Exception {
        given(authService.login(new LoginRequestDTO("admin@lumiere.test", "demo1234")))
                .willReturn(new LoginResponseDTO("token-de-prueba"));

        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .content(body("admin@lumiere.test", "demo1234")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("token-de-prueba"));
    }

    @Test
    void credencialesInvalidasDevuelve401ConElMensajeGenerico() throws Exception {
        given(authService.login(any())).willThrow(new CredencialesInvalidasException());

        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .content(body("admin@lumiere.test", "otra")))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Credenciales inválidas"))
                .andExpect(jsonPath("$.detail").value("Email o contraseña incorrectos"));
    }

    @Test
    void camposVaciosDevuelve400SinLlamarAlService() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(body("", "")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.email").value("El email es obligatorio"))
                .andExpect(jsonPath("$.errores.contrasena").value("La contraseña es obligatoria"));
        verifyNoInteractions(authService);
    }

    @Test
    void emailConFormatoInvalidoDevuelve400() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(body("no-es-un-email", "demo1234")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.email").value("El email no tiene un formato válido"));
        verifyNoInteractions(authService);
    }

    @Test
    void sinBodyDevuelve400() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(authService);
    }

    @Test
    void soloAceptaPost() throws Exception {
        // Un GET no tiene que devolver un token ni dejar las credenciales en la URL o en logs de acceso.
        mockMvc.perform(get(URL)).andExpect(status().isMethodNotAllowed());
    }

    @Test
    void elServiceRecibeLosDatosDelBody() throws Exception {
        given(authService.login(any())).willReturn(new LoginResponseDTO("t"));

        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                .content(body("admin@ambar.test", "demo1234")));

        verify(authService).login(new LoginRequestDTO("admin@ambar.test", "demo1234"));
    }
}
