package com.catalogoperfumerias.dto;

import com.catalogoperfumerias.entity.ComportamientoSinStock;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Configuración de la perfumería que edita su admin. Largos y formatos de modelo-datos.md.
 * No trae slug (fijo, D-004), ni activa (las perfumerías se dan de alta por script, D-010), ni logo (Etapa 11).
 * Los patrones aceptan "" para poder vaciar un campo opcional; el mapper lo guarda como null.
 */
public record PerfumeriaConfiguracionRequestDTO(

        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 100, message = "El nombre no puede superar los 100 caracteres")
        String nombre,

        @Size(max = 1000, message = "La descripción no puede superar los 1000 caracteres")
        String descripcion,

        @Pattern(regexp = "^$|^#[0-9A-Fa-f]{6}$", message = "El color tiene que tener el formato #RRGGBB")
        String colorPrincipal,

        // Solo dígitos con código de país (ej. 5491122334455): es lo que espera el enlace wa.me.
        @Pattern(regexp = "^$|^[0-9]{8,15}$", message = "El WhatsApp tiene que tener solo números, con código de país")
        String whatsapp,

        // Solo el usuario: el frontend arma la URL.
        @Pattern(regexp = "^$|^[A-Za-z0-9._]{1,30}$", message = "El Instagram tiene que ser solo el usuario, sin @ ni URL")
        String instagram,

        @Size(max = 255, message = "La dirección no puede superar los 255 caracteres")
        String direccion,

        @Email(message = "El email de contacto no es válido")
        @Size(max = 150, message = "El email de contacto no puede superar los 150 caracteres")
        String emailContacto,

        @NotNull(message = "El comportamiento sin stock es obligatorio")
        ComportamientoSinStock comportamientoSinStock,

        // Largos pensados para Google: ~70 caracteres de título y ~160 de descripción.
        @Size(max = 70, message = "El título SEO no puede superar los 70 caracteres")
        String seoTitulo,

        @Size(max = 160, message = "La descripción SEO no puede superar los 160 caracteres")
        String seoDescripcion
) {
}
