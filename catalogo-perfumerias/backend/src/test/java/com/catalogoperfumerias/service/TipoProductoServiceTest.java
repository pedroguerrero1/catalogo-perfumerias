package com.catalogoperfumerias.service;

import com.catalogoperfumerias.dto.TipoProductoRequestDTO;
import com.catalogoperfumerias.dto.TipoProductoResponseDTO;
import com.catalogoperfumerias.entity.Perfumeria;
import com.catalogoperfumerias.entity.TipoProducto;
import com.catalogoperfumerias.exception.ConflictoException;
import com.catalogoperfumerias.exception.RecursoNoEncontradoException;
import com.catalogoperfumerias.mapper.TipoProductoMapper;
import com.catalogoperfumerias.repository.PerfumeriaRepository;
import com.catalogoperfumerias.repository.ProductoRepository;
import com.catalogoperfumerias.repository.TipoProductoRepository;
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

/** Tests unitarios de TipoProductoService. Mismo enfoque que MarcaServiceTest: repositorios mockeados, mapper real. */
@ExtendWith(MockitoExtension.class)
class TipoProductoServiceTest {

    private static final Long PERFUMERIA_A = 1L;
    private static final Long PERFUMERIA_B = 2L;

    @Mock
    private TipoProductoRepository tipoProductoRepository;

    @Mock
    private ProductoRepository productoRepository;

    @Mock
    private PerfumeriaRepository perfumeriaRepository;

    private TipoProductoService tipoProductoService;

    @BeforeEach
    void setUp() {
        tipoProductoService = new TipoProductoService(
                tipoProductoRepository, productoRepository, perfumeriaRepository, new TipoProductoMapper());
    }

    @Test
    void listarDevuelveLosTiposDeLaPerfumeria() {
        when(tipoProductoRepository.findByPerfumeriaIdOrderByNombreAsc(PERFUMERIA_A))
                .thenReturn(List.of(tipo(20L, "EDP"), tipo(21L, "EDT")));

        List<TipoProductoResponseDTO> tipos = tipoProductoService.listar(PERFUMERIA_A);

        assertThat(tipos).extracting(TipoProductoResponseDTO::nombre).containsExactly("EDP", "EDT");
    }

    @Test
    void obtenerDevuelveElTipo() {
        when(tipoProductoRepository.findByIdAndPerfumeriaId(20L, PERFUMERIA_A)).thenReturn(Optional.of(tipo(20L, "EDP")));

        assertThat(tipoProductoService.obtener(20L, PERFUMERIA_A)).isEqualTo(new TipoProductoResponseDTO(20L, "EDP"));
    }

    @Nested
    class Crear {

        @Test
        void guardaElTipoEnLaPerfumeriaRecibidaYSinEspaciosSobrantes() {
            Perfumeria perfumeria = new Perfumeria();
            when(perfumeriaRepository.getReferenceById(PERFUMERIA_A)).thenReturn(perfumeria);
            when(tipoProductoRepository.save(any(TipoProducto.class))).thenAnswer(invocacion -> invocacion.getArgument(0));

            TipoProductoResponseDTO respuesta = tipoProductoService.crear(new TipoProductoRequestDTO("  Decant  "), PERFUMERIA_A);

            ArgumentCaptor<TipoProducto> guardado = ArgumentCaptor.forClass(TipoProducto.class);
            verify(tipoProductoRepository).save(guardado.capture());
            assertThat(guardado.getValue().getPerfumeria()).isSameAs(perfumeria);
            assertThat(respuesta.nombre()).isEqualTo("Decant");
        }

        @Test
        void conNombreRepetidoEnLaPerfumeriaLanzaConflicto() {
            when(tipoProductoRepository.existsByPerfumeriaIdAndNombre(PERFUMERIA_A, "EDP")).thenReturn(true);

            assertThatThrownBy(() -> tipoProductoService.crear(new TipoProductoRequestDTO("EDP"), PERFUMERIA_A))
                    .isInstanceOf(ConflictoException.class);
            verify(tipoProductoRepository, never()).save(any());
        }
    }

    @Nested
    class Actualizar {

        @Test
        void cambiaElNombre() {
            TipoProducto tipo = tipo(20L, "Extrait");
            when(tipoProductoRepository.findByIdAndPerfumeriaId(20L, PERFUMERIA_A)).thenReturn(Optional.of(tipo));

            TipoProductoResponseDTO respuesta =
                    tipoProductoService.actualizar(20L, new TipoProductoRequestDTO("Extrait de parfum"), PERFUMERIA_A);

            assertThat(tipo.getNombre()).isEqualTo("Extrait de parfum");
            assertThat(respuesta).isEqualTo(new TipoProductoResponseDTO(20L, "Extrait de parfum"));
        }

        @Test
        void conElNombreDeOtroTipoLanzaConflictoYNoCambiaNada() {
            TipoProducto tipo = tipo(20L, "EDP");
            when(tipoProductoRepository.findByIdAndPerfumeriaId(20L, PERFUMERIA_A)).thenReturn(Optional.of(tipo));
            when(tipoProductoRepository.existsByPerfumeriaIdAndNombreAndIdNot(PERFUMERIA_A, "EDT", 20L)).thenReturn(true);

            assertThatThrownBy(() -> tipoProductoService.actualizar(20L, new TipoProductoRequestDTO("EDT"), PERFUMERIA_A))
                    .isInstanceOf(ConflictoException.class);
            assertThat(tipo.getNombre()).isEqualTo("EDP");
        }
    }

    @Nested
    class Eliminar {

        @Test
        void sinProductosLoElimina() {
            TipoProducto tipo = tipo(20L, "EDP");
            when(tipoProductoRepository.findByIdAndPerfumeriaId(20L, PERFUMERIA_A)).thenReturn(Optional.of(tipo));
            when(productoRepository.existsByTipoProductoId(20L)).thenReturn(false);

            tipoProductoService.eliminar(20L, PERFUMERIA_A);

            verify(tipoProductoRepository).delete(tipo);
        }

        @Test
        void conProductosLanzaConflictoYNoLoElimina() {
            when(tipoProductoRepository.findByIdAndPerfumeriaId(20L, PERFUMERIA_A)).thenReturn(Optional.of(tipo(20L, "EDP")));
            when(productoRepository.existsByTipoProductoId(20L)).thenReturn(true);

            assertThatThrownBy(() -> tipoProductoService.eliminar(20L, PERFUMERIA_A))
                    .isInstanceOf(ConflictoException.class);
            verify(tipoProductoRepository, never()).delete(any());
        }
    }

    /** El tipo 20 es de la perfumería A: desde la perfumería B tiene que dar 404 sin tocarlo. */
    @Nested
    class AislamientoEntrePerfumerias {

        @BeforeEach
        void tipoDeOtraPerfumeria() {
            when(tipoProductoRepository.findByIdAndPerfumeriaId(20L, PERFUMERIA_B)).thenReturn(Optional.empty());
        }

        @Test
        void obtenerUnTipoDeOtraPerfumeriaLanzaNoEncontrado() {
            assertThatThrownBy(() -> tipoProductoService.obtener(20L, PERFUMERIA_B))
                    .isInstanceOf(RecursoNoEncontradoException.class);
            verify(tipoProductoRepository, never()).findById(anyLong());
        }

        @Test
        void actualizarUnTipoDeOtraPerfumeriaLanzaNoEncontrado() {
            assertThatThrownBy(() -> tipoProductoService.actualizar(20L, new TipoProductoRequestDTO("Otro"), PERFUMERIA_B))
                    .isInstanceOf(RecursoNoEncontradoException.class);
            verify(tipoProductoRepository, never()).save(any());
        }

        @Test
        void eliminarUnTipoDeOtraPerfumeriaLanzaNoEncontradoYNoBorraNada() {
            assertThatThrownBy(() -> tipoProductoService.eliminar(20L, PERFUMERIA_B))
                    .isInstanceOf(RecursoNoEncontradoException.class);
            verify(tipoProductoRepository, never()).delete(any());
        }
    }

    private static TipoProducto tipo(Long id, String nombre) {
        TipoProducto tipo = new TipoProducto();
        ReflectionTestUtils.setField(tipo, "id", id);
        tipo.setNombre(nombre);
        return tipo;
    }
}
