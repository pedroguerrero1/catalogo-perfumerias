package com.catalogoperfumerias.dto;

import com.catalogoperfumerias.entity.EstadoPedido;
import jakarta.validation.constraints.NotNull;

/** Cambio de estado desde el panel. Qué cambios se permiten lo decide EstadoPedido.admiteCambioDelAdminA. */
public record EstadoPedidoRequestDTO(

        @NotNull(message = "El estado es obligatorio")
        EstadoPedido estado
) {
}
