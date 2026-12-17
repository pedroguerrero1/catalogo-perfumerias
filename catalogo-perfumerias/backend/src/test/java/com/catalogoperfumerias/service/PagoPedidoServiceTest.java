package com.catalogoperfumerias.service;

import com.catalogoperfumerias.dto.PagoPedidoResponseDTO;
import com.catalogoperfumerias.entity.EstadoPedido;
import com.catalogoperfumerias.entity.ItemPedido;
import com.catalogoperfumerias.entity.Pedido;
import com.catalogoperfumerias.entity.Perfumeria;
import com.catalogoperfumerias.entity.Producto;
import com.catalogoperfumerias.exception.ConflictoException;
import com.catalogoperfumerias.exception.RecursoNoEncontradoException;
import com.catalogoperfumerias.exception.ServicioPagosException;
import com.catalogoperfumerias.mapper.PerfumeriaMapper;
import com.catalogoperfumerias.repository.PedidoRepository;
import com.catalogoperfumerias.repository.PerfumeriaRepository;
import com.catalogoperfumerias.service.ClienteMercadoPago.ItemPreferencia;
import com.catalogoperfumerias.service.ClienteMercadoPago.NuevaPreferencia;
import com.catalogoperfumerias.service.ClienteMercadoPago.Preferencia;
import com.catalogoperfumerias.service.CredencialesMercadoPagoService.ParaCobrar;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionOperations;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Tests unitarios de PagoPedidoService: repositorios, credenciales y ClienteMercadoPago mockeados, reloj fijo.
 * Las transacciones se reemplazan por TransactionOperations.withoutTransaction(): acá importa qué se lee,
 * qué se manda a Mercado Pago y qué se guarda, no el manejo de transacciones de Spring.
 */
@ExtendWith(MockitoExtension.class)
class PagoPedidoServiceTest {

    private static final Long PERFUMERIA_A = 1L;
    private static final Long PEDIDO_ID = 500L;
    private static final String CODIGO = "K7MQ4XHT2P";
    private static final String TOKEN = "APP_USR-token-de-lumiere";
    private static final ZoneId ZONA = ZoneId.of("America/Argentina/Buenos_Aires");
    // 12:00 en Buenos Aires.
    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-12-17T15:00:00Z"), ZONA);
    private static final LocalDateTime AHORA = LocalDateTime.now(RELOJ);

    @Mock
    private PerfumeriaRepository perfumeriaRepository;

    @Mock
    private PedidoRepository pedidoRepository;

    @Mock
    private CredencialesMercadoPagoService credencialesService;

    @Mock
    private ClienteMercadoPago clienteMercadoPago;

    private Pedido pedido;

    @BeforeEach
    void perfumeriaConUnPedidoPendiente() {
        Perfumeria lumiere = new Perfumeria();
        ReflectionTestUtils.setField(lumiere, "id", PERFUMERIA_A);
        lumiere.setSlug("lumiere");
        lenient().when(perfumeriaRepository.findBySlugAndActivaTrue("lumiere")).thenReturn(Optional.of(lumiere));

        pedido = pedido(lumiere);
        lenient().when(pedidoRepository.findByCodigoAndPerfumeriaId(CODIGO, PERFUMERIA_A)).thenReturn(Optional.of(pedido));
        lenient().when(credencialesService.paraCobrar(PERFUMERIA_A)).thenReturn(Optional.of(new ParaCobrar(TOKEN)));
    }

    private PagoPedidoService servicio(String urlSitio, String urlApi) {
        PerfumeriaService perfumeriaService =
                new PerfumeriaService(perfumeriaRepository, new PerfumeriaMapper(), null, null, null);
        return new PagoPedidoService(perfumeriaService, pedidoRepository, credencialesService, clienteMercadoPago,
                TransactionOperations.withoutTransaction(), RELOJ, urlSitio, urlApi);
    }

    private PagoPedidoService servicio() {
        return servicio("https://sitio.ejemplo.test", "https://api.ejemplo.test");
    }

    @Nested
    class PrimeraVez {

        @BeforeEach
        void mercadoPagoCreaLaPreferencia() {
            lenient().when(clienteMercadoPago.crearPreferencia(any(), anyString()))
                    .thenReturn(new Preferencia("pref-123", "https://www.mercadopago.com.ar/checkout/v1/redirect?pref_id=pref-123"));
        }

        @Test
        void creaLaPreferenciaConElTokenDeLaPerfumeriaYDevuelveLaUrlDePago() {
            PagoPedidoResponseDTO respuesta = servicio().iniciarPago("lumiere", CODIGO);

            assertThat(respuesta.urlPago()).isEqualTo("https://www.mercadopago.com.ar/checkout/v1/redirect?pref_id=pref-123");
            verify(clienteMercadoPago).crearPreferencia(any(), eq(TOKEN));
            verify(pedidoRepository).guardarPreferencia(PEDIDO_ID, "pref-123");
        }

        @Test
        void laPreferenciaLlevaLosItemsYElTotalDelPedidoGuardado() {
            NuevaPreferencia nueva = preferenciaMandada(servicio());

            assertThat(nueva.referenciaExterna()).isEqualTo(CODIGO);
            assertThat(nueva.items())
                    .extracting(ItemPreferencia::id, ItemPreferencia::titulo, ItemPreferencia::cantidad,
                            ItemPreferencia::precioUnitario)
                    .containsExactly(tuple("10", "Sauvage 100 ml", 2, new BigDecimal("150000.50")));
        }

        @Test
        void venceALaMismaHoraQueElPedidoConLaZonaDelReloj() {
            NuevaPreferencia nueva = preferenciaMandada(servicio());

            assertThat(nueva.venceEn()).isEqualTo(OffsetDateTime.parse("2026-12-17T12:30:00-03:00"));
        }

        @Test
        void conHttpsAvisaAlWebhookDeEsaPerfumeriaYVuelveALaPaginaDelPedido() {
            NuevaPreferencia nueva = preferenciaMandada(servicio("https://sitio.ejemplo.test/", "https://api.ejemplo.test/"));

            // El id de la perfumería en la URL dice con qué secreto validar la firma (D-018). Barra final tolerada.
            assertThat(nueva.urlNotificacion())
                    .isEqualTo("https://api.ejemplo.test/api/publico/webhooks/mercadopago/1?source_news=webhooks");
            assertThat(nueva.urlRetorno()).isEqualTo("https://sitio.ejemplo.test/lumiere/pedido/K7MQ4XHT2P");
            assertThat(nueva.volverSolo()).isTrue();
        }

        @Test
        void enDesarrolloLocalSaleSinWebhookNiVueltaAutomatica() {
            NuevaPreferencia nueva = preferenciaMandada(servicio("http://localhost:3000", "http://localhost:8080"));

            assertThat(nueva.urlNotificacion()).isNull();
            assertThat(nueva.volverSolo()).isFalse();
            assertThat(nueva.urlRetorno()).isEqualTo("http://localhost:3000/lumiere/pedido/K7MQ4XHT2P");
        }

        @Test
        void aceptaElCodigoEnMinusculas() {
            servicio().iniciarPago("lumiere", " k7mq4xht2p ");

            verify(pedidoRepository).findByCodigoAndPerfumeriaId(CODIGO, PERFUMERIA_A);
        }

        @Test
        void siMercadoPagoFallaNoGuardaNadaYElErrorSigue() {
            when(clienteMercadoPago.crearPreferencia(any(), anyString()))
                    .thenThrow(new ServicioPagosException("Mercado Pago rechazó la preferencia (HTTP 401)", null));

            assertThatThrownBy(() -> servicio().iniciarPago("lumiere", CODIGO)).isInstanceOf(ServicioPagosException.class);
            verify(pedidoRepository, never()).guardarPreferencia(anyLong(), anyString());
        }

        private NuevaPreferencia preferenciaMandada(PagoPedidoService servicio) {
            servicio.iniciarPago("lumiere", CODIGO);
            ArgumentCaptor<NuevaPreferencia> captor = ArgumentCaptor.forClass(NuevaPreferencia.class);
            verify(clienteMercadoPago).crearPreferencia(captor.capture(), eq(TOKEN));
            return captor.getValue();
        }
    }

    @Test
    void siYaTienePreferenciaLaReutilizaSinCrearOtra() {
        pedido.setMpPreferenciaId("pref-123");
        when(clienteMercadoPago.obtenerPreferencia("pref-123", TOKEN))
                .thenReturn(new Preferencia("pref-123", "https://mp.test/pref-123"));

        PagoPedidoResponseDTO respuesta = servicio().iniciarPago("lumiere", CODIGO);

        assertThat(respuesta.urlPago()).isEqualTo("https://mp.test/pref-123");
        verify(clienteMercadoPago, never()).crearPreferencia(any(), anyString());
        verify(pedidoRepository, never()).guardarPreferencia(anyLong(), anyString());
    }

    @Nested
    class NoSePuedePagar {

        @Test
        void unCodigoQueNoEsDeEsaPerfumeriaResponde404() {
            // findByCodigoAndPerfumeriaId filtra por perfumería: el pedido de otra llega como vacío.
            when(pedidoRepository.findByCodigoAndPerfumeriaId("OTRAPERF01", PERFUMERIA_A)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> servicio().iniciarPago("lumiere", "OTRAPERF01"))
                    .isInstanceOf(RecursoNoEncontradoException.class);
            verifyNoInteractions(clienteMercadoPago);
        }

        @Test
        void unaPerfumeriaInexistenteOInactivaResponde404() {
            when(perfumeriaRepository.findBySlugAndActivaTrue("cerrada")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> servicio().iniciarPago("cerrada", CODIGO))
                    .isInstanceOf(RecursoNoEncontradoException.class);
            verifyNoInteractions(clienteMercadoPago);
        }

        @ParameterizedTest
        @EnumSource(value = EstadoPedido.class, names = "PENDIENTE_PAGO", mode = EnumSource.Mode.EXCLUDE)
        void unPedidoQueNoEsperaPagoResponde409(EstadoPedido estado) {
            pedido.setEstado(estado);

            assertThatThrownBy(() -> servicio().iniciarPago("lumiere", CODIGO))
                    .isInstanceOf(ConflictoException.class)
                    .hasMessage("El pedido ya no se puede pagar");
            verifyNoInteractions(clienteMercadoPago);
        }

        @Test
        void unPedidoPendienteConElPlazoCumplidoResponde409AunqueLaTareaNoLoHayaVencido() {
            pedido.setVenceEn(AHORA);

            assertThatThrownBy(() -> servicio().iniciarPago("lumiere", CODIGO))
                    .isInstanceOf(ConflictoException.class)
                    .hasMessage("El pedido ya no se puede pagar");
            verifyNoInteractions(clienteMercadoPago);
        }

        @Test
        void sinPagosHabilitadosResponde409SinLlamarAMercadoPago() {
            when(credencialesService.paraCobrar(PERFUMERIA_A)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> servicio().iniciarPago("lumiere", CODIGO))
                    .isInstanceOf(ConflictoException.class)
                    .hasMessage("Esta perfumería no tiene compras online habilitadas");
            verifyNoInteractions(clienteMercadoPago);
        }
    }

    private static Pedido pedido(Perfumeria perfumeria) {
        Producto sauvage = new Producto();
        ReflectionTestUtils.setField(sauvage, "id", 10L);

        Pedido pedido = new Pedido();
        ReflectionTestUtils.setField(pedido, "id", PEDIDO_ID);
        pedido.setPerfumeria(perfumeria);
        pedido.setCodigo(CODIGO);
        pedido.setTotal(new BigDecimal("301001.00"));
        pedido.setVenceEn(AHORA.plusMinutes(30));

        ItemPedido item = new ItemPedido();
        item.setProducto(sauvage);
        item.setNombreProducto("Sauvage");
        item.setMililitros(100);
        item.setPrecioUnitario(new BigDecimal("150000.50"));
        item.setCantidad(2);
        pedido.agregarItem(item);
        return pedido;
    }
}
