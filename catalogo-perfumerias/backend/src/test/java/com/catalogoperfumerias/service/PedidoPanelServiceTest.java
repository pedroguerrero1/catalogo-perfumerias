package com.catalogoperfumerias.service;

import com.catalogoperfumerias.dto.PedidoResponseDTO;
import com.catalogoperfumerias.dto.PedidoResumenResponseDTO;
import com.catalogoperfumerias.entity.EstadoPedido;
import com.catalogoperfumerias.entity.Pedido;
import com.catalogoperfumerias.entity.TipoEntrega;
import com.catalogoperfumerias.exception.ConflictoException;
import com.catalogoperfumerias.exception.RecursoNoEncontradoException;
import com.catalogoperfumerias.mapper.PedidoMapper;
import com.catalogoperfumerias.repository.PedidoRepository;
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
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests unitarios de PedidoPanelService. Que las consultas filtren por perfumería y estado se prueba
 * contra MySQL en PedidoRepositoryTest; acá, que el service pase siempre la perfumería del usuario.
 */
@ExtendWith(MockitoExtension.class)
class PedidoPanelServiceTest {

    private static final Long PERFUMERIA_A = 1L;
    private static final Long PERFUMERIA_B = 2L;
    private static final Pageable PRIMERA_PAGINA = PageRequest.of(0, 20);
    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-12-17T15:00:00Z"),
            ZoneId.of("America/Argentina/Buenos_Aires"));

    @Mock
    private PedidoRepository pedidoRepository;

    private PedidoPanelService pedidoPanelService;

    @BeforeEach
    void setUp() {
        pedidoPanelService = new PedidoPanelService(pedidoRepository, new PedidoMapper(), RELOJ);
    }

    @Nested
    class Listar {

        @Test
        void sinEstadoTraeTodosLosDeLaPerfumeria() {
            when(pedidoRepository.findByPerfumeriaId(PERFUMERIA_A, PRIMERA_PAGINA))
                    .thenReturn(new PageImpl<>(List.of(pedido(EstadoPedido.PAGADO)), PRIMERA_PAGINA, 1));

            Page<PedidoResumenResponseDTO> pagina = pedidoPanelService.listar(PERFUMERIA_A, null, PRIMERA_PAGINA);

            assertThat(pagina.getContent()).extracting(PedidoResumenResponseDTO::codigo).containsExactly("K7MQ4XHT2P");
            assertThat(pagina.getContent().getFirst().compradorNombre()).isEqualTo("Ana Pérez");
        }

        @Test
        void conEstadoFiltraPorEseEstado() {
            when(pedidoRepository.findByPerfumeriaIdAndEstado(PERFUMERIA_A, EstadoPedido.PAGADO, PRIMERA_PAGINA))
                    .thenReturn(Page.empty(PRIMERA_PAGINA));

            pedidoPanelService.listar(PERFUMERIA_A, EstadoPedido.PAGADO, PRIMERA_PAGINA);

            verify(pedidoRepository, never()).findByPerfumeriaId(any(), any());
        }
    }

    @Nested
    class Obtener {

        @Test
        void devuelveElDetalleConLosDatosDelComprador() {
            when(pedidoRepository.findByIdAndPerfumeriaId(5L, PERFUMERIA_A))
                    .thenReturn(Optional.of(pedido(EstadoPedido.PAGADO)));

            PedidoResponseDTO detalle = pedidoPanelService.obtener(5L, PERFUMERIA_A);

            assertThat(detalle.compradorEmail()).isEqualTo("ana@test.com");
            assertThat(detalle.compradorTelefono()).isEqualTo("5491122334455");
        }

        @Test
        void unPedidoDeOtraPerfumeriaResponde404() {
            when(pedidoRepository.findByIdAndPerfumeriaId(5L, PERFUMERIA_B)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> pedidoPanelService.obtener(5L, PERFUMERIA_B))
                    .isInstanceOf(RecursoNoEncontradoException.class)
                    .hasMessage("Pedido con id 5 no encontrado");
        }
    }

    @Nested
    class CambiarEstado {

        @Test
        void entregarUnPedidoPagado() {
            Pedido pedido = pedidoBloqueado(EstadoPedido.PAGADO);

            PedidoResponseDTO resultado = pedidoPanelService.cambiarEstado(5L, EstadoPedido.ENTREGADO, PERFUMERIA_A);

            assertThat(resultado.estado()).isEqualTo(EstadoPedido.ENTREGADO);
            assertThat(pedido.getEstado()).isEqualTo(EstadoPedido.ENTREGADO);
        }

        @Test
        void cancelarUnPedidoSinPagar() {
            Pedido pedido = pedidoBloqueado(EstadoPedido.PENDIENTE_PAGO);

            pedidoPanelService.cambiarEstado(5L, EstadoPedido.CANCELADO, PERFUMERIA_A);

            assertThat(pedido.getEstado()).isEqualTo(EstadoPedido.CANCELADO);
        }

        @Test
        void resolverUnaRevisionLoDejaPagadoConFecha() {
            Pedido pedido = pedidoBloqueado(EstadoPedido.REQUIERE_REVISION);

            pedidoPanelService.cambiarEstado(5L, EstadoPedido.PAGADO, PERFUMERIA_A);

            assertThat(pedido.getEstado()).isEqualTo(EstadoPedido.PAGADO);
            // 15:00 UTC = 12:00 en Buenos Aires.
            assertThat(pedido.getPagadoEn()).isEqualTo(LocalDateTime.of(2026, 12, 17, 12, 0));
        }

        @Test
        void elAdminNoPuedeMarcarPagadoUnPedidoPendiente() {
            // Solo el webhook de Mercado Pago confirma un pago (regla de pagos en CLAUDE.md).
            Pedido pedido = pedidoBloqueado(EstadoPedido.PENDIENTE_PAGO);

            assertThatThrownBy(() -> pedidoPanelService.cambiarEstado(5L, EstadoPedido.PAGADO, PERFUMERIA_A))
                    .isInstanceOf(ConflictoException.class)
                    .hasMessage("Un pedido pendiente pago no se puede pasar a pagado");
            assertThat(pedido.getEstado()).isEqualTo(EstadoPedido.PENDIENTE_PAGO);
            assertThat(pedido.getPagadoEn()).isNull();
        }

        @Test
        void unPedidoEntregadoNoSePuedeCancelar() {
            Pedido pedido = pedidoBloqueado(EstadoPedido.ENTREGADO);

            assertThatThrownBy(() -> pedidoPanelService.cambiarEstado(5L, EstadoPedido.CANCELADO, PERFUMERIA_A))
                    .isInstanceOf(ConflictoException.class);
            assertThat(pedido.getEstado()).isEqualTo(EstadoPedido.ENTREGADO);
        }

        @Test
        void unPedidoDeOtraPerfumeriaResponde404() {
            when(pedidoRepository.buscarParaActualizar(5L, PERFUMERIA_B)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> pedidoPanelService.cambiarEstado(5L, EstadoPedido.CANCELADO, PERFUMERIA_B))
                    .isInstanceOf(RecursoNoEncontradoException.class);
        }

        private Pedido pedidoBloqueado(EstadoPedido estado) {
            Pedido pedido = pedido(estado);
            when(pedidoRepository.buscarParaActualizar(5L, PERFUMERIA_A)).thenReturn(Optional.of(pedido));
            return pedido;
        }
    }

    private static Pedido pedido(EstadoPedido estado) {
        Pedido pedido = new Pedido();
        ReflectionTestUtils.setField(pedido, "id", 5L);
        pedido.setCodigo("K7MQ4XHT2P");
        pedido.setEstado(estado);
        pedido.setCompradorNombre("Ana Pérez");
        pedido.setCompradorEmail("ana@test.com");
        pedido.setCompradorTelefono("5491122334455");
        pedido.setTipoEntrega(TipoEntrega.RETIRO);
        pedido.setTotal(new BigDecimal("150000.00"));
        return pedido;
    }
}
