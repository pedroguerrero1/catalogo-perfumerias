package com.catalogoperfumerias.service;

import com.catalogoperfumerias.dto.CategoriaResponseDTO;
import com.catalogoperfumerias.dto.MarcaResponseDTO;
import com.catalogoperfumerias.entity.Categoria;
import com.catalogoperfumerias.entity.Marca;
import com.catalogoperfumerias.entity.Perfumeria;
import com.catalogoperfumerias.exception.RecursoNoEncontradoException;
import com.catalogoperfumerias.mapper.CategoriaMapper;
import com.catalogoperfumerias.mapper.MarcaMapper;
import com.catalogoperfumerias.mapper.PerfumeriaMapper;
import com.catalogoperfumerias.repository.CategoriaRepository;
import com.catalogoperfumerias.repository.MarcaRepository;
import com.catalogoperfumerias.repository.PerfumeriaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Tests unitarios de CatalogoPublicoService: repositorios mockeados, mappers reales.
 * Qué categorías y marcas entran (con productos activos, de la perfumería) se prueba contra MySQL
 * en CatalogoPublicoRepositoryTest.
 */
@ExtendWith(MockitoExtension.class)
class CatalogoPublicoServiceTest {

    private static final Long PERFUMERIA_A = 1L;

    @Mock
    private PerfumeriaRepository perfumeriaRepository;

    @Mock
    private CategoriaRepository categoriaRepository;

    @Mock
    private MarcaRepository marcaRepository;

    private CatalogoPublicoService catalogoPublicoService;

    @BeforeEach
    void setUp() {
        // PerfumeriaService real sobre el repositorio mockeado: los 404 de perfumería prueban la regla de verdad.
        // Solo se usa la búsqueda por slug: imágenes, eventos y credenciales no intervienen.
        PerfumeriaService perfumeriaService =
                new PerfumeriaService(perfumeriaRepository, new PerfumeriaMapper(), null, null, null);
        catalogoPublicoService = new CatalogoPublicoService(perfumeriaService, categoriaRepository,
                marcaRepository, new CategoriaMapper(), new MarcaMapper());
    }

    @Nested
    class ConPerfumeriaInexistenteOInactiva {

        @BeforeEach
        void sinPerfumeria() {
            when(perfumeriaRepository.findBySlugAndActivaTrue("cerrada")).thenReturn(Optional.empty());
        }

        @Test
        void todoResponde404SinConsultarCategoriasNiMarcas() {
            assertThatThrownBy(() -> catalogoPublicoService.listarCategorias("cerrada"))
                    .isInstanceOf(RecursoNoEncontradoException.class)
                    .hasMessage("Perfumería no encontrada: cerrada");
            assertThatThrownBy(() -> catalogoPublicoService.obtenerCategoria("cerrada", "perfumes"))
                    .isInstanceOf(RecursoNoEncontradoException.class);
            assertThatThrownBy(() -> catalogoPublicoService.listarMarcas("cerrada"))
                    .isInstanceOf(RecursoNoEncontradoException.class);

            verifyNoInteractions(categoriaRepository, marcaRepository);
        }
    }

    @Nested
    class ConPerfumeriaActiva {

        @BeforeEach
        void perfumeriaA() {
            Perfumeria lumiere = new Perfumeria();
            ReflectionTestUtils.setField(lumiere, "id", PERFUMERIA_A);
            when(perfumeriaRepository.findBySlugAndActivaTrue("lumiere")).thenReturn(Optional.of(lumiere));
        }

        @Test
        void listarCategoriasUsaLaPerfumeriaDelSlug() {
            when(categoriaRepository.buscarConProductosActivos(PERFUMERIA_A))
                    .thenReturn(List.of(categoria(30L, "Perfumes", "perfumes")));

            assertThat(catalogoPublicoService.listarCategorias("lumiere"))
                    .containsExactly(new CategoriaResponseDTO(30L, "Perfumes", "perfumes", null));
        }

        @Test
        void obtenerCategoriaBuscaElSlugEnLaPerfumeriaDelSlug() {
            when(categoriaRepository.findByPerfumeriaIdAndSlug(PERFUMERIA_A, "decants"))
                    .thenReturn(Optional.of(categoria(31L, "Decants", "decants")));

            assertThat(catalogoPublicoService.obtenerCategoria("lumiere", "decants").nombre()).isEqualTo("Decants");
        }

        @Test
        void unaCategoriaQueNoEsDeLaPerfumeriaResponde404() {
            when(categoriaRepository.findByPerfumeriaIdAndSlug(PERFUMERIA_A, "de-otra")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> catalogoPublicoService.obtenerCategoria("lumiere", "de-otra"))
                    .isInstanceOf(RecursoNoEncontradoException.class)
                    .hasMessage("Categoría no encontrada: de-otra");
        }

        @Test
        void listarMarcasUsaLaPerfumeriaDelSlug() {
            Marca dior = new Marca();
            ReflectionTestUtils.setField(dior, "id", 10L);
            dior.setNombre("Dior");
            when(marcaRepository.buscarConProductosActivos(PERFUMERIA_A)).thenReturn(List.of(dior));

            assertThat(catalogoPublicoService.listarMarcas("lumiere"))
                    .containsExactly(new MarcaResponseDTO(10L, "Dior"));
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
