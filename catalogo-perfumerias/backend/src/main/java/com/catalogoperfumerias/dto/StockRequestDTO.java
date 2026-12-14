package com.catalogoperfumerias.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

/** Cambio rápido de stock desde el panel: la cantidad nueva, no un incremento (D-017). */
public record StockRequestDTO(

        @NotNull(message = "El stock es obligatorio")
        @PositiveOrZero(message = "El stock no puede ser negativo")
        Integer stock
) {
}
