package com.catalogoperfumerias.controller;

import com.catalogoperfumerias.dto.CategoriaRequestDTO;
import com.catalogoperfumerias.dto.CategoriaResponseDTO;
import com.catalogoperfumerias.exception.ConflictoException;
import com.catalogoperfumerias.exception.RecursoNoEncontradoException;
import com.catalogoperfumerias.security.SecurityConfig;
import com.catalogoperfumerias.security.UsuarioDePrueba;
import com.catalogoperfumerias.service.CategoriaService;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Mismo enfoque que MarcaControllerTest: service mockeado; se prueban rutas, status codes, validación,
 * permisos y que la perfumería salga del usuario. Además: la descripción opcional y que el slug no llegue del cliente.
 */
@WebMvcTest(CategoriaController.class)
@Import(SecurityConfig.class)
class CategoriaControllerTest {

    private static final String URL = "/api/admin/categorias";
    private static final Long PERFUMERIA_ID = 1L;

    private static final CategoriaResponseDTO HOMBRE =
            new CategoriaResponseDTO(7L, "Perfumes de hombre", "perfumes-de-hombre", "Fragancias masculinas");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CategoriaService categoriaService;

    @Test
    void listarDevuelveLasCategoriasDeLaPerfumeriaDelUsuario() throws Exception {
        given(categoriaService.listar(PERFUMERIA_ID)).willReturn(List.of(HOMBRE));

        mockMvc.perform(get(URL).with(UsuarioDePrueba.admin(PERFUMERIA_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].slug").value("perfumes-de-hombre"));
    }

    @Test
    void obtenerDevuelveLaCategoriaConSuSlug() throws Exception {
        given(categoriaService.obtener(7L, PERFUMERIA_ID)).willReturn(HOMBRE);

        mockMvc.perform(get(URL + "/7").with(UsuarioDePrueba.admin(PERFUMERIA_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Perfumes de hombre"))
                .andExpect(jsonPath("$.slug").value("perfumes-de-hombre"))
                .andExpect(jsonPath("$.descripcion").value("Fragancias masculinas"));
    }

    @Test
    void obtenerUnaCategoriaInexistenteODeOtraPerfumeriaResponde404() throws Exception {
        given(categoriaService.obtener(99L, PERFUMERIA_ID))
                .willThrow(new RecursoNoEncontradoException("Categoría", 99L));

        mockMvc.perform(get(URL + "/99").with(UsuarioDePrueba.admin(PERFUMERIA_ID)))
                .andExpect(status().isNotFound());
    }

    @Test
    void unIdQueNoEsNumeroResponde400() throws Exception {
        mockMvc.perform(get(URL + "/abc").with(UsuarioDePrueba.admin(PERFUMERIA_ID)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(categoriaService);
    }

    @Nested
    class Crear {

        @Test
        void responde201ConLocation() throws Exception {
            given(categoriaService.crear(
                    new CategoriaRequestDTO("Perfumes de hombre", "Fragancias masculinas"), PERFUMERIA_ID))
                    .willReturn(HOMBRE);

            mockMvc.perform(post(URL).with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"nombre": "Perfumes de hombre", "descripcion": "Fragancias masculinas"}
                                    """))
                    .andExpect(status().isCreated())
                    .andExpect(header().string("Location", "http://localhost/api/admin/categorias/7"))
                    .andExpect(jsonPath("$.slug").value("perfumes-de-hombre"));
        }

        @Test
        void sinDescripcionTambienEsValida() throws Exception {
            given(categoriaService.crear(new CategoriaRequestDTO("Unisex", null), PERFUMERIA_ID))
                    .willReturn(new CategoriaResponseDTO(8L, "Unisex", "unisex", null));

            mockMvc.perform(post(URL).with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"nombre": "Unisex"}
                                    """))
                    .andExpect(status().isCreated());
        }

        @Test
        void ignoraElSlugYLaPerfumeriaEnviadosEnElBody() throws Exception {
            // El slug lo genera el backend (D-014) y la perfumería sale del usuario autenticado:
            // ninguno de los dos llega al service aunque el cliente los mande.
            given(categoriaService.crear(any(), anyLong())).willReturn(HOMBRE);

            mockMvc.perform(post(URL).with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"nombre": "Perfumes de hombre", "slug": "otro-slug", "perfumeriaId": 2}
                                    """))
                    .andExpect(status().isCreated());

            verify(categoriaService).crear(new CategoriaRequestDTO("Perfumes de hombre", null), PERFUMERIA_ID);
        }

        @Test
        void conNombreVacioResponde400SinLlamarAlService() throws Exception {
            mockMvc.perform(post(URL).with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"nombre": ""}
                                    """))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores.nombre").value("El nombre es obligatorio"));

            verifyNoInteractions(categoriaService);
        }

        @Test
        void conCamposDemasiadoLargosResponde400ConCadaError() throws Exception {
            String nombre = "a".repeat(81);
            String descripcion = "b".repeat(501);

            mockMvc.perform(post(URL).with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"nombre\": \"" + nombre + "\", \"descripcion\": \"" + descripcion + "\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores.nombre").value("El nombre no puede superar los 80 caracteres"))
                    .andExpect(jsonPath("$.errores.descripcion")
                            .value("La descripción no puede superar los 500 caracteres"));

            verifyNoInteractions(categoriaService);
        }

        @Test
        void conNombreRepetidoResponde409() throws Exception {
            given(categoriaService.crear(any(), eq(PERFUMERIA_ID)))
                    .willThrow(new ConflictoException("Ya existe una categoría con el nombre Unisex"));

            mockMvc.perform(post(URL).with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"nombre": "Unisex"}
                                    """))
                    .andExpect(status().isConflict());
        }
    }

    @Test
    void actualizarResponde200ConLaCategoriaEditada() throws Exception {
        CategoriaRequestDTO request = new CategoriaRequestDTO("Hombre", "Nueva descripción");
        given(categoriaService.actualizar(7L, request, PERFUMERIA_ID))
                .willReturn(new CategoriaResponseDTO(7L, "Hombre", "perfumes-de-hombre", "Nueva descripción"));

        mockMvc.perform(put(URL + "/7").with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre": "Hombre", "descripcion": "Nueva descripción"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Hombre"))
                // El slug no cambia al editar el nombre: las URLs públicas quedan estables (D-014).
                .andExpect(jsonPath("$.slug").value("perfumes-de-hombre"));
    }

    @Test
    void actualizarUnaCategoriaDeOtraPerfumeriaResponde404() throws Exception {
        given(categoriaService.actualizar(eq(99L), any(), eq(PERFUMERIA_ID)))
                .willThrow(new RecursoNoEncontradoException("Categoría", 99L));

        mockMvc.perform(put(URL + "/99").with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre": "Hombre"}
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    void eliminarResponde204SinCuerpo() throws Exception {
        mockMvc.perform(delete(URL + "/7").with(UsuarioDePrueba.admin(PERFUMERIA_ID)))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(categoriaService).eliminar(7L, PERFUMERIA_ID);
    }

    @Test
    void eliminarUnaCategoriaConProductosResponde409() throws Exception {
        willThrow(new ConflictoException("La categoría tiene productos: no se puede eliminar (D-009)"))
                .given(categoriaService).eliminar(7L, PERFUMERIA_ID);

        mockMvc.perform(delete(URL + "/7").with(UsuarioDePrueba.admin(PERFUMERIA_ID)))
                .andExpect(status().isConflict());
    }

    @Test
    void sinAutenticarResponde401SinLlamarAlService() throws Exception {
        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre": "Unisex"}
                                """))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(categoriaService);
    }
}
