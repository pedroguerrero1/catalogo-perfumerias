package com.catalogoperfumerias.dto;

import com.catalogoperfumerias.entity.Genero;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Formulario completo de producto del panel, para crear y editar. Largos y rangos de la V1.
 * No trae perfumería (D-021), ni slug (D-014), ni imagen (Etapa 11), ni activo (nace activo; se cambia en la 5.7).
 * Marca, categoría y tipo llegan como id: el service verifica que sean de la perfumería (D-013).
 */
public record ProductoRequestDTO(

        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 150, message = "El nombre no puede superar los 150 caracteres")
        String nombre,

        @NotNull(message = "La marca es obligatoria")
        Long marcaId,

        @NotNull(message = "La categoría es obligatoria")
        Long categoriaId,

        @NotNull(message = "El tipo de producto es obligatorio")
        Long tipoProductoId,

        @NotNull(message = "El género es obligatorio")
        Genero genero,

        // SMALLINT UNSIGNED: de 1 a 65535.
        @NotNull(message = "Los mililitros son obligatorios")
        @Positive(message = "Los mililitros tienen que ser mayores a 0")
        @Max(value = 65535, message = "Los mililitros no pueden superar 65535")
        Integer mililitros,

        // DECIMAL(12,2): hasta 10 dígitos enteros y 2 decimales.
        @NotNull(message = "El precio es obligatorio")
        @DecimalMin(value = "0", message = "El precio no puede ser negativo")
        @Digits(integer = 10, fraction = 2, message = "El precio admite hasta 10 dígitos enteros y 2 decimales")
        BigDecimal precio,

        @NotNull(message = "El stock es obligatorio")
        @PositiveOrZero(message = "El stock no puede ser negativo")
        Integer stock,

        @Size(max = 2000, message = "La descripción no puede superar los 2000 caracteres")
        String descripcion,

        @Size(max = 255, message = "Las notas de salida no pueden superar los 255 caracteres")
        String notasSalida,

        @Size(max = 255, message = "Las notas de corazón no pueden superar los 255 caracteres")
        String notasCorazon,

        @Size(max = 255, message = "Las notas de fondo no pueden superar los 255 caracteres")
        String notasFondo
) {
}
