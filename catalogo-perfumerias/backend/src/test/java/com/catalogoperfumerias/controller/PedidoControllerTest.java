package com.catalogoperfumerias.controller;

import com.catalogoperfumerias.dto.ItemPedidoResponseDTO;
import com.catalogoperfumerias.dto.PagoResponseDTO;
import com.catalogoperfumerias.dto.PedidoResponseDTO;
import com.catalogoperfumerias.dto.PedidoResumenResponseDTO;
import com.catalogoperfumerias.entity.EstadoPago;
import com.catalogoperfumerias.entity.EstadoPedido;
import com.catalogoperfumerias.entity.TipoEntrega;
import com.catalogoperfumerias.exception.ConflictoException;
import com.catalogoperfumerias.exception.RecursoNoEncontradoException;
import com.catalogoperfumerias.security.SeguridadDePrueba;
import com.catalogoperfumerias.security.UsuarioDePrueba;
import com.catalogoperfumerias.service.PedidoPanelService;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Pedidos del panel: login obligatorio, perfumería del usuario, parámetros validados y status codes. */
@WebMvcTest(PedidoController.class)
@SeguridadDePrueba
class PedidoControllerTest {

    private static final String URL = "/api/admin/pedidos";
    private static final Long PERFUMERIA_ID = 1L;

    private static final PedidoResumenResponseDTO RESUMEN = new PedidoResumenResponseDTO(
            5L, "K7MQ4XHT2P", EstadoPedido.PAGADO, "Ana Pérez", TipoEntrega.ENVIO,
            new BigDecimal("150000.00"), LocalDateTime.of(2026, 12, 17, 12, 0));

    private static final PedidoResponseDTO DETALLE = new PedidoResponseDTO(
            5L, "K7MQ4XHT2P", EstadoPedido.ENTREGADO, "Ana Pérez", "ana@test.com", "5491122334455",
            TipoEntrega.ENVIO, "Calle Falsa 123", new BigDecimal("150000.00"),
            LocalDateTime.of(2026, 12, 17, 12, 0), LocalDateTime.of(2026, 12, 17, 12, 30),
            LocalDateTime.of(2026, 12, 17, 12, 10),
            List.of(new ItemPedidoResponseDTO(10L, "Sauvage", 100, new BigDecimal("150000.00"), 1,
                    new BigDecimal("150000.00"))),
            List.of(new PagoResponseDTO("123456789", EstadoPago.APROBADO, "accredited", new BigDecimal("150000.00"),
                    "visa", LocalDateTime.of(2026, 12, 17, 12, 10), LocalDateTime.of(2026, 12, 17, 12, 9))));

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PedidoPanelService pedidoPanelService;

    @Test
    void sinAutenticarResponde401SinLlamarAlService() throws Exception {
        mockMvc.perform(get(URL)).andExpect(status().isUnauthorized());

        verifyNoInteractions(pedidoPanelService);
    }

    @Nested
    class Listar {

        @Test
        void usaLaPerfumeriaDelUsuarioYOrdenaLosMasNuevosPrimero() throws Exception {
            given(pedidoPanelService.listar(eq(PERFUMERIA_ID), isNull(), any()))
                    .willReturn(new PageImpl<>(List.of(RESUMEN), PageRequest.of(0, 20), 1));

            mockMvc.perform(get(URL).with(UsuarioDePrueba.admin(PERFUMERIA_ID)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.contenido[0].codigo").value("K7MQ4XHT2P"))
                    .andExpect(jsonPath("$.totalElementos").value(1));

            ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
            verify(pedidoPanelService).listar(eq(PERFUMERIA_ID), isNull(), captor.capture());
            assertThat(captor.getValue().getPageSize()).isEqualTo(20);
            assertThat(captor.getValue().getSort()).isEqualTo(PedidoController.ORDEN);
        }

        @Test
        void filtraPorEstado() throws Exception {
            given(pedidoPanelService.listar(eq(PERFUMERIA_ID), eq(EstadoPedido.PAGADO), any()))
                    .willReturn(new PageImpl<>(List.of(RESUMEN), PageRequest.of(0, 20), 1));

            mockMvc.perform(get(URL).param("estado", "PAGADO").with(UsuarioDePrueba.admin(PERFUMERIA_ID)))
                    .andExpect(status().isOk());

            verify(pedidoPanelService).listar(eq(PERFUMERIA_ID), eq(EstadoPedido.PAGADO), any());
        }

        @Test
        void unEstadoQueNoExisteResponde400() throws Exception {
            mockMvc.perform(get(URL).param("estado", "PERDIDO").with(UsuarioDePrueba.admin(PERFUMERIA_ID)))
                    .andExpect(status().isBadRequest());

            verifyNoInteractions(pedidoPanelService);
        }

        @Test
        void unTamanioMayorAlTopeResponde400() throws Exception {
            mockMvc.perform(get(URL).param("tamanio", "101").with(UsuarioDePrueba.admin(PERFUMERIA_ID)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores.tamanio").value("El tamaño no puede superar 100"));
        }
    }

    @Nested
    class Obtener {

        @Test
        void devuelveElDetalleConLosDatosDelComprador() throws Exception {
            given(pedidoPanelService.obtener(5L, PERFUMERIA_ID)).willReturn(DETALLE);

            mockMvc.perform(get(URL + "/5").with(UsuarioDePrueba.admin(PERFUMERIA_ID)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.compradorEmail").value("ana@test.com"))
                    .andExpect(jsonPath("$.direccionEntrega").value("Calle Falsa 123"))
                    .andExpect(jsonPath("$.items[0].nombreProducto").value("Sauvage"))
                    .andExpect(jsonPath("$.pagos[0].mpPagoId").value("123456789"))
                    .andExpect(jsonPath("$.pagos[0].estado").value("APROBADO"));
        }

        @Test
        void unPedidoDeOtraPerfumeriaResponde404() throws Exception {
            given(pedidoPanelService.obtener(5L, PERFUMERIA_ID))
                    .willThrow(new RecursoNoEncontradoException("Pedido", 5L));

            mockMvc.perform(get(URL + "/5").with(UsuarioDePrueba.admin(PERFUMERIA_ID)))
                    .andExpect(status().isNotFound());
        }
    }

    @Nested
    class CambiarEstado {

        @Test
        void cambiaElEstadoYDevuelveElDetalle() throws Exception {
            given(pedidoPanelService.cambiarEstado(5L, EstadoPedido.ENTREGADO, PERFUMERIA_ID)).willReturn(DETALLE);

            mockMvc.perform(patch(URL + "/5/estado").with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"estado": "ENTREGADO"}
                                    """))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.estado").value("ENTREGADO"));
        }

        @Test
        void sinEstadoResponde400() throws Exception {
            mockMvc.perform(patch(URL + "/5/estado").with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores.estado").value("El estado es obligatorio"));

            verifyNoInteractions(pedidoPanelService);
        }

        @Test
        void unCambioNoPermitidoResponde409() throws Exception {
            given(pedidoPanelService.cambiarEstado(5L, EstadoPedido.PAGADO, PERFUMERIA_ID))
                    .willThrow(new ConflictoException("Un pedido pendiente pago no se puede pasar a pagado"));

            mockMvc.perform(patch(URL + "/5/estado").with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"estado": "PAGADO"}
                                    """))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.detail").value("Un pedido pendiente pago no se puede pasar a pagado"));
        }

        @Test
        void sinAutenticarResponde401() throws Exception {
            mockMvc.perform(patch(URL + "/5/estado")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"estado": "CANCELADO"}
                                    """))
                    .andExpect(status().isUnauthorized());

            verifyNoInteractions(pedidoPanelService);
        }
    }
}
