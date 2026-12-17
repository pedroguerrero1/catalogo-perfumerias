package com.catalogoperfumerias.service;

import com.catalogoperfumerias.dto.PerfumeriaConfiguracionRequestDTO;
import com.catalogoperfumerias.dto.PerfumeriaConfiguracionResponseDTO;
import com.catalogoperfumerias.dto.PerfumeriaPublicaResponseDTO;
import com.catalogoperfumerias.entity.Perfumeria;
import com.catalogoperfumerias.exception.ImagenInvalidaException;
import com.catalogoperfumerias.exception.RecursoNoEncontradoException;
import com.catalogoperfumerias.mapper.PerfumeriaMapper;
import com.catalogoperfumerias.repository.PerfumeriaRepository;
import com.catalogoperfumerias.service.ImagenService.ImagenDescartada;
import com.catalogoperfumerias.service.ImagenService.ImagenSubida;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Tests unitarios de PerfumeriaService: repositorio mockeado, mapper real. */
@ExtendWith(MockitoExtension.class)
class PerfumeriaServiceTest {

    private static final Long PERFUMERIA_A = 1L;
    private static final Long PERFUMERIA_B = 2L;

    @Mock
    private PerfumeriaRepository perfumeriaRepository;

    @Mock
    private ImagenService imagenService;

    @Mock
    private ApplicationEventPublisher eventos;

    @Mock
    private CredencialesMercadoPagoService credencialesService;

    private PerfumeriaService perfumeriaService;

    private final MockMultipartFile logo = new MockMultipartFile("archivo", "logo.png", "image/png",
            new byte[]{(byte) 0x89, 'P', 'N', 'G'});

    @BeforeEach
    void setUp() {
        perfumeriaService = new PerfumeriaService(perfumeriaRepository, new PerfumeriaMapper(), imagenService, eventos,
                credencialesService);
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
                    "   ", "hola@lumiere.test",
                    "Lumière | Perfumes importados", null);

            PerfumeriaConfiguracionResponseDTO respuesta =
                    perfumeriaService.actualizarConfiguracion(request, PERFUMERIA_A);

            assertThat(respuesta.nombre()).isEqualTo("Lumière Perfumes");
            assertThat(respuesta.colorPrincipal()).isEqualTo("#C9A227");
            assertThat(respuesta.whatsapp()).isEqualTo("5491122334455");
            assertThat(respuesta.instagram()).isNull();  // "" vacía el campo
            assertThat(respuesta.direccion()).isNull();  // "   " también
            assertThat(respuesta.seoTitulo()).isEqualTo("Lumière | Perfumes importados");
        }

        @Test
        void actualizarConfiguracionNoCambiaSlugNiActivaNiLogo() {
            lumiere.setLogoUrl("https://res.cloudinary.com/demo/logo.png");
            PerfumeriaConfiguracionRequestDTO request = new PerfumeriaConfiguracionRequestDTO(
                    "Otro nombre", null, null, null, null, null, null, null, null);

            perfumeriaService.actualizarConfiguracion(request, PERFUMERIA_A);

            assertThat(lumiere.getSlug()).isEqualTo("lumiere");
            assertThat(lumiere.isActiva()).isTrue();
            assertThat(lumiere.getLogoUrl()).isEqualTo("https://res.cloudinary.com/demo/logo.png");
        }

        @Test
        void cambiarLogoLoSubeALaCarpetaLogoDeLaPerfumeriaDelUsuario() {
            when(imagenService.subir(logo, PERFUMERIA_A, "logo"))
                    .thenReturn(new ImagenSubida("https://res.cloudinary.com/logo-nuevo.png", "perfumerias/1/logo/nuevo"));

            PerfumeriaConfiguracionResponseDTO respuesta = perfumeriaService.cambiarLogo(logo, PERFUMERIA_A);

            assertThat(respuesta.logoUrl()).isEqualTo("https://res.cloudinary.com/logo-nuevo.png");
            assertThat(lumiere.getLogoId()).isEqualTo("perfumerias/1/logo/nuevo");
            // Solo la perfumería del usuario: nunca se busca otra.
            verify(perfumeriaRepository, never()).findById(PERFUMERIA_B);
            verifyNoInteractions(eventos); // no había logo anterior
        }

        @Test
        void cambiarLogoDescartaElAnteriorParaBorrarloDespuesDelCommit() {
            conLogo(lumiere);
            when(imagenService.subir(logo, PERFUMERIA_A, "logo"))
                    .thenReturn(new ImagenSubida("https://res.cloudinary.com/logo-nuevo.png", "perfumerias/1/logo/nuevo"));

            perfumeriaService.cambiarLogo(logo, PERFUMERIA_A);

            verify(eventos).publishEvent(new ImagenDescartada("perfumerias/1/logo/viejo"));
            verify(imagenService, never()).borrar(any());
        }

        @Test
        void siElLogoEsInvalidoNoCambiaNadaNiDescartaElAnterior() {
            conLogo(lumiere);
            when(imagenService.subir(logo, PERFUMERIA_A, "logo")).thenThrow(new ImagenInvalidaException("No es una imagen"));

            assertThatThrownBy(() -> perfumeriaService.cambiarLogo(logo, PERFUMERIA_A))
                    .isInstanceOf(ImagenInvalidaException.class);
            assertThat(lumiere.getLogoId()).isEqualTo("perfumerias/1/logo/viejo");
            verifyNoInteractions(eventos);
        }

        @Test
        void quitarLogoLoVaciaYDescartaElAnterior() {
            conLogo(lumiere);

            PerfumeriaConfiguracionResponseDTO respuesta = perfumeriaService.quitarLogo(PERFUMERIA_A);

            assertThat(respuesta.logoUrl()).isNull();
            assertThat(lumiere.getLogoId()).isNull();
            verify(eventos).publishEvent(new ImagenDescartada("perfumerias/1/logo/viejo"));
        }

        @Test
        void quitarLogoSinLogoNoEsUnError() {
            assertThat(perfumeriaService.quitarLogo(PERFUMERIA_A).logoUrl()).isNull();
            verifyNoInteractions(eventos);
        }

        private void conLogo(Perfumeria perfumeria) {
            perfumeria.setLogoUrl("https://res.cloudinary.com/logo-viejo.png");
            perfumeria.setLogoId("perfumerias/1/logo/viejo");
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
        void diceSiLaPerfumeriaTienePagosHabilitados() {
            // La regla la decide CredencialesMercadoPagoService; acá se prueba que se consulte con el id del slug.
            when(perfumeriaRepository.findBySlugAndActivaTrue("lumiere"))
                    .thenReturn(Optional.of(perfumeria(PERFUMERIA_A, "lumiere", "Lumière")));
            when(credencialesService.pagosHabilitados(PERFUMERIA_A)).thenReturn(true);

            assertThat(perfumeriaService.obtenerPublica("lumiere").pagosHabilitados()).isTrue();
        }

        @Test
        void sinPagosHabilitadosLoInforma() {
            when(perfumeriaRepository.findBySlugAndActivaTrue("lumiere"))
                    .thenReturn(Optional.of(perfumeria(PERFUMERIA_A, "lumiere", "Lumière")));

            // El mock devuelve false por defecto: sin credenciales activas.
            assertThat(perfumeriaService.obtenerPublica("lumiere").pagosHabilitados()).isFalse();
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
