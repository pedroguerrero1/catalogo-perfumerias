package com.catalogoperfumerias.service;

import com.catalogoperfumerias.dto.MarcaRequestDTO;
import com.catalogoperfumerias.dto.MarcaResponseDTO;
import com.catalogoperfumerias.entity.Marca;
import com.catalogoperfumerias.entity.Perfumeria;
import com.catalogoperfumerias.exception.ConflictoException;
import com.catalogoperfumerias.exception.RecursoNoEncontradoException;
import com.catalogoperfumerias.mapper.MarcaMapper;
import com.catalogoperfumerias.repository.MarcaRepository;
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

/**
 * Tests unitarios: los repositorios son mocks, así que no hace falta base.
 * Que las consultas filtren bien por perfumería ya lo prueba FiltradoPorPerfumeriaRepositoryTest;
 * acá se prueba que el service use siempre esas consultas con la perfumería que recibe.
 */
@ExtendWith(MockitoExtension.class)
class MarcaServiceTest {

    private static final Long PERFUMERIA_A = 1L;
    private static final Long PERFUMERIA_B = 2L;

    @Mock
    private MarcaRepository marcaRepository;

    @Mock
    private ProductoRepository productoRepository;

    @Mock
    private PerfumeriaRepository perfumeriaRepository;

    private MarcaService marcaService;

    @BeforeEach
    void setUp() {
        // El mapper es real: no tiene dependencias y mockearlo escondería errores de conversión.
        marcaService = new MarcaService(marcaRepository, productoRepository, perfumeriaRepository, new MarcaMapper());
    }

    @Test
    void listarDevuelveLasMarcasDeLaPerfumeria() {
        when(marcaRepository.findByPerfumeriaIdOrderByNombreAsc(PERFUMERIA_A))
                .thenReturn(List.of(marca(10L, "Chanel"), marca(11L, "Dior")));

        List<MarcaResponseDTO> marcas = marcaService.listar(PERFUMERIA_A);

        assertThat(marcas).extracting(MarcaResponseDTO::nombre).containsExactly("Chanel", "Dior");
    }

    @Test
    void obtenerDevuelveLaMarca() {
        when(marcaRepository.findByIdAndPerfumeriaId(10L, PERFUMERIA_A)).thenReturn(Optional.of(marca(10L, "Dior")));

        assertThat(marcaService.obtener(10L, PERFUMERIA_A)).isEqualTo(new MarcaResponseDTO(10L, "Dior"));
    }

    @Nested
    class Crear {

        @Test
        void guardaLaMarcaEnLaPerfumeriaRecibidaYSinEspaciosSobrantes() {
            Perfumeria perfumeria = new Perfumeria();
            when(perfumeriaRepository.getReferenceById(PERFUMERIA_A)).thenReturn(perfumeria);
            when(marcaRepository.save(any(Marca.class))).thenAnswer(invocacion -> invocacion.getArgument(0));

            MarcaResponseDTO respuesta = marcaService.crear(new MarcaRequestDTO("  Dior  "), PERFUMERIA_A);

            ArgumentCaptor<Marca> guardada = ArgumentCaptor.forClass(Marca.class);
            verify(marcaRepository).save(guardada.capture());
            assertThat(guardada.getValue().getPerfumeria()).isSameAs(perfumeria);
            assertThat(respuesta.nombre()).isEqualTo("Dior");
        }

        @Test
        void conNombreRepetidoEnLaPerfumeriaLanzaConflicto() {
            when(marcaRepository.existsByPerfumeriaIdAndNombre(PERFUMERIA_A, "Dior")).thenReturn(true);

            assertThatThrownBy(() -> marcaService.crear(new MarcaRequestDTO("Dior"), PERFUMERIA_A))
                    .isInstanceOf(ConflictoException.class);
            verify(marcaRepository, never()).save(any());
        }
    }

    @Nested
    class Actualizar {

        @Test
        void cambiaElNombre() {
            Marca marca = marca(10L, "Dior");
            when(marcaRepository.findByIdAndPerfumeriaId(10L, PERFUMERIA_A)).thenReturn(Optional.of(marca));

            MarcaResponseDTO respuesta = marcaService.actualizar(10L, new MarcaRequestDTO("Christian Dior"), PERFUMERIA_A);

            assertThat(marca.getNombre()).isEqualTo("Christian Dior");
            assertThat(respuesta).isEqualTo(new MarcaResponseDTO(10L, "Christian Dior"));
        }

        @Test
        void conElNombreDeOtraMarcaLanzaConflictoYNoCambiaNada() {
            Marca marca = marca(10L, "Dior");
            when(marcaRepository.findByIdAndPerfumeriaId(10L, PERFUMERIA_A)).thenReturn(Optional.of(marca));
            when(marcaRepository.existsByPerfumeriaIdAndNombreAndIdNot(PERFUMERIA_A, "Chanel", 10L)).thenReturn(true);

            assertThatThrownBy(() -> marcaService.actualizar(10L, new MarcaRequestDTO("Chanel"), PERFUMERIA_A))
                    .isInstanceOf(ConflictoException.class);
            assertThat(marca.getNombre()).isEqualTo("Dior");
        }
    }

    @Nested
    class Eliminar {

        @Test
        void sinProductosLaElimina() {
            Marca marca = marca(10L, "Dior");
            when(marcaRepository.findByIdAndPerfumeriaId(10L, PERFUMERIA_A)).thenReturn(Optional.of(marca));
            when(productoRepository.existsByMarcaId(10L)).thenReturn(false);

            marcaService.eliminar(10L, PERFUMERIA_A);

            verify(marcaRepository).delete(marca);
        }

        @Test
        void conProductosLanzaConflictoYNoLaElimina() {
            when(marcaRepository.findByIdAndPerfumeriaId(10L, PERFUMERIA_A)).thenReturn(Optional.of(marca(10L, "Dior")));
            when(productoRepository.existsByMarcaId(10L)).thenReturn(true);

            assertThatThrownBy(() -> marcaService.eliminar(10L, PERFUMERIA_A))
                    .isInstanceOf(ConflictoException.class);
            verify(marcaRepository, never()).delete(any());
        }
    }

    /**
     * La marca 10 es de la perfumería A. Desde la perfumería B, el repositorio no la encuentra
     * (eso lo garantiza findByIdAndPerfumeriaId) y el service tiene que responder 404 sin tocarla.
     */
    @Nested
    class AislamientoEntrePerfumerias {

        @BeforeEach
        void marcaDeOtraPerfumeria() {
            when(marcaRepository.findByIdAndPerfumeriaId(10L, PERFUMERIA_B)).thenReturn(Optional.empty());
        }

        @Test
        void obtenerUnaMarcaDeOtraPerfumeriaLanzaNoEncontrado() {
            assertThatThrownBy(() -> marcaService.obtener(10L, PERFUMERIA_B))
                    .isInstanceOf(RecursoNoEncontradoException.class);
            // Nunca la búsqueda sin perfumería, que encontraría la marca de A.
            verify(marcaRepository, never()).findById(anyLong());
        }

        @Test
        void actualizarUnaMarcaDeOtraPerfumeriaLanzaNoEncontrado() {
            assertThatThrownBy(() -> marcaService.actualizar(10L, new MarcaRequestDTO("Otro"), PERFUMERIA_B))
                    .isInstanceOf(RecursoNoEncontradoException.class);
            verify(marcaRepository, never()).save(any());
        }

        @Test
        void eliminarUnaMarcaDeOtraPerfumeriaLanzaNoEncontradoYNoBorraNada() {
            assertThatThrownBy(() -> marcaService.eliminar(10L, PERFUMERIA_B))
                    .isInstanceOf(RecursoNoEncontradoException.class);
            verify(marcaRepository, never()).delete(any());
        }
    }

    private static Marca marca(Long id, String nombre) {
        Marca marca = new Marca();
        // El id lo pone la base; en un test unitario se asigna por reflexión porque no hay setter.
        ReflectionTestUtils.setField(marca, "id", id);
        marca.setNombre(nombre);
        return marca;
    }
}
