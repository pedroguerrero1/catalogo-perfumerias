package com.catalogoperfumerias.service;

import com.catalogoperfumerias.dto.CategoriaRequestDTO;
import com.catalogoperfumerias.dto.CategoriaResponseDTO;
import com.catalogoperfumerias.entity.Categoria;
import com.catalogoperfumerias.entity.Perfumeria;
import com.catalogoperfumerias.exception.ConflictoException;
import com.catalogoperfumerias.exception.RecursoNoEncontradoException;
import com.catalogoperfumerias.mapper.CategoriaMapper;
import com.catalogoperfumerias.repository.CategoriaRepository;
import com.catalogoperfumerias.repository.PerfumeriaRepository;
import com.catalogoperfumerias.repository.ProductoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Tests unitarios de CategoriaService. Mismo enfoque que MarcaServiceTest: repositorios mockeados, mapper real. */
@ExtendWith(MockitoExtension.class)
class CategoriaServiceTest {

    private static final Long PERFUMERIA_A = 1L;
    private static final Long PERFUMERIA_B = 2L;

    @Mock
    private CategoriaRepository categoriaRepository;

    @Mock
    private ProductoRepository productoRepository;

    @Mock
    private PerfumeriaRepository perfumeriaRepository;

    private CategoriaService categoriaService;

    @BeforeEach
    void setUp() {
        categoriaService = new CategoriaService(
                categoriaRepository, productoRepository, perfumeriaRepository, new CategoriaMapper());
    }

    @Test
    void listarDevuelveLasCategoriasDeLaPerfumeria() {
        when(categoriaRepository.findByPerfumeriaIdOrderByNombreAsc(PERFUMERIA_A))
                .thenReturn(List.of(categoria(30L, "Decants", "decants"), categoria(31L, "Perfumes", "perfumes")));

        List<CategoriaResponseDTO> categorias = categoriaService.listar(PERFUMERIA_A);

        assertThat(categorias).extracting(CategoriaResponseDTO::slug).containsExactly("decants", "perfumes");
    }

    @Test
    void obtenerDevuelveLaCategoria() {
        when(categoriaRepository.findByIdAndPerfumeriaId(30L, PERFUMERIA_A))
                .thenReturn(Optional.of(categoria(30L, "Decants", "decants")));

        assertThat(categoriaService.obtener(30L, PERFUMERIA_A))
                .isEqualTo(new CategoriaResponseDTO(30L, "Decants", "decants", null));
    }

    @Nested
    class Crear {

        @BeforeEach
        void guardarDevuelveLoMismo() {
            when(categoriaRepository.save(any(Categoria.class))).thenAnswer(invocacion -> invocacion.getArgument(0));
        }

        @Test
        void guardaLaCategoriaEnLaPerfumeriaRecibidaConSuSlug() {
            Perfumeria perfumeria = new Perfumeria();
            when(perfumeriaRepository.getReferenceById(PERFUMERIA_A)).thenReturn(perfumeria);

            CategoriaResponseDTO respuesta = categoriaService.crear(
                    new CategoriaRequestDTO("  Body Splash  ", "Fragancias livianas para todos los días"), PERFUMERIA_A);

            ArgumentCaptor<Categoria> guardada = ArgumentCaptor.forClass(Categoria.class);
            verify(categoriaRepository).save(guardada.capture());
            assertThat(guardada.getValue().getPerfumeria()).isSameAs(perfumeria);
            assertThat(respuesta).isEqualTo(new CategoriaResponseDTO(
                    null, "Body Splash", "body-splash", "Fragancias livianas para todos los días"));
        }

        @Test
        void siElSlugYaEstaUsadoEnLaPerfumeriaLeAgregaUnSufijo() {
            // "Body-Splash" no repite el nombre "Body Splash", pero sí su slug.
            when(categoriaRepository.existsByPerfumeriaIdAndSlug(PERFUMERIA_A, "body-splash")).thenReturn(true);

            CategoriaResponseDTO respuesta =
                    categoriaService.crear(new CategoriaRequestDTO("Body-Splash", null), PERFUMERIA_A);

            assertThat(respuesta.slug()).isEqualTo("body-splash-2");
        }

        @Test
        void unaDescripcionEnBlancoSeGuardaComoNull() {
            CategoriaResponseDTO respuesta =
                    categoriaService.crear(new CategoriaRequestDTO("Perfumes", "   "), PERFUMERIA_A);

            assertThat(respuesta.descripcion()).isNull();
        }
    }

    @Test
    void crearConNombreRepetidoEnLaPerfumeriaLanzaConflicto() {
        when(categoriaRepository.existsByPerfumeriaIdAndNombre(PERFUMERIA_A, "Perfumes")).thenReturn(true);

        assertThatThrownBy(() -> categoriaService.crear(new CategoriaRequestDTO("Perfumes", null), PERFUMERIA_A))
                .isInstanceOf(ConflictoException.class);
        verify(categoriaRepository, never()).save(any());
    }

    @Nested
    class Actualizar {

        @Test
        void cambiaNombreYDescripcionPeroNoElSlug() {
            Categoria categoria = categoria(30L, "Decants", "decants");
            when(categoriaRepository.findByIdAndPerfumeriaId(30L, PERFUMERIA_A)).thenReturn(Optional.of(categoria));

            CategoriaResponseDTO respuesta = categoriaService.actualizar(
                    30L, new CategoriaRequestDTO("Decants y muestras", "Probá antes de comprar"), PERFUMERIA_A);

            assertThat(respuesta).isEqualTo(
                    new CategoriaResponseDTO(30L, "Decants y muestras", "decants", "Probá antes de comprar"));
            verify(categoriaRepository, never()).existsByPerfumeriaIdAndSlug(any(), any());
        }

        @Test
        void conElNombreDeOtraCategoriaLanzaConflictoYNoCambiaNada() {
            Categoria categoria = categoria(30L, "Decants", "decants");
            when(categoriaRepository.findByIdAndPerfumeriaId(30L, PERFUMERIA_A)).thenReturn(Optional.of(categoria));
            when(categoriaRepository.existsByPerfumeriaIdAndNombreAndIdNot(PERFUMERIA_A, "Perfumes", 30L)).thenReturn(true);

            assertThatThrownBy(() -> categoriaService.actualizar(
                    30L, new CategoriaRequestDTO("Perfumes", null), PERFUMERIA_A))
                    .isInstanceOf(ConflictoException.class);
            assertThat(categoria.getNombre()).isEqualTo("Decants");
        }
    }

    @Nested
    class Eliminar {

        @Test
        void sinProductosLaElimina() {
            Categoria categoria = categoria(30L, "Decants", "decants");
            when(categoriaRepository.findByIdAndPerfumeriaId(30L, PERFUMERIA_A)).thenReturn(Optional.of(categoria));
            when(productoRepository.existsByCategoriaId(30L)).thenReturn(false);

            categoriaService.eliminar(30L, PERFUMERIA_A);

            verify(categoriaRepository).delete(categoria);
        }

        @Test
        void conProductosLanzaConflictoYNoLaElimina() {
            when(categoriaRepository.findByIdAndPerfumeriaId(30L, PERFUMERIA_A))
                    .thenReturn(Optional.of(categoria(30L, "Decants", "decants")));
            when(productoRepository.existsByCategoriaId(30L)).thenReturn(true);

            assertThatThrownBy(() -> categoriaService.eliminar(30L, PERFUMERIA_A))
                    .isInstanceOf(ConflictoException.class);
            verify(categoriaRepository, never()).delete(any());
        }
    }

    /** La categoría 30 es de la perfumería A: desde la perfumería B tiene que dar 404 sin tocarla. */
    @Nested
    class AislamientoEntrePerfumerias {

        @Test
        void crearBuscaSlugsLibresSoloEnLaPerfumeriaRecibida() {
            // "perfumes" está usado en A; en B tiene que quedar "perfumes", sin sufijo.
            when(categoriaRepository.save(any(Categoria.class))).thenAnswer(invocacion -> invocacion.getArgument(0));

            CategoriaResponseDTO respuesta =
                    categoriaService.crear(new CategoriaRequestDTO("Perfumes", null), PERFUMERIA_B);

            assertThat(respuesta.slug()).isEqualTo("perfumes");
            verify(categoriaRepository).existsByPerfumeriaIdAndSlug(PERFUMERIA_B, "perfumes");
            verify(categoriaRepository, never()).existsByPerfumeriaIdAndSlug(PERFUMERIA_A, "perfumes");
        }

        @Nested
        class ConUnaCategoriaDeOtraPerfumeria {

            @BeforeEach
            void categoriaDeOtraPerfumeria() {
                when(categoriaRepository.findByIdAndPerfumeriaId(30L, PERFUMERIA_B)).thenReturn(Optional.empty());
            }

            @Test
            void obtenerLanzaNoEncontrado() {
                assertThatThrownBy(() -> categoriaService.obtener(30L, PERFUMERIA_B))
                        .isInstanceOf(RecursoNoEncontradoException.class);
                verify(categoriaRepository, never()).findById(anyLong());
            }

            @Test
            void actualizarLanzaNoEncontrado() {
                assertThatThrownBy(() -> categoriaService.actualizar(
                        30L, new CategoriaRequestDTO("Otra", null), PERFUMERIA_B))
                        .isInstanceOf(RecursoNoEncontradoException.class);
                verify(categoriaRepository, never()).save(any());
            }

            @Test
            void eliminarLanzaNoEncontradoYNoBorraNada() {
                assertThatThrownBy(() -> categoriaService.eliminar(30L, PERFUMERIA_B))
                        .isInstanceOf(RecursoNoEncontradoException.class);
                verify(categoriaRepository, never()).delete(any());
            }
        }
    }

    private static Categoria categoria(Long id, String nombre, String slug) {
        Categoria categoria = new Categoria();
        ReflectionTestUtils.setField(categoria, "id", id);
        categoria.setNombre(nombre);
        categoria.setSlug(slug);
        return categoria;
    }
}
