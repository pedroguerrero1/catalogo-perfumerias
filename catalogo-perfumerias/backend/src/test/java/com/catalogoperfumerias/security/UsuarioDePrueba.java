package com.catalogoperfumerias.security;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;

/**
 * Simula en MockMvc lo que hace JwtFiltro con un token válido: dejar un UsuarioActual en el SecurityContext.
 * Los tests de controllers lo usan para no generar tokens; JwtFiltroTest prueba el camino con token real.
 * Uso: mockMvc.perform(get("/api/admin/marcas").with(UsuarioDePrueba.admin(1L)))
 */
public final class UsuarioDePrueba {

    public static final Long USUARIO_ID = 10L;

    private UsuarioDePrueba() {
    }

    /** Admin de la perfumería indicada: el caso normal del panel. */
    public static RequestPostProcessor admin(Long perfumeriaId) {
        return conAutoridades(perfumeriaId, List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
    }

    /** Autenticado pero sin ROLE_ADMIN: para probar el 403. */
    public static RequestPostProcessor sinRol(Long perfumeriaId) {
        return conAutoridades(perfumeriaId, List.of());
    }

    private static RequestPostProcessor conAutoridades(Long perfumeriaId, List<GrantedAuthority> autoridades) {
        UsuarioActual usuario = new UsuarioActual(USUARIO_ID, perfumeriaId);
        return authentication(UsernamePasswordAuthenticationToken.authenticated(usuario, null, autoridades));
    }
}
