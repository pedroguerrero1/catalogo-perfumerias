package com.catalogoperfumerias.dto;

/**
 * Token del panel. El frontend lo manda en cada petición como "Authorization: Bearer {token}" (D-002).
 * Vence a las 8 h; cuando la API responde 401, el panel vuelve al login.
 */
public record LoginResponseDTO(String token) {

    /** Sin el token: un toString() que termine en un log no tiene que exponerlo. */
    @Override
    public String toString() {
        return "LoginResponseDTO[token=***]";
    }
}
