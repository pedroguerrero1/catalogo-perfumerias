package com.catalogoperfumerias.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Datos para crear o editar una marca. La perfumería no viaja en el body: sale del usuario (D-021). */
public record MarcaRequestDTO(

        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 80, message = "El nombre no puede superar los 80 caracteres")
        String nombre
) {
}
