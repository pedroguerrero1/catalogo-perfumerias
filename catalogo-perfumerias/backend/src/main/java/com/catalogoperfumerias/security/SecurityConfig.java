package com.catalogoperfumerias.security;

import com.catalogoperfumerias.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.servlet.HandlerExceptionResolver;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;

/**
 * Reglas de acceso por ruta (D-002, D-024).
 *
 * - /api/publico/** y /api/auth/login: abiertos (catálogo público y login).
 * - /v3/api-docs/** y /swagger-ui/**: abiertos; springdoc solo los sirve con el perfil dev (D-026).
 * - /api/admin/**: exige ROLE_ADMIN.
 * - Cualquier otra ruta: exige estar autenticado. Una ruta nueva queda cerrada hasta que se abra a propósito.
 *
 * Quién es el usuario lo decide JwtFiltro, que corre antes de estas reglas y lee el token de cada petición.
 */
@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain filtroDeSeguridad(HttpSecurity http,
                                          AuthenticationEntryPoint entradaNoAutenticada,
                                          AccessDeniedHandler accesoDenegado,
                                          JwtService jwtService,
                                          UsuarioRepository usuarioRepository) throws Exception {
        http
                // Sin estado: el usuario viaja en el JWT de cada petición, no en una sesión del servidor.
                .sessionManagement(sesion -> sesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // CSRF ataca credenciales que el navegador manda solo (cookies). El JWT va en un header
                // que el frontend agrega a mano, así que CSRF no aplica (D-002).
                .csrf(AbstractHttpConfigurer::disable)
                // Ni formulario de login ni Basic: el login es POST /api/auth/login con JWT (Etapa 7).
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                // Usa el bean corsConfigurationSource. Va dentro de Spring Security para que el preflight
                // (OPTIONS sin token) se responda antes de las reglas de acceso, en lugar de terminar en 401.
                .cors(Customizer.withDefaults())
                .authorizeHttpRequests(rutas -> rutas
                        .requestMatchers("/api/publico/**").permitAll()
                        .requestMatchers("/api/auth/login").permitAll()
                        // Swagger (D-026): abierto para poder verlo sin token. Fuera del perfil dev springdoc
                        // está apagado y estas rutas responden 404: no hay nada que abrir.
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                // Antes del filtro de login con formulario de Spring (desactivado): es el lugar estándar para
                // los filtros que autentican. Cuando llegan las reglas de arriba, el usuario ya está cargado.
                .addFilterBefore(new JwtFiltro(jwtService, usuarioRepository),
                        UsernamePasswordAuthenticationFilter.class)
                .exceptionHandling(errores -> errores
                        .authenticationEntryPoint(entradaNoAutenticada)
                        .accessDeniedHandler(accesoDenegado));
        return http.build();
    }

    /**
     * CORS: qué sitios pueden llamar a la API desde el navegador. Solo lo necesita el panel, que corre en el
     * navegador con su propio dominio; el catálogo público llama a la API desde el servidor de Next, sin CORS.
     *
     * Los orígenes vienen de CORS_ORIGENES (separados por coma). Sin la variable no se acepta ninguno:
     * falla cerrado, nunca abierto. Son orígenes exactos, sin comodines.
     */
    @Bean
    CorsConfigurationSource corsConfigurationSource(@Value("${cors.origenes-permitidos:}") String origenes) {
        CorsConfiguration configuracion = new CorsConfiguration();
        configuracion.setAllowedOrigins(Arrays.stream(origenes.split(","))
                .map(String::strip)
                .filter(origen -> !origen.isEmpty())
                .toList());
        configuracion.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE"));
        configuracion.setAllowedHeaders(List.of(HttpHeaders.AUTHORIZATION, HttpHeaders.CONTENT_TYPE));
        // El navegador solo deja leer al JavaScript los headers expuestos: Location es la URL de un alta (201).
        configuracion.setExposedHeaders(List.of(HttpHeaders.LOCATION));
        // Sin credenciales: el token viaja en un header que agrega el frontend, no en una cookie (D-002).
        configuracion.setAllowCredentials(false);
        // El navegador guarda la respuesta del preflight una hora en lugar de repetirlo en cada petición.
        configuracion.setMaxAge(Duration.ofHours(1));

        UrlBasedCorsConfigurationSource fuente = new UrlBasedCorsConfigurationSource();
        fuente.registerCorsConfiguration("/api/**", configuracion);
        return fuente;
    }

    /**
     * BCrypt para las contraseñas (D-002). Costo 10, el valor por defecto: el mismo de los hashes de la demo.
     * No se usa el DelegatingPasswordEncoder de Spring porque exige el prefijo {bcrypt} en cada hash
     * guardado, y acá todos los hashes son BCrypt.
     */
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * Sin autenticar → 401. Spring Security corta la petición en un filtro, antes de llegar al controller,
     * así que el @RestControllerAdvice no la ve. Se la pasamos al resolver de Spring MVC, que sí lo usa:
     * el formato del error queda definido en un solo lugar (ManejadorGlobalErrores, D-023).
     */
    @Bean
    AuthenticationEntryPoint entradaNoAutenticada(
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolver) {
        return (request, response, ex) -> {
            // RFC 6750: un 401 indica con qué esquema autenticarse.
            response.setHeader("WWW-Authenticate", "Bearer");
            resolver.resolveException(request, response, null, ex);
        };
    }

    /** Autenticado pero sin el rol necesario → 403, con el mismo formato. */
    @Bean
    AccessDeniedHandler accesoDenegado(@Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolver) {
        return (request, response, ex) -> resolver.resolveException(request, response, null, ex);
    }
}
