package com.catalogoperfumerias.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/** Cambio rápido de precio desde el panel. Mismas reglas que en ProductoRequestDTO. */
public record PrecioRequestDTO(

        @NotNull(message = "El precio es obligatorio")
        @DecimalMin(value = "0", message = "El precio no puede ser negativo")
        @Digits(integer = 10, fraction = 2, message = "El precio admite hasta 10 dígitos enteros y 2 decimales")
        BigDecimal precio
) {
}
