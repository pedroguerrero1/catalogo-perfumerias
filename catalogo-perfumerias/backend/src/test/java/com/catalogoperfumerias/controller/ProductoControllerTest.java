package com.catalogoperfumerias.controller;

import com.catalogoperfumerias.dto.ActivoRequestDTO;
import com.catalogoperfumerias.dto.CategoriaResponseDTO;
import com.catalogoperfumerias.dto.MarcaResponseDTO;
import com.catalogoperfumerias.dto.PrecioRequestDTO;
import com.catalogoperfumerias.dto.ProductoRequestDTO;
import com.catalogoperfumerias.dto.ProductoResponseDTO;
import com.catalogoperfumerias.dto.StockRequestDTO;
import com.catalogoperfumerias.dto.TipoProductoResponseDTO;
import com.catalogoperfumerias.entity.Genero;
import com.catalogoperfumerias.exception.RecursoNoEncontradoException;
import com.catalogoperfumerias.security.SeguridadDePrueba;
import com.catalogoperfumerias.security.UsuarioDePrueba;
import com.catalogoperfumerias.service.ProductoService;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Service mockeado (su lógica tiene tests propios). Se prueban rutas, status codes, validación del body
 * y de los parámetros del listado, permisos y que la perfumería salga siempre del usuario autenticado.
 */
@WebMvcTest(ProductoController.class)
@SeguridadDePrueba
class ProductoControllerTest {

    private static final String URL = "/api/admin/productos";
    private static final Long PERFUMERIA_ID = 1L;

    private static final ProductoResponseDTO SAUVAGE = new ProductoResponseDTO(
            9L, "Sauvage", "dior-sauvage-edp-100ml",
            new MarcaResponseDTO(2L, "Dior"),
            new CategoriaResponseDTO(3L, "Hombre", "hombre", null),
            new TipoProductoResponseDTO(4L, "EDP"),
            Genero.HOMBRE, 100, new BigDecimal("150000.00"), 5, true,
            null, "Bergamota", "Pimienta", "Ambroxan", null);

    /** Formulario válido: cada test de validación rompe un solo dato a partir de este. */
    private static final String FORMULARIO_VALIDO = """
            {"nombre": "Sauvage", "marcaId": 2, "categoriaId": 3, "tipoProductoId": 4,
             "genero": "HOMBRE", "mililitros": 100, "precio": 150000.00, "stock": 5,
             "notasSalida": "Bergamota", "notasCorazon": "Pimienta", "notasFondo": "Ambroxan"}
            """;

    private static final ProductoRequestDTO REQUEST_VALIDO = new ProductoRequestDTO(
            "Sauvage", 2L, 3L, 4L, Genero.HOMBRE, 100, new BigDecimal("150000.00"), 5,
            null, "Bergamota", "Pimienta", "Ambroxan");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductoService productoService;

    @Nested
    class Listar {

        @Test
        void sinParametrosUsaLaPrimeraPaginaDe20OrdenadaPorNombre() throws Exception {
            given(productoService.listar(eq(PERFUMERIA_ID), any(), any()))
                    .willReturn(new PageImpl<>(List.of(SAUVAGE), PageRequest.of(0, 20), 1));

            mockMvc.perform(get(URL).with(UsuarioDePrueba.admin(PERFUMERIA_ID)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.contenido.length()").value(1))
                    .andExpect(jsonPath("$.contenido[0].slug").value("dior-sauvage-edp-100ml"))
                    .andExpect(jsonPath("$.contenido[0].marca.nombre").value("Dior"))
                    .andExpect(jsonPath("$.pagina").value(0))
                    .andExpect(jsonPath("$.tamanio").value(20))
                    .andExpect(jsonPath("$.totalElementos").value(1))
                    .andExpect(jsonPath("$.totalPaginas").value(1));

            Pageable pedido = pageableRecibido();
            assertThat(pedido.getPageNumber()).isZero();
            assertThat(pedido.getPageSize()).isEqualTo(20);
            assertThat(pedido.getSort()).isEqualTo(Sort.by("nombre").and(Sort.by("id")));
        }

        @Test
        void pasaPaginaTamanioYOrdenAlService() throws Exception {
            given(productoService.listar(eq(PERFUMERIA_ID), any(), any())).willReturn(Page.empty());

            mockMvc.perform(get(URL).with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                            .param("pagina", "2")
                            .param("tamanio", "50")
                            .param("orden", "PRECIO_DESC"))
                    .andExpect(status().isOk());

            Pageable pedido = pageableRecibido();
            assertThat(pedido.getPageNumber()).isEqualTo(2);
            assertThat(pedido.getPageSize()).isEqualTo(50);
            assertThat(pedido.getSort()).isEqualTo(Sort.by(Sort.Direction.DESC, "precio").and(Sort.by("id")));
        }

        @Test
        void unTamanioMayorAlMaximoResponde400() throws Exception {
            mockMvc.perform(get(URL).with(UsuarioDePrueba.admin(PERFUMERIA_ID)).param("tamanio", "101"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores.tamanio").value("El tamaño no puede superar 100"));

            verifyNoInteractions(productoService);
        }

        @Test
        void unaPaginaNegativaResponde400() throws Exception {
            mockMvc.perform(get(URL).with(UsuarioDePrueba.admin(PERFUMERIA_ID)).param("pagina", "-1"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores.pagina").value("La página no puede ser negativa"));

            verifyNoInteractions(productoService);
        }

        @Test
        void unOrdenQueNoExisteResponde400() throws Exception {
            // Lista cerrada (D-025): no se puede ordenar por un campo cualquiera, como la perfumería.
            mockMvc.perform(get(URL).with(UsuarioDePrueba.admin(PERFUMERIA_ID)).param("orden", "perfumeria.id"))
                    .andExpect(status().isBadRequest());

            verifyNoInteractions(productoService);
        }

        @Test
        void sinBusquedaLePasaNullAlService() throws Exception {
            given(productoService.listar(eq(PERFUMERIA_ID), any(), any())).willReturn(Page.empty());

            mockMvc.perform(get(URL).with(UsuarioDePrueba.admin(PERFUMERIA_ID))).andExpect(status().isOk());

            verify(productoService).listar(eq(PERFUMERIA_ID), isNull(), any());
        }

        @Test
        void pasaLaBusquedaAlService() throws Exception {
            given(productoService.listar(eq(PERFUMERIA_ID), any(), any())).willReturn(Page.empty());

            mockMvc.perform(get(URL).with(UsuarioDePrueba.admin(PERFUMERIA_ID)).param("buscar", "sauv"))
                    .andExpect(status().isOk());

            verify(productoService).listar(eq(PERFUMERIA_ID), eq("sauv"), any());
        }

        @Test
        void unaBusquedaDeMasDe100CaracteresResponde400() throws Exception {
            mockMvc.perform(get(URL).with(UsuarioDePrueba.admin(PERFUMERIA_ID)).param("buscar", "a".repeat(101)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores.buscar").value("La búsqueda no puede superar los 100 caracteres"));

            verifyNoInteractions(productoService);
        }

        private Pageable pageableRecibido() {
            ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
            verify(productoService).listar(eq(PERFUMERIA_ID), any(), captor.capture());
            return captor.getValue();
        }
    }

    @Test
    void obtenerDevuelveElProducto() throws Exception {
        given(productoService.obtener(9L, PERFUMERIA_ID)).willReturn(SAUVAGE);

        mockMvc.perform(get(URL + "/9").with(UsuarioDePrueba.admin(PERFUMERIA_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Sauvage"))
                .andExpect(jsonPath("$.precio").value(150000.00));
    }

    @Test
    void obtenerUnProductoInexistenteODeOtraPerfumeriaResponde404() throws Exception {
        given(productoService.obtener(99L, PERFUMERIA_ID))
                .willThrow(new RecursoNoEncontradoException("Producto", 99L));

        mockMvc.perform(get(URL + "/99").with(UsuarioDePrueba.admin(PERFUMERIA_ID)))
                .andExpect(status().isNotFound());
    }

    @Nested
    class Crear {

        @Test
        void responde201ConLocation() throws Exception {
            given(productoService.crear(REQUEST_VALIDO, PERFUMERIA_ID)).willReturn(SAUVAGE);

            mockMvc.perform(post(URL).with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(FORMULARIO_VALIDO))
                    .andExpect(status().isCreated())
                    .andExpect(header().string("Location", "http://localhost/api/admin/productos/9"))
                    .andExpect(jsonPath("$.slug").value("dior-sauvage-edp-100ml"));
        }

        @Test
        void ignoraPerfumeriaSlugYActivoEnviadosEnElBody() throws Exception {
            // La perfumería sale del usuario (D-021), el slug lo genera el backend (D-014)
            // y el producto nace activo: ninguno de los tres se acepta del cliente.
            given(productoService.crear(any(), anyLong())).willReturn(SAUVAGE);
            String conCamposExtra = FORMULARIO_VALIDO.replace("{",
                    "{\"perfumeriaId\": 2, \"slug\": \"otro\", \"activo\": false, ");

            mockMvc.perform(post(URL).with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(conCamposExtra))
                    .andExpect(status().isCreated());

            verify(productoService).crear(REQUEST_VALIDO, PERFUMERIA_ID);
        }

        @Test
        void sinLosCamposObligatoriosResponde400ConCadaError() throws Exception {
            mockMvc.perform(post(URL).with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores.nombre").value("El nombre es obligatorio"))
                    .andExpect(jsonPath("$.errores.marcaId").value("La marca es obligatoria"))
                    .andExpect(jsonPath("$.errores.categoriaId").value("La categoría es obligatoria"))
                    .andExpect(jsonPath("$.errores.tipoProductoId").value("El tipo de producto es obligatorio"))
                    .andExpect(jsonPath("$.errores.genero").value("El género es obligatorio"))
                    .andExpect(jsonPath("$.errores.mililitros").value("Los mililitros son obligatorios"))
                    .andExpect(jsonPath("$.errores.precio").value("El precio es obligatorio"))
                    .andExpect(jsonPath("$.errores.stock").value("El stock es obligatorio"));

            verifyNoInteractions(productoService);
        }

        @Test
        void conValoresFueraDeRangoResponde400() throws Exception {
            String fueraDeRango = FORMULARIO_VALIDO
                    .replace("\"mililitros\": 100", "\"mililitros\": 0")
                    .replace("\"precio\": 150000.00", "\"precio\": 10.999")
                    .replace("\"stock\": 5", "\"stock\": -1");

            mockMvc.perform(post(URL).with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(fueraDeRango))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores.mililitros").value("Los mililitros tienen que ser mayores a 0"))
                    .andExpect(jsonPath("$.errores.precio")
                            .value("El precio admite hasta 10 dígitos enteros y 2 decimales"))
                    .andExpect(jsonPath("$.errores.stock").value("El stock no puede ser negativo"));

            verifyNoInteractions(productoService);
        }

        @Test
        void conUnGeneroQueNoExisteResponde400() throws Exception {
            mockMvc.perform(post(URL).with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(FORMULARIO_VALIDO.replace("HOMBRE", "NIÑOS")))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.title").value("Cuerpo de la petición inválido"));

            verifyNoInteractions(productoService);
        }

        @Test
        void conUnaMarcaDeOtraPerfumeriaResponde404() throws Exception {
            // D-013: el service busca la marca en la perfumería del usuario y no la encuentra.
            given(productoService.crear(any(), eq(PERFUMERIA_ID)))
                    .willThrow(new RecursoNoEncontradoException("Marca", 2L));

            mockMvc.perform(post(URL).with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(FORMULARIO_VALIDO))
                    .andExpect(status().isNotFound());
        }
    }

    @Test
    void actualizarResponde200ConElProductoEditado() throws Exception {
        given(productoService.actualizar(9L, REQUEST_VALIDO, PERFUMERIA_ID)).willReturn(SAUVAGE);

        mockMvc.perform(put(URL + "/9").with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(FORMULARIO_VALIDO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(9));
    }

    @Nested
    class CambiosRapidos {

        @Test
        void cambiarStockResponde200() throws Exception {
            given(productoService.cambiarStock(9L, new StockRequestDTO(12), PERFUMERIA_ID)).willReturn(SAUVAGE);

            mockMvc.perform(patch(URL + "/9/stock").with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"stock": 12}
                                    """))
                    .andExpect(status().isOk());

            verify(productoService).cambiarStock(9L, new StockRequestDTO(12), PERFUMERIA_ID);
        }

        @Test
        void unStockNegativoResponde400() throws Exception {
            mockMvc.perform(patch(URL + "/9/stock").with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"stock": -3}
                                    """))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores.stock").value("El stock no puede ser negativo"));

            verifyNoInteractions(productoService);
        }

        @Test
        void cambiarPrecioResponde200() throws Exception {
            PrecioRequestDTO request = new PrecioRequestDTO(new BigDecimal("99999.99"));
            given(productoService.cambiarPrecio(9L, request, PERFUMERIA_ID)).willReturn(SAUVAGE);

            mockMvc.perform(patch(URL + "/9/precio").with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"precio": 99999.99}
                                    """))
                    .andExpect(status().isOk());

            verify(productoService).cambiarPrecio(9L, request, PERFUMERIA_ID);
        }

        @Test
        void unPrecioNegativoResponde400() throws Exception {
            mockMvc.perform(patch(URL + "/9/precio").with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"precio": -1}
                                    """))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores.precio").value("El precio no puede ser negativo"));

            verifyNoInteractions(productoService);
        }

        @Test
        void ocultarUnProductoResponde200() throws Exception {
            given(productoService.cambiarActivo(9L, new ActivoRequestDTO(false), PERFUMERIA_ID)).willReturn(SAUVAGE);

            mockMvc.perform(patch(URL + "/9/activo").with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"activo": false}
                                    """))
                    .andExpect(status().isOk());

            verify(productoService).cambiarActivo(9L, new ActivoRequestDTO(false), PERFUMERIA_ID);
        }

        @Test
        void unBodySinElCampoActivoResponde400YNoOcultaElProducto() throws Exception {
            // Por eso ActivoRequestDTO usa Boolean: con boolean, {} llegaría como false y ocultaría el producto.
            mockMvc.perform(patch(URL + "/9/activo").with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores.activo").value("El campo activo es obligatorio"));

            verifyNoInteractions(productoService);
        }

        @Test
        void unCambioRapidoSobreUnProductoDeOtraPerfumeriaResponde404() throws Exception {
            given(productoService.cambiarStock(eq(99L), any(), eq(PERFUMERIA_ID)))
                    .willThrow(new RecursoNoEncontradoException("Producto", 99L));

            mockMvc.perform(patch(URL + "/99/stock").with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"stock": 1}
                                    """))
                    .andExpect(status().isNotFound());
        }
    }

    @Nested
    class Imagen {

        private final MockMultipartFile foto = new MockMultipartFile("archivo", "sauvage.jpg", "image/jpeg",
                new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF});

        @Test
        void subirResponde200ConElProductoYPasaElArchivoYLaPerfumeriaDelUsuario() throws Exception {
            given(productoService.cambiarImagen(eq(9L), any(), eq(PERFUMERIA_ID))).willReturn(SAUVAGE);

            mockMvc.perform(multipart(URL + "/9/imagen").file(foto).with(UsuarioDePrueba.admin(PERFUMERIA_ID)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(9));

            ArgumentCaptor<MultipartFile> archivo = ArgumentCaptor.forClass(MultipartFile.class);
            verify(productoService).cambiarImagen(eq(9L), archivo.capture(), eq(PERFUMERIA_ID));
            assertThat(archivo.getValue().getOriginalFilename()).isEqualTo("sauvage.jpg");
        }

        @Test
        void sinLaParteArchivoResponde400SinLlamarAlService() throws Exception {
            MockMultipartFile otraParte = new MockMultipartFile("imagen", "sauvage.jpg", "image/jpeg", new byte[]{1});

            mockMvc.perform(multipart(URL + "/9/imagen").file(otraParte).with(UsuarioDePrueba.admin(PERFUMERIA_ID)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail").value("Elegí una imagen para subir"));

            verifyNoInteractions(productoService);
        }

        @Test
        void conJsonEnVezDeMultipartResponde415() throws Exception {
            mockMvc.perform(post(URL + "/9/imagen").with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))
                    .andExpect(status().isUnsupportedMediaType());

            verifyNoInteractions(productoService);
        }

        @Test
        void subirAUnProductoDeOtraPerfumeriaResponde404() throws Exception {
            given(productoService.cambiarImagen(eq(9L), any(), eq(PERFUMERIA_ID)))
                    .willThrow(new RecursoNoEncontradoException("Producto", 9L));

            mockMvc.perform(multipart(URL + "/9/imagen").file(foto).with(UsuarioDePrueba.admin(PERFUMERIA_ID)))
                    .andExpect(status().isNotFound());
        }

        @Test
        void quitarResponde200ConElProducto() throws Exception {
            given(productoService.quitarImagen(9L, PERFUMERIA_ID)).willReturn(SAUVAGE);

            mockMvc.perform(delete(URL + "/9/imagen").with(UsuarioDePrueba.admin(PERFUMERIA_ID)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.imagenUrl").isEmpty());
        }

        @Test
        void sinRolAdminNoPuedeSubirImagenes() throws Exception {
            mockMvc.perform(multipart(URL + "/9/imagen").file(foto).with(UsuarioDePrueba.sinRol(PERFUMERIA_ID)))
                    .andExpect(status().isForbidden());

            verifyNoInteractions(productoService);
        }
    }

    @Test
    void eliminarResponde204SinCuerpo() throws Exception {
        mockMvc.perform(delete(URL + "/9").with(UsuarioDePrueba.admin(PERFUMERIA_ID)))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(productoService).eliminar(9L, PERFUMERIA_ID);
    }

    @Test
    void sinAutenticarResponde401SinLlamarAlService() throws Exception {
        mockMvc.perform(patch(URL + "/9/stock")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"stock": 0}
                                """))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(productoService);
    }
}
