package com.catalogoperfumerias.controller;

import com.catalogoperfumerias.dto.PerfumeriaPublicaResponseDTO;
import com.catalogoperfumerias.entity.ComportamientoSinStock;
import com.catalogoperfumerias.exception.RecursoNoEncontradoException;
import com.catalogoperfumerias.security.SecurityConfig;
import com.catalogoperfumerias.service.PerfumeriaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Endpoint público de la perfumería (D-004): sin login, por slug, y el mismo 404 si no existe o está inactiva. */
@WebMvcTest(PerfumeriaPublicaController.class)
@Import(SecurityConfig.class)
class PerfumeriaPublicaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PerfumeriaService perfumeriaService;

    @Test
    void sinAutenticarDevuelveLosDatosPublicos() throws Exception {
        given(perfumeriaService.obtenerPublica("lumiere")).willReturn(new PerfumeriaPublicaResponseDTO(
                "lumiere", "Lumière", "Perfumes importados", null, "#1A2B3C", "5491122334455",
                "lumiere.perfumes", "Av. Siempre Viva 742", "hola@lumiere.test",
                ComportamientoSinStock.DESHABILITAR_BOTON, "Lumière", "Perfumes importados"));

        mockMvc.perform(get("/api/publico/lumiere"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value("lumiere"))
                .andExpect(jsonPath("$.whatsapp").value("5491122334455"))
                .andExpect(jsonPath("$.seoTitulo").value("Lumière"))
                // Lo público no expone identificadores internos.
                .andExpect(jsonPath("$.id").doesNotExist())
                .andExpect(jsonPath("$.activa").doesNotExist());
    }

    @Test
    void unaPerfumeriaInexistenteOInactivaResponde404ConProblemDetail() throws Exception {
        given(perfumeriaService.obtenerPublica("no-existe"))
                .willThrow(new RecursoNoEncontradoException("Perfumería no encontrada: no-existe"));

        mockMvc.perform(get("/api/publico/no-existe"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404));
    }
}
