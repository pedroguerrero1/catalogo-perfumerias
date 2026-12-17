package com.catalogoperfumerias.dto;

import com.catalogoperfumerias.entity.ModoMercadoPago;

/**
 * Lo único que la API dice de las credenciales de Mercado Pago (D-018): si están cargadas, el modo y si están activas.
 * Nunca el token ni el secreto, ni siquiera cifrados: este DTO no tiene dónde ponerlos.
 */
public record CredencialesMercadoPagoResponseDTO(
        boolean configurado,
        ModoMercadoPago modo,
        boolean activo
) {

    /** La perfumería todavía no cargó credenciales: sin modo y sin pagos. */
    public static CredencialesMercadoPagoResponseDTO sinConfigurar() {
        return new CredencialesMercadoPagoResponseDTO(false, null, false);
    }
}
