package com.catalogoperfumerias.controller;

import com.catalogoperfumerias.dto.CategoriaResponseDTO;
import com.catalogoperfumerias.dto.MarcaResponseDTO;
import com.catalogoperfumerias.exception.RecursoNoEncontradoException;
import com.catalogoperfumerias.security.SeguridadDePrueba;
import com.catalogoperfumerias.service.CatalogoPublicoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Categorías y marcas del catálogo público: sin login, por slug, 404 si no existe. */
@WebMvcTest(CatalogoPublicoController.class)
@SeguridadDePrueba
class CatalogoPublicoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CatalogoPublicoService catalogoPublicoService;

    @Test
    void sinAutenticarDevuelveLasCategorias() throws Exception {
        given(catalogoPublicoService.listarCategorias("lumiere")).willReturn(List.of(
                new CategoriaResponseDTO(31L, "Decants", "decants", null),
                new CategoriaResponseDTO(30L, "Perfumes", "perfumes", "Fragancias en su envase original")));

        mockMvc.perform(get("/api/publico/lumiere/categorias"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[1].slug").value("perfumes"))
                .andExpect(jsonPath("$[1].descripcion").value("Fragancias en su envase original"));
    }

    @Test
    void sinAutenticarDevuelveLaCategoriaPorSlug() throws Exception {
        given(catalogoPublicoService.obtenerCategoria("lumiere", "decants"))
                .willReturn(new CategoriaResponseDTO(31L, "Decants", "decants", null));

        mockMvc.perform(get("/api/publico/lumiere/categorias/decants"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(31))
                .andExpect(jsonPath("$.nombre").value("Decants"));
    }

    @Test
    void unaCategoriaInexistenteResponde404() throws Exception {
        given(catalogoPublicoService.obtenerCategoria("lumiere", "no-existe"))
                .willThrow(new RecursoNoEncontradoException("Categoría no encontrada: no-existe"));

        mockMvc.perform(get("/api/publico/lumiere/categorias/no-existe"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void sinAutenticarDevuelveLasMarcas() throws Exception {
        given(catalogoPublicoService.listarMarcas("lumiere")).willReturn(List.of(new MarcaResponseDTO(10L, "Dior")));

        mockMvc.perform(get("/api/publico/lumiere/marcas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[0].nombre").value("Dior"));
    }

    @Test
    void unaPerfumeriaInexistenteOInactivaResponde404() throws Exception {
        given(catalogoPublicoService.listarMarcas("cerrada"))
                .willThrow(new RecursoNoEncontradoException("Perfumería no encontrada: cerrada"));

        mockMvc.perform(get("/api/publico/cerrada/marcas"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}
