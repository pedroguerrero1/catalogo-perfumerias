package com.catalogoperfumerias.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Una línea del carrito. Solo producto y cantidad: el precio lo pone el backend desde la base,
 * nunca desde lo que manda el navegador (regla de pagos en CLAUDE.md, D-016).
 */
public record ItemPedidoRequestDTO(

        @NotNull(message = "El producto es obligatorio")
        Long productoId,

        // Tope para una compra de mostrador: evita pedidos absurdos antes de mirar el stock.
        @NotNull(message = "La cantidad es obligatoria")
        @Positive(message = "La cantidad tiene que ser al menos 1")
        @Max(value = 99, message = "La cantidad no puede superar 99 unidades")
        Integer cantidad
) {
}
