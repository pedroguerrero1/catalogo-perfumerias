package com.catalogoperfumerias.security;

import java.util.Objects;

/**
 * El usuario autenticado de la petición: es el "principal" que guarda el SecurityContext (D-024).
 * Los controllers del panel lo reciben con @AuthenticationPrincipal y le pasan perfumeriaId al service (D-021).
 * Así la perfumería sale siempre del usuario autenticado, nunca de la URL, un header o el body.
 *
 * Lo crea JwtFiltro con los datos del usuario de la base, a partir del id que viene en el token.
 */
public record UsuarioActual(Long usuarioId, Long perfumeriaId) {

    public UsuarioActual {
        // Un usuario sin perfumería rompería el aislamiento: mejor fallar al crearlo que filtrar mal después.
        Objects.requireNonNull(usuarioId, "usuarioId es obligatorio");
        Objects.requireNonNull(perfumeriaId, "perfumeriaId es obligatorio");
    }
}
