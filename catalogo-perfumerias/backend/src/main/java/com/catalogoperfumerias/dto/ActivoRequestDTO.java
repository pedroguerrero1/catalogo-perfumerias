package com.catalogoperfumerias.dto;

import jakarta.validation.constraints.NotNull;

/**
 * Activar u ocultar un producto del catálogo público (D-009). Boolean y no boolean:
 * con el primitivo, un body sin el campo llegaría como false y ocultaría el producto sin querer.
 */
public record ActivoRequestDTO(

        @NotNull(message = "El campo activo es obligatorio")
        Boolean activo
) {
}
