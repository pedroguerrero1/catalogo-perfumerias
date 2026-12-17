package com.catalogoperfumerias.service;

import com.catalogoperfumerias.dto.ItemPedidoRequestDTO;
import com.catalogoperfumerias.dto.PedidoPublicoResponseDTO;
import com.catalogoperfumerias.dto.PedidoRequestDTO;
import com.catalogoperfumerias.entity.EstadoPedido;
import com.catalogoperfumerias.entity.Pedido;
import com.catalogoperfumerias.entity.Perfumeria;
import com.catalogoperfumerias.entity.Producto;
import com.catalogoperfumerias.entity.TipoEntrega;
import com.catalogoperfumerias.exception.ConflictoException;
import com.catalogoperfumerias.exception.DatosInvalidosException;
import com.catalogoperfumerias.exception.RecursoNoEncontradoException;
import com.catalogoperfumerias.mapper.PedidoMapper;
import com.catalogoperfumerias.mapper.PerfumeriaMapper;
import com.catalogoperfumerias.repository.PedidoRepository;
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

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests unitarios de PedidoService: repositorios mockeados, mappers reales y un reloj fijo.
 * Que la consulta de productos filtre por perfumería y activos se prueba contra MySQL
 * en FiltradoPorPerfumeriaRepositoryTest.
 */
@ExtendWith(MockitoExtension.class)
class PedidoServiceTest {

    private static final Long PERFUMERIA_A = 1L;
    private static final ZoneId ZONA = ZoneId.of("America/Argentina/Buenos_Aires");
    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-12-17T15:00:00Z"), ZONA);

    @Mock
    private PerfumeriaRepository perfumeriaRepository;

    @Mock
    private ProductoRepository productoRepository;

    @Mock
    private PedidoRepository pedidoRepository;

    @Mock
    private CredencialesMercadoPagoService credencialesService;

    private PedidoService pedidoService;

    @BeforeEach
    void setUp() {
        PerfumeriaService perfumeriaService = new PerfumeriaService(perfumeriaRepository, new PerfumeriaMapper(), null, null, null);
        // Semilla fija: el código sale siempre igual, pero con el mismo algoritmo que en producción.
        GeneradorCodigoPedido generador = new GeneradorCodigoPedido(new Random(42));
        pedidoService = new PedidoService(perfumeriaService, perfumeriaRepository, productoRepository,
                pedidoRepository, new PedidoMapper(), generador, credencialesService, RELOJ);
    }

    @Test
    void perfumeriaInexistenteOInactivaResponde404SinBuscarProductos() {
        when(perfumeriaRepository.findBySlugAndActivaTrue("cerrada")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> pedidoService.crear("cerrada", pedidoConRetiro(item(10L, 1))))
                .isInstanceOf(RecursoNoEncontradoException.class);
        verify(productoRepository, never()).findByIdInAndPerfumeriaIdAndActivoTrue(anyCollection(), anyLong());
        verify(pedidoRepository, never()).save(any());
    }

    @Nested
    class ConPerfumeriaActiva {

        private Perfumeria perfumeria;

        @BeforeEach
        void perfumeriaA() {
            perfumeria = perfumeria(PERFUMERIA_A);
            when(perfumeriaRepository.findBySlugAndActivaTrue("lumiere")).thenReturn(Optional.of(perfumeria));
            // La perfumería vende online: sin esto, crear un pedido responde 409 (ver sinPagosHabilitados...).
            lenient().when(credencialesService.pagosHabilitados(PERFUMERIA_A)).thenReturn(true);
            // lenient: los casos que fallan antes de guardar no llegan a pedir la referencia ni a guardar.
            lenient().when(perfumeriaRepository.getReferenceById(PERFUMERIA_A)).thenReturn(perfumeria);
            lenient().when(pedidoRepository.save(any(Pedido.class))).thenAnswer(invocacion -> invocacion.getArgument(0));
        }

        @Test
        void sinPagosHabilitadosResponde409SinBuscarProductosNiGuardar() {
            // El catálogo ya oculta los botones (D-036), pero el backend no confía en eso.
            when(credencialesService.pagosHabilitados(PERFUMERIA_A)).thenReturn(false);

            assertThatThrownBy(() -> pedidoService.crear("lumiere", pedidoConRetiro(item(10L, 1))))
                    .isInstanceOf(ConflictoException.class)
                    .hasMessage("Esta perfumería no tiene compras online habilitadas");
            verify(productoRepository, never()).findByIdInAndPerfumeriaIdAndActivoTrue(anyCollection(), anyLong());
            verify(pedidoRepository, never()).save(any());
        }

        @Test
        void calculaElTotalConLosPreciosDeLaBase() {
            productosEnLaBase(
                    producto(10L, "Sauvage", 100, "150000.50", 5),
                    producto(11L, "Light Blue", 50, "99999.99", 1));

            PedidoPublicoResponseDTO pedido = pedidoService.crear("lumiere",
                    pedidoConRetiro(item(10L, 2), item(11L, 1)));

            // 2 × 150000,50 + 1 × 99999,99. BigDecimal: sin errores de redondeo de double.
            assertThat(pedido.total()).isEqualByComparingTo("400000.99");
            assertThat(pedido.items())
                    .extracting("productoId", "nombreProducto", "mililitros", "precioUnitario", "cantidad", "subtotal")
                    .containsExactly(
                            tuple(10L, "Sauvage", 100, new BigDecimal("150000.50"), 2, new BigDecimal("300001.00")),
                            tuple(11L, "Light Blue", 50, new BigDecimal("99999.99"), 1, new BigDecimal("99999.99")));
        }

        @Test
        void creaElPedidoPendienteDePagoQueVenceEn30Minutos() {
            productosEnLaBase(producto(10L, "Sauvage", 100, "150000.00", 5));

            PedidoPublicoResponseDTO pedido = pedidoService.crear("lumiere", pedidoConRetiro(item(10L, 1)));

            assertThat(pedido.estado()).isEqualTo(EstadoPedido.PENDIENTE_PAGO);
            // 15:00 UTC = 12:00 en Buenos Aires: el vencimiento usa la zona del reloj.
            assertThat(pedido.venceEn()).isEqualTo(LocalDateTime.of(2026, 12, 17, 12, 30));
            assertThat(pedido.pagadoEn()).isNull();
            assertThat(pedido.codigo()).hasSize(GeneradorCodigoPedido.LARGO);
        }

        @Test
        void guardaElPedidoEnLaPerfumeriaDelSlugConLosDatosDelComprador() {
            productosEnLaBase(producto(10L, "Sauvage", 100, "150000.00", 5));

            pedidoService.crear("lumiere", pedidoConEnvio("  Calle Falsa 123  ", item(10L, 1)));

            Pedido guardado = capturarPedidoGuardado();
            assertThat(guardado.getPerfumeria()).isSameAs(perfumeria);
            assertThat(guardado.getItems()).allSatisfy(item -> assertThat(item.getPerfumeria()).isSameAs(perfumeria));
            assertThat(guardado.getCompradorNombre()).isEqualTo("Ana Pérez");
            assertThat(guardado.getDireccionEntrega()).isEqualTo("Calle Falsa 123");
        }

        @Test
        void buscaLosProductosSoloEnLaPerfumeriaDelSlug() {
            productosEnLaBase(producto(10L, "Sauvage", 100, "150000.00", 5));

            pedidoService.crear("lumiere", pedidoConRetiro(item(10L, 1)));

            verify(productoRepository).findByIdInAndPerfumeriaIdAndActivoTrue(List.of(10L), PERFUMERIA_A);
        }

        @Test
        void noDescuentaElStockAlCrearElPedido() {
            Producto sauvage = producto(10L, "Sauvage", 100, "150000.00", 5);
            productosEnLaBase(sauvage);

            pedidoService.crear("lumiere", pedidoConRetiro(item(10L, 3)));

            // D-017: se descuenta cuando Mercado Pago confirma el pago, no antes.
            assertThat(sauvage.getStock()).isEqualTo(5);
            verify(productoRepository, never()).save(any());
        }

        @Test
        void conRetiroNoGuardaLaDireccion() {
            productosEnLaBase(producto(10L, "Sauvage", 100, "150000.00", 5));
            PedidoRequestDTO request = new PedidoRequestDTO("Ana Pérez", "ana@test.com", "5491122334455",
                    TipoEntrega.RETIRO, "Calle Falsa 123", List.of(item(10L, 1)));

            pedidoService.crear("lumiere", request);

            assertThat(capturarPedidoGuardado().getDireccionEntrega()).isNull();
        }

        @Test
        void envioSinDireccionResponde400EnElCampo() {
            assertThatThrownBy(() -> pedidoService.crear("lumiere", pedidoConEnvio("   ", item(10L, 1))))
                    .isInstanceOf(DatosInvalidosException.class)
                    .hasFieldOrPropertyWithValue("campo", "direccionEntrega");
            verify(pedidoRepository, never()).save(any());
        }

        @Test
        void productoRepetidoResponde400() {
            assertThatThrownBy(() -> pedidoService.crear("lumiere", pedidoConRetiro(item(10L, 1), item(10L, 2))))
                    .isInstanceOf(DatosInvalidosException.class)
                    .hasFieldOrPropertyWithValue("campo", "items");
            verify(pedidoRepository, never()).save(any());
        }

        @Test
        void productoQueNoEstaActivoEnLaPerfumeriaResponde404() {
            // El 99 puede ser inexistente, inactivo o de otra perfumería: la consulta no lo devuelve
            // y la respuesta es la misma en los tres casos (D-013).
            productosEnLaBase(producto(10L, "Sauvage", 100, "150000.00", 5));

            assertThatThrownBy(() -> pedidoService.crear("lumiere", pedidoConRetiro(item(10L, 1), item(99L, 1))))
                    .isInstanceOf(RecursoNoEncontradoException.class)
                    .hasMessage("Producto con id 99 no encontrado");
            verify(pedidoRepository, never()).save(any());
        }

        @Test
        void sinStockSuficienteResponde409SinDecirCuantoQueda() {
            productosEnLaBase(producto(10L, "Sauvage", 100, "150000.00", 2));

            assertThatThrownBy(() -> pedidoService.crear("lumiere", pedidoConRetiro(item(10L, 3))))
                    .isInstanceOf(ConflictoException.class)
                    .hasMessage("No hay stock suficiente de Sauvage 100 ml");
            verify(pedidoRepository, never()).save(any());
        }

        @Test
        void comprarJustoElStockDisponibleEstaPermitido() {
            productosEnLaBase(producto(10L, "Sauvage", 100, "150000.00", 3));

            PedidoPublicoResponseDTO pedido = pedidoService.crear("lumiere", pedidoConRetiro(item(10L, 3)));

            assertThat(pedido.items()).extracting("cantidad").containsExactly(3);
        }

        @Test
        void elCodigoNoRepiteUnoExistente() {
            productosEnLaBase(producto(10L, "Sauvage", 100, "150000.00", 5));
            // El primer código generado ya existe: el generador tiene que sacar otro.
            when(pedidoRepository.existsByCodigo(any())).thenReturn(true, false);

            pedidoService.crear("lumiere", pedidoConRetiro(item(10L, 1)));

            verify(pedidoRepository, times(2)).existsByCodigo(any());
        }

        @Test
        void obtenerPublicoBuscaElCodigoEnLaPerfumeriaDelSlugYAceptaMinusculas() {
            Pedido pedido = new Pedido();
            pedido.setCodigo("K7MQ4XHT2P");
            pedido.setEstado(EstadoPedido.PAGADO);
            when(pedidoRepository.findByCodigoAndPerfumeriaId("K7MQ4XHT2P", PERFUMERIA_A)).thenReturn(Optional.of(pedido));

            PedidoPublicoResponseDTO resultado = pedidoService.obtenerPublico("lumiere", " k7mq4xht2p ");

            assertThat(resultado.codigo()).isEqualTo("K7MQ4XHT2P");
            assertThat(resultado.estado()).isEqualTo(EstadoPedido.PAGADO);
        }

        @Test
        void obtenerPublicoConCodigoDeOtraPerfumeriaResponde404() {
            // El repositorio busca por código Y perfumería: el pedido de otra perfumería no vuelve.
            when(pedidoRepository.findByCodigoAndPerfumeriaId("CODIGODEB1", PERFUMERIA_A)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> pedidoService.obtenerPublico("lumiere", "CODIGODEB1"))
                    .isInstanceOf(RecursoNoEncontradoException.class);
        }

        private Pedido capturarPedidoGuardado() {
            ArgumentCaptor<Pedido> captor = ArgumentCaptor.forClass(Pedido.class);
            verify(pedidoRepository).save(captor.capture());
            return captor.getValue();
        }

        private void productosEnLaBase(Producto... productos) {
            when(productoRepository.findByIdInAndPerfumeriaIdAndActivoTrue(anyCollection(), eq(PERFUMERIA_A)))
                    .thenReturn(List.of(productos));
        }
    }

    private static PedidoRequestDTO pedidoConRetiro(ItemPedidoRequestDTO... items) {
        return new PedidoRequestDTO("Ana Pérez", "ana@test.com", "5491122334455",
                TipoEntrega.RETIRO, null, List.of(items));
    }

    private static PedidoRequestDTO pedidoConEnvio(String direccion, ItemPedidoRequestDTO... items) {
        return new PedidoRequestDTO("  Ana Pérez ", "ana@test.com", "5491122334455",
                TipoEntrega.ENVIO, direccion, List.of(items));
    }

    private static ItemPedidoRequestDTO item(Long productoId, int cantidad) {
        return new ItemPedidoRequestDTO(productoId, cantidad);
    }

    private static Perfumeria perfumeria(Long id) {
        Perfumeria perfumeria = new Perfumeria();
        ReflectionTestUtils.setField(perfumeria, "id", id);
        perfumeria.setSlug("lumiere");
        perfumeria.setNombre("Perfumería Lumière");
        perfumeria.setActiva(true);
        return perfumeria;
    }

    private static Producto producto(Long id, String nombre, int mililitros, String precio, int stock) {
        Producto producto = new Producto();
        ReflectionTestUtils.setField(producto, "id", id);
        producto.setNombre(nombre);
        producto.setMililitros(mililitros);
        producto.setPrecio(new BigDecimal(precio));
        producto.setStock(stock);
        return producto;
    }
}
