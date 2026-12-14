package com.catalogoperfumerias.controller;

import com.catalogoperfumerias.dto.TipoProductoRequestDTO;
import com.catalogoperfumerias.dto.TipoProductoResponseDTO;
import com.catalogoperfumerias.exception.ConflictoException;
import com.catalogoperfumerias.exception.RecursoNoEncontradoException;
import com.catalogoperfumerias.security.SecurityConfig;
import com.catalogoperfumerias.security.UsuarioDePrueba;
import com.catalogoperfumerias.service.TipoProductoService;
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
 * El service está mockeado: su lógica ya tiene tests propios. Acá se prueba lo que agrega el controller:
 * rutas, status codes, validación del body, permisos y que la perfumería salga del usuario autenticado.
 */
@WebMvcTest(TipoProductoController.class)
@Import(SecurityConfig.class)
class TipoProductoControllerTest {

    private static final String URL = "/api/admin/tipos-producto";
    private static final Long PERFUMERIA_ID = 1L;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TipoProductoService tipoProductoService;

    @Test
    void listarDevuelveLosTiposDeLaPerfumeriaDelUsuario() throws Exception {
        given(tipoProductoService.listar(PERFUMERIA_ID))
                .willReturn(List.of(new TipoProductoResponseDTO(1L, "EDP"), new TipoProductoResponseDTO(2L, "EDT")));

        mockMvc.perform(get(URL).with(UsuarioDePrueba.admin(PERFUMERIA_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].nombre").value("EDP"));
    }

    @Test
    void obtenerDevuelveElTipo() throws Exception {
        given(tipoProductoService.obtener(5L, PERFUMERIA_ID)).willReturn(new TipoProductoResponseDTO(5L, "EDT"));

        mockMvc.perform(get(URL + "/5").with(UsuarioDePrueba.admin(PERFUMERIA_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.nombre").value("EDT"));
    }

    @Test
    void obtenerUnTipoInexistenteODeOtraPerfumeriaResponde404() throws Exception {
        given(tipoProductoService.obtener(99L, PERFUMERIA_ID)).willThrow(new RecursoNoEncontradoException("Tipo de producto", 99L));

        mockMvc.perform(get(URL + "/99").with(UsuarioDePrueba.admin(PERFUMERIA_ID)))
                .andExpect(status().isNotFound());
    }

    @Test
    void unIdQueNoEsNumeroResponde400() throws Exception {
        mockMvc.perform(get(URL + "/abc").with(UsuarioDePrueba.admin(PERFUMERIA_ID)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(tipoProductoService);
    }

    @Nested
    class Crear {

        @Test
        void responde201ConLocation() throws Exception {
            given(tipoProductoService.crear(new TipoProductoRequestDTO("EDT"), PERFUMERIA_ID))
                    .willReturn(new TipoProductoResponseDTO(7L, "EDT"));

            mockMvc.perform(post(URL).with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"nombre": "EDT"}
                                    """))
                    .andExpect(status().isCreated())
                    .andExpect(header().string("Location", "http://localhost/api/admin/tipos-producto/7"))
                    .andExpect(jsonPath("$.id").value(7));
        }

        @Test
        void ignoraUnaPerfumeriaEnviadaEnElBody() throws Exception {
            // Regla multi-tenant: aunque el cliente mande otra perfumería, se usa la del usuario autenticado.
            given(tipoProductoService.crear(any(), anyLong())).willReturn(new TipoProductoResponseDTO(7L, "EDT"));

            mockMvc.perform(post(URL).with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"nombre": "EDT", "perfumeriaId": 2}
                                    """))
                    .andExpect(status().isCreated());

            verify(tipoProductoService).crear(new TipoProductoRequestDTO("EDT"), PERFUMERIA_ID);
        }

        @Test
        void conNombreVacioResponde400SinLlamarAlService() throws Exception {
            mockMvc.perform(post(URL).with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"nombre": "  "}
                                    """))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores.nombre").value("El nombre es obligatorio"));

            verifyNoInteractions(tipoProductoService);
        }

        @Test
        void conNombreDemasiadoLargoResponde400() throws Exception {
            String nombre = "a".repeat(51);

            mockMvc.perform(post(URL).with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"nombre\": \"" + nombre + "\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores.nombre").value("El nombre no puede superar los 50 caracteres"));
        }

        @Test
        void conNombreRepetidoResponde409() throws Exception {
            given(tipoProductoService.crear(any(), eq(PERFUMERIA_ID)))
                    .willThrow(new ConflictoException("Ya existe un tipo de producto con el nombre EDT"));

            mockMvc.perform(post(URL).with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"nombre": "EDT"}
                                    """))
                    .andExpect(status().isConflict());
        }
    }

    @Test
    void actualizarResponde200ConElTipoEditado() throws Exception {
        given(tipoProductoService.actualizar(5L, new TipoProductoRequestDTO("EDT"), PERFUMERIA_ID))
                .willReturn(new TipoProductoResponseDTO(5L, "EDT"));

        mockMvc.perform(put(URL + "/5").with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre": "EDT"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("EDT"));
    }

    @Test
    void actualizarSinBodyResponde400() throws Exception {
        mockMvc.perform(put(URL + "/5").with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(tipoProductoService);
    }

    @Test
    void eliminarResponde204SinCuerpo() throws Exception {
        mockMvc.perform(delete(URL + "/5").with(UsuarioDePrueba.admin(PERFUMERIA_ID)))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(tipoProductoService).eliminar(5L, PERFUMERIA_ID);
    }

    @Test
    void eliminarUnTipoConProductosResponde409() throws Exception {
        willThrow(new ConflictoException("El tipo de producto tiene productos: no se puede eliminar (D-009)"))
                .given(tipoProductoService).eliminar(5L, PERFUMERIA_ID);

        mockMvc.perform(delete(URL + "/5").with(UsuarioDePrueba.admin(PERFUMERIA_ID)))
                .andExpect(status().isConflict());
    }

    @Test
    void sinAutenticarResponde401SinLlamarAlService() throws Exception {
        mockMvc.perform(get(URL))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(tipoProductoService);
    }
}
