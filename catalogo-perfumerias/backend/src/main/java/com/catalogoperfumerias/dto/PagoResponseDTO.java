package com.catalogoperfumerias.dto;

import com.catalogoperfumerias.entity.EstadoPago;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Un pago de Mercado Pago en el detalle del pedido del panel, tal como lo informó su API al webhook.
 * Le muestra al admin lo que el webhook no resuelve solo: un segundo pago aprobado para reembolsar, un rechazo
 * con su motivo (estadoDetalle) o un contracargo de un pedido ya entregado.
 *
 * @param mpPagoId el número de operación en Mercado Pago: con él el admin lo busca en su cuenta para reembolsarlo
 * @param creadoEn cuándo llegó el primer aviso de este pago
 */
public record PagoResponseDTO(
        String mpPagoId,
        EstadoPago estado,
        String estadoDetalle,
        BigDecimal monto,
        String medioPago,
        LocalDateTime aprobadoEn,
        LocalDateTime creadoEn
) {
}
