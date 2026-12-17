package com.catalogoperfumerias.service;

import com.catalogoperfumerias.dto.FiltroCatalogoDTO;
import com.catalogoperfumerias.dto.OrdenProductoPublico;
import com.catalogoperfumerias.dto.ProductoPublicoResponseDTO;
import com.catalogoperfumerias.entity.Categoria;
import com.catalogoperfumerias.entity.Genero;
import com.catalogoperfumerias.entity.Marca;
import com.catalogoperfumerias.entity.Perfumeria;
import com.catalogoperfumerias.entity.Producto;
import com.catalogoperfumerias.entity.TipoProducto;
import com.catalogoperfumerias.exception.RecursoNoEncontradoException;
import com.catalogoperfumerias.mapper.CategoriaMapper;
import com.catalogoperfumerias.mapper.MarcaMapper;
import com.catalogoperfumerias.mapper.PerfumeriaMapper;
import com.catalogoperfumerias.mapper.ProductoMapper;
import com.catalogoperfumerias.mapper.TipoProductoMapper;
import com.catalogoperfumerias.repository.PerfumeriaRepository;
import com.catalogoperfumerias.repository.ProductoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests unitarios de ProductoPublicoService: repositorios mockeados, mappers reales.
 * Las condiciones del WHERE (activos, filtros, perfumería) se prueban contra MySQL en CatalogoPublicoRepositoryTest.
 */
@ExtendWith(MockitoExtension.class)
class ProductoPublicoServiceTest {

    private static final Long PERFUMERIA_A = 1L;
    private static final Pageable PRIMERA_PAGINA = PageRequest.of(0, 20, OrdenProductoPublico.NOMBRE.aSort());

    @Mock
    private PerfumeriaRepository perfumeriaRepository;

    @Mock
    private ProductoRepository productoRepository;

    private ProductoPublicoService productoPublicoService;

    @BeforeEach
    void setUp() {
        ProductoMapper mapper = new ProductoMapper(new MarcaMapper(), new CategoriaMapper(), new TipoProductoMapper());
        // PerfumeriaService real sobre el repositorio mockeado: los 404 de perfumería prueban la regla de verdad.
        // Solo se usa la búsqueda por slug: imágenes, eventos y credenciales no intervienen.
        PerfumeriaService perfumeriaService =
                new PerfumeriaService(perfumeriaRepository, new PerfumeriaMapper(), null, null, null);
        productoPublicoService = new ProductoPublicoService(perfumeriaService, productoRepository, mapper);
    }

    @Nested
    class ConPerfumeriaInexistenteOInactiva {

        @BeforeEach
        void sinPerfumeria() {
            // El repositorio ya trata igual a una inexistente y a una inactiva (findBySlugAndActivaTrue).
            when(perfumeriaRepository.findBySlugAndActivaTrue("cerrada")).thenReturn(Optional.empty());
        }

        @Test
        void listarResponde404SinBuscarProductos() {
            assertThatThrownBy(() -> productoPublicoService.listar("cerrada", FiltroCatalogoDTO.vacio(), PRIMERA_PAGINA))
                    .isInstanceOf(RecursoNoEncontradoException.class)
                    .hasMessage("Perfumería no encontrada: cerrada");
            verify(productoRepository, never()).findAll(any(Specification.class), any(Pageable.class));
        }

        @Test
        void obtenerResponde404SinBuscarElProducto() {
            assertThatThrownBy(() -> productoPublicoService.obtener("cerrada", "sauvage-100ml"))
                    .isInstanceOf(RecursoNoEncontradoException.class);
            verify(productoRepository, never()).findByPerfumeriaIdAndSlugAndActivoTrue(anyLong(), anyString());
        }
    }

    @Nested
    class ConPerfumeriaActiva {

        @BeforeEach
        void perfumeriaA() {
            when(perfumeriaRepository.findBySlugAndActivaTrue("lumiere"))
                    .thenReturn(Optional.of(perfumeria(PERFUMERIA_A)));
        }

        @Test
        void listarDevuelveLaPaginaConDisponibleEnLugarDelStock() {
            Page<Producto> pagina = new PageImpl<>(
                    List.of(producto("Sauvage", "dior-sauvage-edp-100ml", 5), producto("Idôle", "idole", 0)),
                    PRIMERA_PAGINA, 2);
            when(productoRepository.findAll(any(Specification.class), eq(PRIMERA_PAGINA))).thenReturn(pagina);

            Page<ProductoPublicoResponseDTO> resultado =
                    productoPublicoService.listar("lumiere", FiltroCatalogoDTO.vacio(), PRIMERA_PAGINA);

            assertThat(resultado.getTotalElements()).isEqualTo(2);
            assertThat(resultado.getContent())
                    .extracting(ProductoPublicoResponseDTO::nombre, ProductoPublicoResponseDTO::disponible)
                    .containsExactly(
                            tuple("Sauvage", true),
                            tuple("Idôle", false));
        }

        @Test
        void obtenerBuscaElSlugSoloEnLaPerfumeriaDeLaUrl() {
            when(productoRepository.findByPerfumeriaIdAndSlugAndActivoTrue(PERFUMERIA_A, "dior-sauvage-edp-100ml"))
                    .thenReturn(Optional.of(producto("Sauvage", "dior-sauvage-edp-100ml", 5)));

            ProductoPublicoResponseDTO producto = productoPublicoService.obtener("lumiere", "dior-sauvage-edp-100ml");

            assertThat(producto.slug()).isEqualTo("dior-sauvage-edp-100ml");
            assertThat(producto.marca().nombre()).isEqualTo("Dior");
            assertThat(producto.disponible()).isTrue();
        }

        @Test
        void obtenerUnProductoInactivoODeOtraPerfumeriaResponde404() {
            // En los dos casos la consulta (perfumería A + slug + activo) no encuentra nada.
            when(productoRepository.findByPerfumeriaIdAndSlugAndActivoTrue(PERFUMERIA_A, "de-otra"))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> productoPublicoService.obtener("lumiere", "de-otra"))
                    .isInstanceOf(RecursoNoEncontradoException.class)
                    .hasMessage("Producto no encontrado: de-otra");
        }
    }

    private static Perfumeria perfumeria(Long id) {
        Perfumeria perfumeria = new Perfumeria();
        ReflectionTestUtils.setField(perfumeria, "id", id);
        perfumeria.setSlug("lumiere");
        return perfumeria;
    }

    private static Producto producto(String nombre, String slug, int stock) {
        Marca dior = new Marca();
        ReflectionTestUtils.setField(dior, "id", 10L);
        dior.setNombre("Dior");
        Categoria perfumes = new Categoria();
        ReflectionTestUtils.setField(perfumes, "id", 30L);
        perfumes.setNombre("Perfumes");
        perfumes.setSlug("perfumes");
        TipoProducto edp = new TipoProducto();
        ReflectionTestUtils.setField(edp, "id", 20L);
        edp.setNombre("EDP");

        Producto producto = new Producto();
        producto.setMarca(dior);
        producto.setCategoria(perfumes);
        producto.setTipoProducto(edp);
        producto.setNombre(nombre);
        producto.setSlug(slug);
        producto.setGenero(Genero.HOMBRE);
        producto.setMililitros(100);
        producto.setPrecio(new BigDecimal("150000.00"));
        producto.setStock(stock);
        return producto;
    }
}
