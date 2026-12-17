package com.catalogoperfumerias.controller;

import com.catalogoperfumerias.dto.ItemPedidoRequestDTO;
import com.catalogoperfumerias.dto.ItemPedidoResponseDTO;
import com.catalogoperfumerias.dto.PagoPedidoResponseDTO;
import com.catalogoperfumerias.dto.PedidoPublicoResponseDTO;
import com.catalogoperfumerias.dto.PedidoRequestDTO;
import com.catalogoperfumerias.entity.EstadoPedido;
import com.catalogoperfumerias.entity.TipoEntrega;
import com.catalogoperfumerias.exception.ConflictoException;
import com.catalogoperfumerias.exception.RecursoNoEncontradoException;
import com.catalogoperfumerias.exception.ServicioPagosException;
import com.catalogoperfumerias.security.SeguridadDePrueba;
import com.catalogoperfumerias.service.PagoPedidoService;
import com.catalogoperfumerias.service.PedidoService;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Pedidos del catálogo público: sin login, validaciones del body y status codes (D-016). */
@WebMvcTest(PedidoPublicoController.class)
@SeguridadDePrueba
class PedidoPublicoControllerTest {

    private static final String URL = "/api/publico/lumiere/pedidos";

    private static final PedidoPublicoResponseDTO PEDIDO = new PedidoPublicoResponseDTO(
            "K7MQ4XHT2P", EstadoPedido.PENDIENTE_PAGO, TipoEntrega.RETIRO, new BigDecimal("300000.00"),
            LocalDateTime.of(2026, 12, 17, 12, 0), LocalDateTime.of(2026, 12, 17, 12, 30), null,
            List.of(new ItemPedidoResponseDTO(10L, "Sauvage", 100, new BigDecimal("150000.00"), 2,
                    new BigDecimal("300000.00"))));

    private static final String PEDIDO_VALIDO = """
            {
              "compradorNombre": "Ana Pérez",
              "compradorEmail": "ana@test.com",
              "compradorTelefono": "5491122334455",
              "tipoEntrega": "RETIRO",
              "items": [{"productoId": 10, "cantidad": 2}]
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PedidoService pedidoService;

    @MockitoBean
    private PagoPedidoService pagoPedidoService;

    @Nested
    class Crear {

        @Test
        void sinAutenticarResponde201ConLocationYSinDatosDelComprador() throws Exception {
            given(pedidoService.crear(eq("lumiere"), any())).willReturn(PEDIDO);

            mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(PEDIDO_VALIDO))
                    .andExpect(status().isCreated())
                    .andExpect(header().string("Location", "http://localhost" + URL + "/K7MQ4XHT2P"))
                    .andExpect(jsonPath("$.codigo").value("K7MQ4XHT2P"))
                    .andExpect(jsonPath("$.estado").value("PENDIENTE_PAGO"))
                    .andExpect(jsonPath("$.total").value(300000.00))
                    .andExpect(jsonPath("$.items[0].subtotal").value(300000.00))
                    .andExpect(jsonPath("$.compradorEmail").doesNotExist())
                    .andExpect(jsonPath("$.id").doesNotExist());

            verify(pedidoService).crear("lumiere", new PedidoRequestDTO("Ana Pérez", "ana@test.com",
                    "5491122334455", TipoEntrega.RETIRO, null, List.of(new ItemPedidoRequestDTO(10L, 2))));
        }

        @Test
        void unPrecioEnElBodySeIgnora() throws Exception {
            // El DTO no tiene campo de precio: aunque el navegador lo mande, no llega al service.
            given(pedidoService.crear(eq("lumiere"), any())).willReturn(PEDIDO);

            mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("""
                            {
                              "compradorNombre": "Ana Pérez",
                              "compradorEmail": "ana@test.com",
                              "compradorTelefono": "5491122334455",
                              "tipoEntrega": "RETIRO",
                              "total": 1,
                              "items": [{"productoId": 10, "cantidad": 2, "precio": 1}]
                            }
                            """))
                    .andExpect(status().isCreated());

            verify(pedidoService).crear("lumiere", new PedidoRequestDTO("Ana Pérez", "ana@test.com",
                    "5491122334455", TipoEntrega.RETIRO, null, List.of(new ItemPedidoRequestDTO(10L, 2))));
        }

        @Test
        void datosInvalidosResponden400ConCadaCampoSinLlamarAlService() throws Exception {
            mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("""
                            {
                              "compradorNombre": "",
                              "compradorEmail": "no-es-un-email",
                              "compradorTelefono": "11-2233-4455",
                              "items": [{"productoId": 10, "cantidad": 0}]
                            }
                            """))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores.compradorNombre").value("El nombre es obligatorio"))
                    .andExpect(jsonPath("$.errores.compradorEmail").value("El email no es válido"))
                    .andExpect(jsonPath("$.errores.compradorTelefono").exists())
                    .andExpect(jsonPath("$.errores.tipoEntrega").value("Elegí retiro o envío"))
                    .andExpect(jsonPath("$['errores']['items[0].cantidad']").value("La cantidad tiene que ser al menos 1"));

            verifyNoInteractions(pedidoService);
        }

        @Test
        void carritoVacioResponde400() throws Exception {
            mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("""
                            {
                              "compradorNombre": "Ana Pérez",
                              "compradorEmail": "ana@test.com",
                              "compradorTelefono": "5491122334455",
                              "tipoEntrega": "RETIRO",
                              "items": []
                            }
                            """))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores.items").value("El carrito está vacío"));

            verifyNoInteractions(pedidoService);
        }

        @Test
        void productoQueNoEstaEnLaPerfumeriaResponde404() throws Exception {
            given(pedidoService.crear(eq("lumiere"), any()))
                    .willThrow(new RecursoNoEncontradoException("Producto", 10L));

            mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(PEDIDO_VALIDO))
                    .andExpect(status().isNotFound());
        }

        @Test
        void sinStockResponde409() throws Exception {
            given(pedidoService.crear(eq("lumiere"), any()))
                    .willThrow(new ConflictoException("No hay stock suficiente de Sauvage 100 ml"));

            mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(PEDIDO_VALIDO))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.detail").value("No hay stock suficiente de Sauvage 100 ml"));
        }
    }

    @Nested
    class Obtener {

        @Test
        void sinAutenticarDevuelveElPedido() throws Exception {
            given(pedidoService.obtenerPublico("lumiere", "K7MQ4XHT2P")).willReturn(PEDIDO);

            mockMvc.perform(get(URL + "/K7MQ4XHT2P"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.codigo").value("K7MQ4XHT2P"))
                    .andExpect(jsonPath("$.items[0].nombreProducto").value("Sauvage"))
                    .andExpect(jsonPath("$.compradorNombre").doesNotExist());
        }

        @Test
        void codigoInexistenteOdeOtraPerfumeriaResponde404() throws Exception {
            given(pedidoService.obtenerPublico("lumiere", "NOEXISTE00"))
                    .willThrow(new RecursoNoEncontradoException("Pedido no encontrado: NOEXISTE00"));

            mockMvc.perform(get(URL + "/NOEXISTE00"))
                    .andExpect(status().isNotFound());
        }
    }

    @Nested
    class Pagar {

        @Test
        void sinAutenticarDevuelveLaUrlDeCheckoutPro() throws Exception {
            given(pagoPedidoService.iniciarPago("lumiere", "K7MQ4XHT2P"))
                    .willReturn(new PagoPedidoResponseDTO("https://www.mercadopago.com.ar/checkout/v1/redirect?pref_id=p1"));

            mockMvc.perform(post(URL + "/K7MQ4XHT2P/pago"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.urlPago").value("https://www.mercadopago.com.ar/checkout/v1/redirect?pref_id=p1"));
        }

        @Test
        void unPedidoQueYaNoEsperaPagoResponde409() throws Exception {
            given(pagoPedidoService.iniciarPago("lumiere", "K7MQ4XHT2P"))
                    .willThrow(new ConflictoException("El pedido ya no se puede pagar"));

            mockMvc.perform(post(URL + "/K7MQ4XHT2P/pago"))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.detail").value("El pedido ya no se puede pagar"));
        }

        @Test
        void siMercadoPagoFallaResponde502SinMostrarLaCausa() throws Exception {
            given(pagoPedidoService.iniciarPago("lumiere", "K7MQ4XHT2P"))
                    .willThrow(new ServicioPagosException("Mercado Pago rechazó la preferencia (HTTP 401)", null));

            mockMvc.perform(post(URL + "/K7MQ4XHT2P/pago"))
                    .andExpect(status().isBadGateway())
                    .andExpect(jsonPath("$.detail").value("No se pudo iniciar el pago. Intentá de nuevo en unos minutos"));
        }
    }
}
