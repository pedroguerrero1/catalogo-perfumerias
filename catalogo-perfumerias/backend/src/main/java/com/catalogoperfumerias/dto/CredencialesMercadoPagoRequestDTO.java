package com.catalogoperfumerias.dto;

import com.catalogoperfumerias.entity.ModoMercadoPago;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Credenciales de Mercado Pago que carga el admin (D-018). Nunca se le vuelven a mostrar, así que
 * accessToken y webhookSecret son obligatorios solo la primera vez: después, vacío significa
 * "dejar el que está guardado" (lo decide CredencialesMercadoPagoService) y sirve para cambiar solo el modo o activo.
 *
 * 300 caracteres como máximo: un access token real mide menos de 100, y cifrado tiene que entrar en VARCHAR(512).
 */
public record CredencialesMercadoPagoRequestDTO(

        @Size(max = 300, message = "El access token no puede superar los 300 caracteres")
        String accessToken,

        @Size(max = 300, message = "El secreto del webhook no puede superar los 300 caracteres")
        String webhookSecret,

        @NotNull(message = "El modo es obligatorio")
        ModoMercadoPago modo,

        // Boolean y no boolean: si falta en el JSON es un error, no un "false" que apaga los pagos sin querer.
        @NotNull(message = "Falta indicar si los pagos quedan activos")
        Boolean activo
) {
}
