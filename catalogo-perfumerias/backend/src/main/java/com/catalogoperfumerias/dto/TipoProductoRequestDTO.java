package com.catalogoperfumerias.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Datos para crear o editar un tipo de producto (EDP, EDT, Decant...). La perfumería sale del usuario (D-021). */
public record TipoProductoRequestDTO(

        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 50, message = "El nombre no puede superar los 50 caracteres")
        String nombre
) {
}
