package com.catalogoperfumerias.security;

import com.catalogoperfumerias.entity.Usuario;
import com.catalogoperfumerias.repository.UsuarioRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

/**
 * Lee el JWT de cada petición y deja el usuario en el SecurityContext (D-002, paso 4).
 *
 * El filtro nunca responde 401 por su cuenta: si el token falta o no sirve, la petición sigue como anónima
 * y decide la regla de la ruta en SecurityConfig (401 en el panel, nada en el catálogo público).
 * Así un token vencido guardado en el navegador no rompe el catálogo público.
 *
 * No es un @Component a propósito: lo crea SecurityConfig. Como bean, Spring Boot lo registraría además
 * como filtro del servidor, fuera de Spring Security.
 */
public class JwtFiltro extends OncePerRequestFilter {

    private static final String PREFIJO = "Bearer ";

    private final JwtService jwtService;
    private final UsuarioRepository usuarioRepository;

    public JwtFiltro(JwtService jwtService, UsuarioRepository usuarioRepository) {
        this.jwtService = jwtService;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain cadena)
            throws ServletException, IOException {
        extraerToken(request)
                .flatMap(jwtService::obtenerUsuarioId)
                .flatMap(usuarioRepository::findById)
                // Se rechaza aunque el token sea válido: es lo que compensa que un JWT no se pueda revocar.
                .filter(Usuario::isActivo)
                .ifPresent(JwtFiltro::autenticar);
        cadena.doFilter(request, response);
    }

    /** El token del header "Authorization: Bearer {token}". El esquema no distingue mayúsculas (RFC 9110). */
    private static Optional<String> extraerToken(HttpServletRequest request) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.regionMatches(true, 0, PREFIJO, 0, PREFIJO.length())) {
            return Optional.empty();
        }
        return Optional.of(header.substring(PREFIJO.length()).strip());
    }

    private static void autenticar(Usuario usuario) {
        // La perfumería y el rol salen de la base, no del token: un cambio en la base vale desde la próxima petición.
        // getPerfumeria().getId() no consulta la base: Hibernate ya conoce el id de la relación.
        UsuarioActual principal = new UsuarioActual(usuario.getId(), usuario.getPerfumeria().getId());
        var autoridades = List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRol().name()));

        SecurityContext contexto = SecurityContextHolder.createEmptyContext();
        contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(principal, null, autoridades));
        SecurityContextHolder.setContext(contexto);
    }
}
