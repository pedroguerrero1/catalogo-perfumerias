package com.catalogoperfumerias.service;

import com.catalogoperfumerias.entity.EstadoPago;
import com.catalogoperfumerias.entity.EstadoPedido;
import com.catalogoperfumerias.entity.ItemPedido;
import com.catalogoperfumerias.entity.Pago;
import com.catalogoperfumerias.entity.Pedido;
import com.catalogoperfumerias.entity.Perfumeria;
import com.catalogoperfumerias.entity.Producto;
import com.catalogoperfumerias.repository.PagoRepository;
import com.catalogoperfumerias.repository.PedidoRepository;
import com.catalogoperfumerias.repository.ProductoRepository;
import com.catalogoperfumerias.service.ClienteMercadoPago.PagoMercadoPago;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Tests unitarios de RegistroPagoService: qué pasa con el pedido, el pago y el stock según el pago que informa
 * Mercado Pago (modelo-datos.md, "Estados del pedido" y paso 3.5). Repositorios mockeados y reloj fijo.
 * Que el bloqueo de verdad evite descontar dos veces con avisos simultáneos se prueba contra MySQL (tarea 13.8).
 */
@ExtendWith(MockitoExtension.class)
class RegistroPagoServiceTest {

    private static final Long PERFUMERIA_A = 1L;
    private static final Long PERFUMERIA_B = 2L;
    private static final String CODIGO = "K7MQ4XHT2P";
    private static final String MP_PAGO_ID = "123456789";
    private static final Long SAUVAGE = 10L;
    private static final Long LIGHT_BLUE = 11L;
    // 2 × 150000.50 + 1 × 100000.00
    private static final BigDecimal TOTAL = new BigDecimal("401001.00");
    private static final ZoneId ZONA = ZoneId.of("America/Argentina/Buenos_Aires");
    // 12:15 en Buenos Aires.
    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-12-17T15:15:00Z"), ZONA);

    @Mock
    private PedidoRepository pedidoRepository;

    @Mock
    private PagoRepository pagoRepository;

    @Mock
    private ProductoRepository productoRepository;

    private RegistroPagoService servicio;
    private Perfumeria lumiere;
    private Pedido pedido;

    @BeforeEach
    void crearServicioYPedido() {
        servicio = new RegistroPagoService(pedidoRepository, pagoRepository, productoRepository, RELOJ);
        lumiere = new Perfumeria();
        ReflectionTestUtils.setField(lumiere, "id", PERFUMERIA_A);
        pedido = pedido(EstadoPedido.PENDIENTE_PAGO);
    }

    @Nested
    class PagoAprobado {

        @Test
        void conStockSuficienteDescuentaTodoYQuedaPagado() {
            encontrarPedido();
            sinPagoGuardado();
            productosConStock(5, 1);
            descuentosQueFuncionan();

            servicio.registrar(PERFUMERIA_A, pagoMp(EstadoPago.APROBADO, TOTAL));

            assertThat(pedido.getEstado()).isEqualTo(EstadoPedido.PAGADO);
            assertThat(pedido.getPagadoEn()).isEqualTo(LocalDateTime.of(2026, 12, 17, 12, 15));
            // En el orden del bloqueo: dos pagos con los mismos productos no se traban entre sí.
            InOrder orden = inOrder(productoRepository);
            orden.verify(productoRepository).bloquearParaDescontar(Set.of(SAUVAGE, LIGHT_BLUE), PERFUMERIA_A);
            orden.verify(productoRepository).descontarStock(SAUVAGE, 2);
            orden.verify(productoRepository).descontarStock(LIGHT_BLUE, 1);
        }

        @Test
        void guardaElPagoConLoQueInformaMercadoPago() {
            encontrarPedido();
            sinPagoGuardado();
            productosConStock(5, 1);
            descuentosQueFuncionan();

            servicio.registrar(PERFUMERIA_A, pagoMp(EstadoPago.APROBADO, TOTAL));

            Pago pago = pagoGuardado();
            assertThat(pago.getMpPagoId()).isEqualTo(MP_PAGO_ID);
            assertThat(pago.getPedido()).isSameAs(pedido);
            assertThat(pago.getPerfumeria()).isSameAs(lumiere);
            assertThat(pago.getEstado()).isEqualTo(EstadoPago.APROBADO);
            assertThat(pago.getEstadoDetalle()).isEqualTo("accredited");
            assertThat(pago.getMonto()).isEqualByComparingTo(TOTAL);
            assertThat(pago.getMedioPago()).isEqualTo("visa");
            // Mercado Pago informa la hora con su zona (-04:00): se guarda en la de la aplicación.
            assertThat(pago.getAprobadoEn()).isEqualTo(LocalDateTime.of(2026, 12, 17, 12, 10));
        }

        @Test
        void unPagoTardioConElPedidoVencidoTambienQuedaPagado() {
            pedido = pedido(EstadoPedido.VENCIDO);
            encontrarPedido();
            sinPagoGuardado();
            productosConStock(2, 1);
            descuentosQueFuncionan();

            servicio.registrar(PERFUMERIA_A, pagoMp(EstadoPago.APROBADO, TOTAL));

            assertThat(pedido.getEstado()).isEqualTo(EstadoPedido.PAGADO);
            verify(productoRepository).descontarStock(SAUVAGE, 2);
        }

        @Test
        void siUnProductoNoAlcanzaRequiereRevisionSinDescontarNada() {
            encontrarPedido();
            sinPagoGuardado();
            // Sauvage alcanza; Light Blue se vendió mientras el comprador pagaba.
            productosConStock(5, 0);

            servicio.registrar(PERFUMERIA_A, pagoMp(EstadoPago.APROBADO, TOTAL));

            assertThat(pedido.getEstado()).isEqualTo(EstadoPedido.REQUIERE_REVISION);
            assertThat(pedido.getPagadoEn()).isNull();
            verify(productoRepository, never()).descontarStock(anyLong(), anyInt());
            assertThat(pagoGuardado().getEstado()).isEqualTo(EstadoPago.APROBADO);
        }

        @Test
        void siFaltaUnProductoRequiereRevision() {
            encontrarPedido();
            sinPagoGuardado();
            when(productoRepository.bloquearParaDescontar(any(), any()))
                    .thenReturn(List.of(producto(SAUVAGE, 5)));

            servicio.registrar(PERFUMERIA_A, pagoMp(EstadoPago.APROBADO, TOTAL));

            assertThat(pedido.getEstado()).isEqualTo(EstadoPedido.REQUIERE_REVISION);
            verify(productoRepository, never()).descontarStock(anyLong(), anyInt());
        }

        @Test
        void conUnMontoDistintoAlTotalRequiereRevisionSinTocarElStock() {
            encontrarPedido();
            sinPagoGuardado();

            servicio.registrar(PERFUMERIA_A, pagoMp(EstadoPago.APROBADO, new BigDecimal("1.00")));

            assertThat(pedido.getEstado()).isEqualTo(EstadoPedido.REQUIERE_REVISION);
            verifyNoInteractions(productoRepository);
        }

        @Test
        void elMismoMontoConOtraEscalaNoEsDistinto() {
            // Mercado Pago puede informar 401001 o 401001.0: el total de la base tiene dos decimales.
            encontrarPedido();
            sinPagoGuardado();
            productosConStock(5, 1);
            descuentosQueFuncionan();

            servicio.registrar(PERFUMERIA_A, pagoMp(EstadoPago.APROBADO, new BigDecimal("401001")));

            assertThat(pedido.getEstado()).isEqualTo(EstadoPedido.PAGADO);
        }

        @Test
        void conElPedidoCanceladoRequiereRevisionSinTocarElStock() {
            // El admin lo canceló mientras el comprador pagaba: decide él si lo entrega o lo reembolsa.
            pedido = pedido(EstadoPedido.CANCELADO);
            encontrarPedido();
            sinPagoGuardado();

            servicio.registrar(PERFUMERIA_A, pagoMp(EstadoPago.APROBADO, TOTAL));

            assertThat(pedido.getEstado()).isEqualTo(EstadoPedido.REQUIERE_REVISION);
            verifyNoInteractions(productoRepository);
        }

        @Test
        void siElDescuentoFallaLanzaParaDeshacerTodo() {
            // No debería pasar con los productos bloqueados. Si pasa, la excepción deshace la transacción entera.
            encontrarPedido();
            sinPagoGuardado();
            productosConStock(5, 1);
            when(productoRepository.descontarStock(SAUVAGE, 2)).thenReturn(1);
            when(productoRepository.descontarStock(LIGHT_BLUE, 1)).thenReturn(0);

            assertThatThrownBy(() -> servicio.registrar(PERFUMERIA_A, pagoMp(EstadoPago.APROBADO, TOTAL)))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining(CODIGO);
        }
    }

    @Nested
    class Idempotencia {

        @Test
        void elMismoAvisoDosVecesNoDescuentaOtraVez() {
            // El primer aviso ya dejó el pedido pagado y el pago guardado como aprobado.
            pedido = pedido(EstadoPedido.PAGADO);
            Pago yaGuardado = pagoGuardadoAntes(EstadoPago.APROBADO);
            encontrarPedido();
            when(pagoRepository.findByMpPagoId(MP_PAGO_ID)).thenReturn(Optional.of(yaGuardado));

            servicio.registrar(PERFUMERIA_A, pagoMp(EstadoPago.APROBADO, TOTAL));

            assertThat(pedido.getEstado()).isEqualTo(EstadoPedido.PAGADO);
            verifyNoInteractions(productoRepository);
            // Se actualiza la misma fila, no se crea otra.
            assertThat(pagoGuardado()).isSameAs(yaGuardado);
        }

        @Test
        void unPagoQueSeAproboDespuesDeEstarEnProcesoActualizaLaMismaFila() {
            Pago pendiente = pagoGuardadoAntes(EstadoPago.EN_PROCESO);
            encontrarPedido();
            when(pagoRepository.findByMpPagoId(MP_PAGO_ID)).thenReturn(Optional.of(pendiente));
            productosConStock(5, 1);
            descuentosQueFuncionan();

            servicio.registrar(PERFUMERIA_A, pagoMp(EstadoPago.APROBADO, TOTAL));

            assertThat(pedido.getEstado()).isEqualTo(EstadoPedido.PAGADO);
            assertThat(pagoGuardado()).isSameAs(pendiente);
            assertThat(pendiente.getEstado()).isEqualTo(EstadoPago.APROBADO);
        }

        @Test
        void otroPagoAprobadoParaUnPedidoYaPagadoQuedaGuardadoSinCambiarElPedido() {
            // Pagó en dos pestañas: el segundo pago queda registrado para que el admin lo reembolse.
            pedido = pedido(EstadoPedido.PAGADO);
            encontrarPedido();
            sinPagoGuardado();

            servicio.registrar(PERFUMERIA_A, pagoMp(EstadoPago.APROBADO, TOTAL));

            assertThat(pedido.getEstado()).isEqualTo(EstadoPedido.PAGADO);
            verifyNoInteractions(productoRepository);
            assertThat(pagoGuardado().getMpPagoId()).isEqualTo(MP_PAGO_ID);
        }

        @Test
        void unPagoYaRegistradoEnOtroPedidoNoSeProcesa() {
            Pedido otro = pedido(EstadoPedido.PENDIENTE_PAGO);
            ReflectionTestUtils.setField(otro, "id", 999L);
            Pago deOtroPedido = new Pago();
            deOtroPedido.setPedido(otro);
            encontrarPedido();
            when(pagoRepository.findByMpPagoId(MP_PAGO_ID)).thenReturn(Optional.of(deOtroPedido));

            servicio.registrar(PERFUMERIA_A, pagoMp(EstadoPago.APROBADO, TOTAL));

            assertThat(pedido.getEstado()).isEqualTo(EstadoPedido.PENDIENTE_PAGO);
            verify(pagoRepository, never()).save(any());
            verifyNoInteractions(productoRepository);
        }
    }

    @Nested
    class OtrosEstados {

        @ParameterizedTest
        @EnumSource(value = EstadoPago.class, names = {"PENDIENTE", "EN_PROCESO", "RECHAZADO", "CANCELADO", "EN_MEDIACION"})
        void unPagoNoAprobadoSeGuardaSinCambiarElPedido(EstadoPago estado) {
            // Un rechazo no cambia nada: el comprador puede reintentar hasta que vence.
            encontrarPedido();
            sinPagoGuardado();

            servicio.registrar(PERFUMERIA_A, pagoMp(estado, TOTAL));

            assertThat(pedido.getEstado()).isEqualTo(EstadoPedido.PENDIENTE_PAGO);
            assertThat(pagoGuardado().getEstado()).isEqualTo(estado);
            verifyNoInteractions(productoRepository);
        }

        @ParameterizedTest
        @EnumSource(value = EstadoPago.class, names = {"REEMBOLSADO", "CONTRACARGO"})
        void unReembolsoOContracargoDeUnPedidoPagadoLoPasaAReembolsadoSinDevolverStock(EstadoPago estado) {
            pedido = pedido(EstadoPedido.PAGADO);
            encontrarPedido();
            when(pagoRepository.findByMpPagoId(MP_PAGO_ID)).thenReturn(Optional.of(pagoGuardadoAntes(EstadoPago.APROBADO)));

            servicio.registrar(PERFUMERIA_A, pagoMp(estado, TOTAL));

            assertThat(pedido.getEstado()).isEqualTo(EstadoPedido.REEMBOLSADO);
            verifyNoInteractions(productoRepository);
        }

        @Test
        void unReembolsoDeUnPedidoEnRevisionLoPasaAReembolsado() {
            pedido = pedido(EstadoPedido.REQUIERE_REVISION);
            encontrarPedido();
            sinPagoGuardado();

            servicio.registrar(PERFUMERIA_A, pagoMp(EstadoPago.REEMBOLSADO, TOTAL));

            assertThat(pedido.getEstado()).isEqualTo(EstadoPedido.REEMBOLSADO);
        }

        @ParameterizedTest
        @EnumSource(value = EstadoPedido.class, names = {"PENDIENTE_PAGO", "ENTREGADO", "VENCIDO", "CANCELADO", "REEMBOLSADO"})
        void unReembolsoDeUnPedidoQueNoEstabaPagadoNoLoCambia(EstadoPedido estado) {
            // Por ejemplo, un contracargo de un pedido ya entregado: el pago queda guardado y el admin lo ve.
            pedido = pedido(estado);
            encontrarPedido();
            sinPagoGuardado();

            servicio.registrar(PERFUMERIA_A, pagoMp(EstadoPago.CONTRACARGO, TOTAL));

            assertThat(pedido.getEstado()).isEqualTo(estado);
            assertThat(pagoGuardado().getEstado()).isEqualTo(EstadoPago.CONTRACARGO);
        }
    }

    @Nested
    class PedidoQueNoEsDeLaPerfumeria {

        @Test
        void unPedidoDeOtraPerfumeriaNoSeEncuentraNiSeProcesa() {
            // El pedido existe, pero en la perfumería A: el aviso llegó por la URL de la B.
            when(pedidoRepository.buscarPorCodigoParaActualizar(CODIGO, PERFUMERIA_B)).thenReturn(Optional.empty());

            servicio.registrar(PERFUMERIA_B, pagoMp(EstadoPago.APROBADO, TOTAL));

            verify(pedidoRepository).buscarPorCodigoParaActualizar(CODIGO, PERFUMERIA_B);
            assertThat(pedido.getEstado()).isEqualTo(EstadoPedido.PENDIENTE_PAGO);
            verifyNoInteractions(pagoRepository, productoRepository);
        }

        @Test
        void unPagoSinReferenciaExternaNoBuscaPedido() {
            // Un pago de la cuenta que no salió del catálogo (por ejemplo, un cobro con link de pago).
            servicio.registrar(PERFUMERIA_A, new PagoMercadoPago(MP_PAGO_ID, EstadoPago.APROBADO, null, TOTAL,
                    "visa", null, null));

            verifyNoInteractions(pedidoRepository, pagoRepository, productoRepository);
        }
    }

    private void encontrarPedido() {
        when(pedidoRepository.buscarPorCodigoParaActualizar(CODIGO, PERFUMERIA_A)).thenReturn(Optional.of(pedido));
    }

    private void sinPagoGuardado() {
        when(pagoRepository.findByMpPagoId(MP_PAGO_ID)).thenReturn(Optional.empty());
    }

    private void productosConStock(int stockSauvage, int stockLightBlue) {
        when(productoRepository.bloquearParaDescontar(any(), any()))
                .thenReturn(List.of(producto(SAUVAGE, stockSauvage), producto(LIGHT_BLUE, stockLightBlue)));
    }

    private void descuentosQueFuncionan() {
        when(productoRepository.descontarStock(anyLong(), anyInt())).thenReturn(1);
    }

    private Pago pagoGuardado() {
        ArgumentCaptor<Pago> captor = ArgumentCaptor.forClass(Pago.class);
        verify(pagoRepository).save(captor.capture());
        return captor.getValue();
    }

    private Pago pagoGuardadoAntes(EstadoPago estado) {
        Pago pago = new Pago();
        pago.setPerfumeria(lumiere);
        pago.setPedido(pedido);
        pago.setMpPagoId(MP_PAGO_ID);
        pago.setEstado(estado);
        return pago;
    }

    private static PagoMercadoPago pagoMp(EstadoPago estado, BigDecimal monto) {
        OffsetDateTime aprobadoEn = estado == EstadoPago.APROBADO
                ? OffsetDateTime.parse("2026-12-17T11:10:00-04:00")
                : null;
        return new PagoMercadoPago(MP_PAGO_ID, estado, "accredited", monto, "visa", aprobadoEn, CODIGO);
    }

    private static Producto producto(Long id, int stock) {
        Producto producto = new Producto();
        ReflectionTestUtils.setField(producto, "id", id);
        producto.setStock(stock);
        return producto;
    }

    private Pedido pedido(EstadoPedido estado) {
        Pedido nuevo = new Pedido();
        ReflectionTestUtils.setField(nuevo, "id", 500L);
        nuevo.setPerfumeria(lumiere);
        nuevo.setCodigo(CODIGO);
        nuevo.setEstado(estado);
        nuevo.setTotal(TOTAL);
        nuevo.agregarItem(item(SAUVAGE, "150000.50", 2));
        nuevo.agregarItem(item(LIGHT_BLUE, "100000.00", 1));
        return nuevo;
    }

    private static ItemPedido item(Long productoId, String precio, int cantidad) {
        Producto producto = new Producto();
        ReflectionTestUtils.setField(producto, "id", productoId);
        ItemPedido item = new ItemPedido();
        item.setProducto(producto);
        item.setPrecioUnitario(new BigDecimal(precio));
        item.setCantidad(cantidad);
        return item;
    }
}
