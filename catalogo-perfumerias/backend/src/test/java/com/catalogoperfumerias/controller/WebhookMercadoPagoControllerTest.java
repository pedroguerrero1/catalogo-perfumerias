package com.catalogoperfumerias.controller;

import com.catalogoperfumerias.exception.FirmaWebhookInvalidaException;
import com.catalogoperfumerias.exception.ServicioPagosException;
import com.catalogoperfumerias.security.SeguridadDePrueba;
import com.catalogoperfumerias.service.WebhookMercadoPagoService;
import com.catalogoperfumerias.service.WebhookMercadoPagoService.AvisoWebhook;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Webhook de Mercado Pago: sin login, qué se le pasa al service y qué status ve Mercado Pago (D-038). */
@WebMvcTest(WebhookMercadoPagoController.class)
@SeguridadDePrueba
class WebhookMercadoPagoControllerTest {

    private static final String URL = "/api/publico/webhooks/mercadopago/1";
    // Lo que manda Mercado Pago en el body. No se usa: el estado se consulta a su API.
    private static final String BODY = """
            {"action": "payment.updated", "type": "payment", "data": {"id": "123456789"}}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private WebhookMercadoPagoService webhookService;

    @Test
    void sinLoginPasaFirmaYDatosDeLaUrlAlServiceYResponde200() throws Exception {
        mockMvc.perform(post(URL)
                        .queryParam("source_news", "webhooks")
                        .queryParam("data.id", "123456789")
                        .queryParam("type", "payment")
                        .header("x-signature", "ts=1765981800,v1=abc")
                        .header("x-request-id", "solicitud-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isOk())
                .andExpect(content().string(""));

        verify(webhookService).procesar(1L,
                new AvisoWebhook("ts=1765981800,v1=abc", "solicitud-1", "123456789", "payment"));
    }

    @Test
    void sinHeadersNiParametrosLlegaAlServiceParaQueLoRechaceLaFirma() throws Exception {
        // Sin 400 de Spring: un aviso sin firma tiene que responder 401, como cualquier firma inválida.
        mockMvc.perform(post(URL))
                .andExpect(status().isOk());

        verify(webhookService).procesar(1L, new AvisoWebhook(null, null, null, null));
    }

    @Test
    void conFirmaInvalidaResponde401SinElMotivo() throws Exception {
        doThrow(new FirmaWebhookInvalidaException("Firma del webhook inválida: SIGNATURE_MISMATCH"))
                .when(webhookService).procesar(eq(1L), any());

        mockMvc.perform(post(URL).queryParam("data.id", "123456789").queryParam("type", "payment"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("La firma del aviso no es válida"));
    }

    @Test
    void siMercadoPagoNoRespondeResponde502ParaQueReintente() throws Exception {
        doThrow(new ServicioPagosException("No se pudo conectar con Mercado Pago para consultar el pago",
                new RuntimeException()))
                .when(webhookService).procesar(eq(1L), any());

        mockMvc.perform(post(URL).queryParam("data.id", "123456789").queryParam("type", "payment"))
                .andExpect(status().isBadGateway());
    }

    @Test
    void unaPerfumeriaQueNoEsUnNumeroResponde400SinLlamarAlService() throws Exception {
        mockMvc.perform(post("/api/publico/webhooks/mercadopago/lumiere"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(webhookService);
    }
}
