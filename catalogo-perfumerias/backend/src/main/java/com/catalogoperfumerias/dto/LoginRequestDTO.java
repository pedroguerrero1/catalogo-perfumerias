package com.catalogoperfumerias.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Datos del login del panel (D-002). */
public record LoginRequestDTO(

        @NotBlank(message = "El email es obligatorio")
        @Email(message = "El email no tiene un formato válido")
        @Size(max = 150, message = "El email no puede superar los 150 caracteres")
        String email,

        // Sin reglas de largo mínimo ni de formato: eso se exige al crear la contraseña, no al usarla.
        // El máximo solo evita recibir textos enormes.
        @NotBlank(message = "La contraseña es obligatoria")
        @Size(max = 100, message = "La contraseña no puede superar los 100 caracteres")
        String contrasena
) {

    /** Sin la contraseña: un toString() que termine en un log no tiene que exponerla. */
    @Override
    public String toString() {
        return "LoginRequestDTO[email=" + email + "]";
    }
}
