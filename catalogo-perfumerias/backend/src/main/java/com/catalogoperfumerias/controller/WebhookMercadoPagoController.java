package com.catalogoperfumerias.controller;

import com.catalogoperfumerias.service.WebhookMercadoPagoService;
import com.catalogoperfumerias.service.WebhookMercadoPagoService.AvisoWebhook;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Avisos de Mercado Pago sobre los pagos de una perfumería (modelo-datos.md, paso 3; D-038).
 * Sin login: lo llama Mercado Pago, abierto por la regla /api/publico/** de SecurityConfig. Lo que lo protege es la
 * firma, que se valida con el secreto de la perfumería de la URL.
 *
 * El body no se lee a propósito (D-016): cualquiera puede mandar un JSON que diga "approved". El estado del pago se
 * consulta siempre a la API de Mercado Pago.
 */
@Tag(name = "Webhook de Mercado Pago")
@RestController
@RequestMapping("/api/publico/webhooks/mercadopago")
public class WebhookMercadoPagoController {

    private final WebhookMercadoPagoService webhookService;

    public WebhookMercadoPagoController(WebhookMercadoPagoService webhookService) {
        this.webhookService = webhookService;
    }

    // Headers y parámetros opcionales para Spring: si falta alguno, lo rechaza la firma (401) y no un 400 genérico.
    @PostMapping("/{perfumeriaId}")
    @ApiResponse(responseCode = "200", description = "Aviso recibido: procesado, o descartado porque reintentar no lo arregla")
    @ApiResponse(responseCode = "401", description = "Firma ausente o inválida")
    @ApiResponse(responseCode = "502", description = "Mercado Pago no respondió la consulta del pago: va a reintentar")
    public ResponseEntity<Void> recibir(@PathVariable Long perfumeriaId,
                                        @RequestHeader(name = "x-signature", required = false) String firma,
                                        @RequestHeader(name = "x-request-id", required = false) String idSolicitud,
                                        @RequestParam(name = "data.id", required = false) String dataId,
                                        @RequestParam(name = "type", required = false) String tipo) {
        webhookService.procesar(perfumeriaId, new AvisoWebhook(firma, idSolicitud, dataId, tipo));
        return ResponseEntity.ok().build();
    }
}
