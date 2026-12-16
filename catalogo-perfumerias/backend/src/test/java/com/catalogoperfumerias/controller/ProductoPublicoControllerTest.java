package com.catalogoperfumerias.controller;

import com.catalogoperfumerias.dto.CategoriaResponseDTO;
import com.catalogoperfumerias.dto.FiltroCatalogoDTO;
import com.catalogoperfumerias.dto.MarcaResponseDTO;
import com.catalogoperfumerias.dto.OrdenProductoPublico;
import com.catalogoperfumerias.dto.ProductoPublicoResponseDTO;
import com.catalogoperfumerias.dto.TipoProductoResponseDTO;
import com.catalogoperfumerias.entity.Genero;
import com.catalogoperfumerias.exception.RecursoNoEncontradoException;
import com.catalogoperfumerias.security.SeguridadDePrueba;
import com.catalogoperfumerias.service.ProductoPublicoService;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Productos del catálogo público: sin login, por slug, filtros validados (D-025, D-031). */
@WebMvcTest(ProductoPublicoController.class)
@SeguridadDePrueba
class ProductoPublicoControllerTest {

    private static final String URL = "/api/publico/lumiere/productos";

    private static final ProductoPublicoResponseDTO SAUVAGE = new ProductoPublicoResponseDTO(
            9L, "Sauvage", "dior-sauvage-edp-100ml", new MarcaResponseDTO(10L, "Dior"),
            new CategoriaResponseDTO(30L, "Perfumes", "perfumes", null), new TipoProductoResponseDTO(20L, "EDP"),
            Genero.HOMBRE, 100, new BigDecimal("150000.00"), true, null, "Bergamota", null, null, null);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductoPublicoService productoPublicoService;

    @Nested
    class Listar {

        @Test
        void sinAutenticarDevuelveLaPaginaConLosValoresPorDefecto() throws Exception {
            given(productoPublicoService.listar(eq("lumiere"), any(), any()))
                    .willReturn(new PageImpl<>(List.of(SAUVAGE), PageRequest.of(0, 24), 1));

            mockMvc.perform(get(URL))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.contenido[0].slug").value("dior-sauvage-edp-100ml"))
                    .andExpect(jsonPath("$.contenido[0].disponible").value(true))
                    // Lo público no expone el stock exacto ni si está activo (D-031).
                    .andExpect(jsonPath("$.contenido[0].stock").doesNotExist())
                    .andExpect(jsonPath("$.contenido[0].activo").doesNotExist())
                    .andExpect(jsonPath("$.tamanio").value(24))
                    .andExpect(jsonPath("$.totalElementos").value(1));

            Pageable pageable = pageableRecibido();
            assertThat(pageable.getPageNumber()).isZero();
            assertThat(pageable.getPageSize()).isEqualTo(24);
            assertThat(pageable.getSort()).isEqualTo(OrdenProductoPublico.NOMBRE.aSort());
            assertThat(filtroRecibido()).isEqualTo(FiltroCatalogoDTO.vacio());
        }

        @Test
        void losFiltrosDeLaUrlLleganAlService() throws Exception {
            given(productoPublicoService.listar(eq("lumiere"), any(), any())).willReturn(Page.empty());

            mockMvc.perform(get(URL)
                            .param("buscar", "sauv")
                            .param("marca", "10")
                            .param("categoria", "30")
                            .param("genero", "HOMBRE")
                            .param("precioMin", "1000")
                            .param("precioMax", "200000.50")
                            .param("orden", "PRECIO_DESC")
                            .param("pagina", "2")
                            .param("tamanio", "48"))
                    .andExpect(status().isOk());

            assertThat(filtroRecibido()).isEqualTo(new FiltroCatalogoDTO("sauv", 10L, 30L, Genero.HOMBRE,
                    new BigDecimal("1000"), new BigDecimal("200000.50")));
            Pageable pageable = pageableRecibido();
            assertThat(pageable.getPageNumber()).isEqualTo(2);
            assertThat(pageable.getPageSize()).isEqualTo(48);
            assertThat(pageable.getSort()).isEqualTo(OrdenProductoPublico.PRECIO_DESC.aSort());
        }

        @Test
        void unTamanioMayorAlMaximoResponde400() throws Exception {
            mockMvc.perform(get(URL).param("tamanio", "49"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores.tamanio").value("El tamaño no puede superar 48"));

            verifyNoInteractions(productoPublicoService);
        }

        @Test
        void unOrdenDelPanelNoSeAceptaEnElCatalogo() throws Exception {
            // STOCK_ASC existe en el panel, pero el catálogo no deja ordenar por stock.
            mockMvc.perform(get(URL).param("orden", "STOCK_ASC"))
                    .andExpect(status().isBadRequest());

            verifyNoInteractions(productoPublicoService);
        }

        @Test
        void unValorQueNoSePuedeConvertirResponde400ConUnMensajeClaro() throws Exception {
            mockMvc.perform(get(URL).param("marca", "abc").param("genero", "OTRO"))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.errores.marca").value("Tiene un formato inválido"))
                    .andExpect(jsonPath("$.errores.genero").value("Tiene un formato inválido"));

            verifyNoInteractions(productoPublicoService);
        }

        @Test
        void unPrecioNegativoOUnaBusquedaMuyLargaResponden400() throws Exception {
            mockMvc.perform(get(URL).param("precioMin", "-1").param("buscar", "a".repeat(101)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores.precioMin").value("El precio mínimo no puede ser negativo"))
                    .andExpect(jsonPath("$.errores.buscar")
                            .value("La búsqueda no puede superar los 100 caracteres"));

            verifyNoInteractions(productoPublicoService);
        }

        @Test
        void unaPerfumeriaInexistenteOInactivaResponde404() throws Exception {
            given(productoPublicoService.listar(eq("cerrada"), any(), any()))
                    .willThrow(new RecursoNoEncontradoException("Perfumería no encontrada: cerrada"));

            mockMvc.perform(get("/api/publico/cerrada/productos"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404));
        }

        private Pageable pageableRecibido() {
            ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
            verify(productoPublicoService).listar(eq("lumiere"), any(), captor.capture());
            return captor.getValue();
        }

        private FiltroCatalogoDTO filtroRecibido() {
            ArgumentCaptor<FiltroCatalogoDTO> captor = ArgumentCaptor.forClass(FiltroCatalogoDTO.class);
            verify(productoPublicoService).listar(eq("lumiere"), captor.capture(), any());
            return captor.getValue();
        }
    }

    @Nested
    class Obtener {

        @Test
        void sinAutenticarDevuelveElDetalle() throws Exception {
            given(productoPublicoService.obtener("lumiere", "dior-sauvage-edp-100ml")).willReturn(SAUVAGE);

            mockMvc.perform(get(URL + "/dior-sauvage-edp-100ml"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.nombre").value("Sauvage"))
                    .andExpect(jsonPath("$.marca.nombre").value("Dior"))
                    .andExpect(jsonPath("$.notasSalida").value("Bergamota"));
        }

        @Test
        void unProductoInexistenteOInactivoResponde404() throws Exception {
            given(productoPublicoService.obtener("lumiere", "no-existe"))
                    .willThrow(new RecursoNoEncontradoException("Producto no encontrado: no-existe"));

            mockMvc.perform(get(URL + "/no-existe"))
                    .andExpect(status().isNotFound())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        }
    }
}
