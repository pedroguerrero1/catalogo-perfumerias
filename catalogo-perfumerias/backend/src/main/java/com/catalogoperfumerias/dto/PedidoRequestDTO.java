package com.catalogoperfumerias.dto;

import com.catalogoperfumerias.entity.TipoEntrega;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Confirmación del carrito en el catálogo público: datos del comprador (sin cuenta, D-016) y los items.
 * No trae perfumería (sale del slug de la URL), ni precios, ni total: los calcula el backend.
 * Dirección obligatoria con ENVIO y productos sin repetir los valida el service: dependen de más de un campo.
 */
public record PedidoRequestDTO(

        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 100, message = "El nombre no puede superar los 100 caracteres")
        String compradorNombre,

        @NotBlank(message = "El email es obligatorio")
        @Email(message = "El email no es válido")
        @Size(max = 150, message = "El email no puede superar los 150 caracteres")
        String compradorEmail,

        // Mismo formato que el WhatsApp de la perfumería: lo usa "Coordinar entrega por WhatsApp".
        @NotBlank(message = "El teléfono es obligatorio")
        @Pattern(regexp = "^[0-9]{8,15}$", message = "El teléfono tiene que tener solo números, con código de área")
        String compradorTelefono,

        @NotNull(message = "Elegí retiro o envío")
        TipoEntrega tipoEntrega,

        @Size(max = 255, message = "La dirección no puede superar los 255 caracteres")
        String direccionEntrega,

        @NotEmpty(message = "El carrito está vacío")
        @Size(max = 30, message = "El carrito no puede tener más de 30 productos distintos")
        List<@Valid @NotNull ItemPedidoRequestDTO> items
) {
}
