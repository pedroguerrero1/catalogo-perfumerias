package com.catalogoperfumerias.dto;

import com.catalogoperfumerias.entity.EstadoPedido;
import com.catalogoperfumerias.entity.TipoEntrega;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * El pedido para el comprador: la respuesta al crearlo y la página pública /{slug}/pedido/{codigo}.
 * Sin id ni datos del comprador (nombre, email, teléfono, dirección): cualquiera que tenga el código
 * puede ver esta página, así que solo muestra estado, items y total (modelo-datos.md, paso 4 del flujo).
 */
public record PedidoPublicoResponseDTO(
        String codigo,
        EstadoPedido estado,
        TipoEntrega tipoEntrega,
        BigDecimal total,
        LocalDateTime creadoEn,
        LocalDateTime venceEn,
        LocalDateTime pagadoEn,
        List<ItemPedidoResponseDTO> items
) {
}
