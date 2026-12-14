package com.catalogoperfumerias.service;

import com.catalogoperfumerias.dto.LoginRequestDTO;
import com.catalogoperfumerias.dto.LoginResponseDTO;
import com.catalogoperfumerias.entity.Usuario;
import com.catalogoperfumerias.exception.CredencialesInvalidasException;
import com.catalogoperfumerias.repository.UsuarioRepository;
import com.catalogoperfumerias.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

/**
 * Login del panel (D-002, D-027): verifica email y contraseña contra el hash BCrypt y devuelve un JWT.
 * Usa PasswordEncoder directamente, sin AuthenticationManager: es la misma comparación, sin las piezas
 * de configuración que Spring necesita para un login con formulario o sesión.
 */
@Service
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    // Hash de una contraseña al azar que nadie conoce. Si el email no existe, igual se compara contra este
    // hash: BCrypt tarda lo mismo y el tiempo de respuesta no delata qué emails están registrados.
    private final String hashDeRelleno;

    public AuthService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.hashDeRelleno = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    @Transactional(readOnly = true)
    public LoginResponseDTO login(LoginRequestDTO request) {
        // La collation ai_ci ya ignora mayúsculas (D-015); strip saca espacios pegados al copiar el email.
        Optional<Usuario> usuario = usuarioRepository.findByEmail(request.email().strip());

        // Siempre se ejecuta matches, aunque el usuario no exista (ver hashDeRelleno).
        String hash = usuario.map(Usuario::getPasswordHash).orElse(hashDeRelleno);
        boolean contrasenaCorrecta = passwordEncoder.matches(request.contrasena(), hash);

        // Los tres casos de error responden igual (D-027). El desactivado se chequea después de la
        // contraseña: así tampoco se puede averiguar qué cuentas están desactivadas.
        if (usuario.isEmpty() || !contrasenaCorrecta || !usuario.get().isActivo()) {
            throw new CredencialesInvalidasException();
        }
        return new LoginResponseDTO(jwtService.generarToken(usuario.get().getId()));
    }
}
