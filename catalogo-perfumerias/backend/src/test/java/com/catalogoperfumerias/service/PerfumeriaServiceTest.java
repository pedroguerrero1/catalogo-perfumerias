package com.catalogoperfumerias.service;

import com.catalogoperfumerias.dto.PerfumeriaConfiguracionRequestDTO;
import com.catalogoperfumerias.dto.PerfumeriaConfiguracionResponseDTO;
import com.catalogoperfumerias.dto.PerfumeriaPublicaResponseDTO;
import com.catalogoperfumerias.entity.ComportamientoSinStock;
import com.catalogoperfumerias.entity.Perfumeria;
import com.catalogoperfumerias.exception.RecursoNoEncontradoException;
import com.catalogoperfumerias.mapper.PerfumeriaMapper;
import com.catalogoperfumerias.repository.PerfumeriaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Tests unitarios de PerfumeriaService: repositorio mockeado, mapper real. */
@ExtendWith(MockitoExtension.class)
class PerfumeriaServiceTest {

    private static final Long PERFUMERIA_A = 1L;
    private static final Long PERFUMERIA_B = 2L;

    @Mock
    private PerfumeriaRepository perfumeriaRepository;

    private PerfumeriaService perfumeriaService;

    @BeforeEach
    void setUp() {
        perfumeriaService = new PerfumeriaService(perfumeriaRepository, new PerfumeriaMapper());
    }

    @Nested
    class Panel {

        private Perfumeria lumiere;

        @BeforeEach
        void perfumeriaDelUsuario() {
            lumiere = perfumeria(PERFUMERIA_A, "lumiere", "Lumière");
            when(perfumeriaRepository.findById(PERFUMERIA_A)).thenReturn(Optional.of(lumiere));
        }

        @Test
        void obtenerConfiguracionDevuelveLosValoresGuardadosSinCompletarElSeo() {
            PerfumeriaConfiguracionResponseDTO configuracion = perfumeriaService.obtenerConfiguracion(PERFUMERIA_A);

            assertThat(configuracion.slug()).isEqualTo("lumiere");
            // El admin ve el campo vacío para poder completarlo: el valor por defecto es solo para el catálogo.
            assertThat(configuracion.seoTitulo()).isNull();
            verify(perfumeriaRepository, never()).findById(PERFUMERIA_B);
        }

        @Test
        void actualizarConfiguracionCopiaLosDatosYLimpiaLosOpcionales() {
            PerfumeriaConfiguracionRequestDTO request = new PerfumeriaConfiguracionRequestDTO(
                    "  Lumière Perfumes  ", "Perfumes importados", "#c9a227", "5491122334455", "",
                    "   ", "hola@lumiere.test", ComportamientoSinStock.MOSTRAR_BOTON,
                    "Lumière | Perfumes importados", null);

            PerfumeriaConfiguracionResponseDTO respuesta =
                    perfumeriaService.actualizarConfiguracion(request, PERFUMERIA_A);

            assertThat(respuesta.nombre()).isEqualTo("Lumière Perfumes");
            assertThat(respuesta.colorPrincipal()).isEqualTo("#C9A227");
            assertThat(respuesta.whatsapp()).isEqualTo("5491122334455");
            assertThat(respuesta.instagram()).isNull();  // "" vacía el campo
            assertThat(respuesta.direccion()).isNull();  // "   " también
            assertThat(respuesta.comportamientoSinStock()).isEqualTo(ComportamientoSinStock.MOSTRAR_BOTON);
            assertThat(respuesta.seoTitulo()).isEqualTo("Lumière | Perfumes importados");
        }

        @Test
        void actualizarConfiguracionNoCambiaSlugNiActivaNiLogo() {
            lumiere.setLogoUrl("https://res.cloudinary.com/demo/logo.png");
            PerfumeriaConfiguracionRequestDTO request = new PerfumeriaConfiguracionRequestDTO(
                    "Otro nombre", null, null, null, null, null, null,
                    ComportamientoSinStock.DESHABILITAR_BOTON, null, null);

            perfumeriaService.actualizarConfiguracion(request, PERFUMERIA_A);

            assertThat(lumiere.getSlug()).isEqualTo("lumiere");
            assertThat(lumiere.isActiva()).isTrue();
            assertThat(lumiere.getLogoUrl()).isEqualTo("https://res.cloudinary.com/demo/logo.png");
        }
    }

    @Nested
    class CatalogoPublico {

        @Test
        void sinSeoPropioUsaElNombreYLaDescripcion() {
            Perfumeria lumiere = perfumeria(PERFUMERIA_A, "lumiere", "Lumière");
            lumiere.setDescripcion("Perfumes importados en Córdoba");
            when(perfumeriaRepository.findBySlugAndActivaTrue("lumiere")).thenReturn(Optional.of(lumiere));

            PerfumeriaPublicaResponseDTO publica = perfumeriaService.obtenerPublica("lumiere");

            assertThat(publica.seoTitulo()).isEqualTo("Lumière");
            assertThat(publica.seoDescripcion()).isEqualTo("Perfumes importados en Córdoba");
        }

        @Test
        void conSeoPropioUsaEseSeo() {
            Perfumeria lumiere = perfumeria(PERFUMERIA_A, "lumiere", "Lumière");
            lumiere.setDescripcion("Descripción larga de la portada");
            lumiere.setSeoTitulo("Lumière | Perfumes importados");
            lumiere.setSeoDescripcion("Perfumes originales con envío a todo el país");
            when(perfumeriaRepository.findBySlugAndActivaTrue("lumiere")).thenReturn(Optional.of(lumiere));

            PerfumeriaPublicaResponseDTO publica = perfumeriaService.obtenerPublica("lumiere");

            assertThat(publica.seoTitulo()).isEqualTo("Lumière | Perfumes importados");
            assertThat(publica.seoDescripcion()).isEqualTo("Perfumes originales con envío a todo el país");
        }

        @Test
        void unSlugInexistenteOInactivoLanzaNoEncontrado() {
            // findBySlugAndActivaTrue no distingue: las dos situaciones llegan como vacío.
            when(perfumeriaRepository.findBySlugAndActivaTrue("cerrada")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> perfumeriaService.obtenerPublica("cerrada"))
                    .isInstanceOf(RecursoNoEncontradoException.class);
            // obtenerIdPublico (lo usan productos, categorías y marcas públicas) aplica la misma regla.
            assertThatThrownBy(() -> perfumeriaService.obtenerIdPublico("cerrada"))
                    .isInstanceOf(RecursoNoEncontradoException.class)
                    .hasMessage("Perfumería no encontrada: cerrada");
            verify(perfumeriaRepository, never()).findById(anyLong());
        }

        @Test
        void obtenerIdPublicoDevuelveElIdDeLaPerfumeriaDelSlug() {
            when(perfumeriaRepository.findBySlugAndActivaTrue("lumiere"))
                    .thenReturn(Optional.of(perfumeria(PERFUMERIA_A, "lumiere", "Lumière")));

            assertThat(perfumeriaService.obtenerIdPublico("lumiere")).isEqualTo(PERFUMERIA_A);
        }
    }

    private static Perfumeria perfumeria(Long id, String slug, String nombre) {
        Perfumeria perfumeria = new Perfumeria();
        ReflectionTestUtils.setField(perfumeria, "id", id);
        perfumeria.setSlug(slug);
        perfumeria.setNombre(nombre);
        return perfumeria;
    }
}
