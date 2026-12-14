package com.catalogoperfumerias.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Datos para crear o editar una categoría. No trae slug: lo genera el backend al crear (D-014).
 * La perfumería no viaja en el body: sale del usuario (D-021).
 */
public record CategoriaRequestDTO(

        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 80, message = "El nombre no puede superar los 80 caracteres")
        String nombre,

        // Opcional: es la meta description de la página pública de la categoría.
        @Size(max = 500, message = "La descripción no puede superar los 500 caracteres")
        String descripcion
) {
}
