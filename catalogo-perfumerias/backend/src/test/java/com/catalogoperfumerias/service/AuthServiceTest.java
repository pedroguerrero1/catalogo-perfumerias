package com.catalogoperfumerias.service;

import com.catalogoperfumerias.dto.LoginRequestDTO;
import com.catalogoperfumerias.entity.Usuario;
import com.catalogoperfumerias.exception.CredencialesInvalidasException;
import com.catalogoperfumerias.repository.UsuarioRepository;
import com.catalogoperfumerias.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

/**
 * BCrypt real (no un mock): lo que se prueba es justamente la comparación contra el hash.
 * Costo 4 en lugar de 10 para que los tests sean rápidos; el algoritmo es el mismo.
 */
class AuthServiceTest {

    private static final String EMAIL = "admin@lumiere.test";
    private static final String CONTRASENA = "demo1234";
    private static final Long USUARIO_ID = 7L;
    // Se calcula una vez y fuera del spy: llamar al spy dentro de un given(...) confunde a Mockito.
    private static final String HASH = new BCryptPasswordEncoder(4).encode(CONTRASENA);

    private final PasswordEncoder passwordEncoder = spy(new BCryptPasswordEncoder(4));
    private final UsuarioRepository usuarioRepository = mock(UsuarioRepository.class);
    private final JwtService jwtService = mock(JwtService.class);

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(usuarioRepository, passwordEncoder, jwtService);
        given(jwtService.generarToken(USUARIO_ID)).willReturn("token-de-prueba");
    }

    private Usuario usuario(boolean activo) {
        Usuario usuario = new Usuario();
        ReflectionTestUtils.setField(usuario, "id", USUARIO_ID);
        usuario.setEmail(EMAIL);
        usuario.setPasswordHash(HASH);
        usuario.setActivo(activo);
        return usuario;
    }

    @Nested
    class LoginCorrecto {

        @Test
        void devuelveUnTokenConElIdDelUsuario() {
            given(usuarioRepository.findByEmail(EMAIL)).willReturn(Optional.of(usuario(true)));

            assertThat(authService.login(new LoginRequestDTO(EMAIL, CONTRASENA)).token())
                    .isEqualTo("token-de-prueba");
            verify(jwtService).generarToken(USUARIO_ID);
        }

        @Test
        void ignoraLosEspaciosAlrededorDelEmail() {
            given(usuarioRepository.findByEmail(EMAIL)).willReturn(Optional.of(usuario(true)));

            assertThat(authService.login(new LoginRequestDTO("  " + EMAIL + " ", CONTRASENA)).token())
                    .isEqualTo("token-de-prueba");
        }
    }

    @Nested
    class LoginFallido {

        @Test
        void contrasenaIncorrecta() {
            given(usuarioRepository.findByEmail(EMAIL)).willReturn(Optional.of(usuario(true)));

            assertThatThrownBy(() -> authService.login(new LoginRequestDTO(EMAIL, "otra-contrasena")))
                    .isInstanceOf(CredencialesInvalidasException.class);
            verify(jwtService, never()).generarToken(anyLong());
        }

        @Test
        void laContrasenaDistingueMayusculas() {
            given(usuarioRepository.findByEmail(EMAIL)).willReturn(Optional.of(usuario(true)));

            assertThatThrownBy(() -> authService.login(new LoginRequestDTO(EMAIL, "DEMO1234")))
                    .isInstanceOf(CredencialesInvalidasException.class);
        }

        @Test
        void emailInexistenteIgualComparaContraUnHashParaTardarLoMismo() {
            given(usuarioRepository.findByEmail("nadie@test.com")).willReturn(Optional.empty());

            assertThatThrownBy(() -> authService.login(new LoginRequestDTO("nadie@test.com", CONTRASENA)))
                    .isInstanceOf(CredencialesInvalidasException.class);
            // Si no se llamara a matches, el login de un email inexistente respondería mucho más rápido.
            verify(passwordEncoder).matches(eq(CONTRASENA), anyString());
            verify(jwtService, never()).generarToken(anyLong());
        }

        @Test
        void usuarioDesactivadoAunqueLaContrasenaSeaCorrecta() {
            given(usuarioRepository.findByEmail(EMAIL)).willReturn(Optional.of(usuario(false)));

            assertThatThrownBy(() -> authService.login(new LoginRequestDTO(EMAIL, CONTRASENA)))
                    .isInstanceOf(CredencialesInvalidasException.class);
            verify(jwtService, never()).generarToken(anyLong());
        }

        @Test
        void losTresCasosDevuelvenElMismoMensaje() {
            given(usuarioRepository.findByEmail(EMAIL)).willReturn(Optional.of(usuario(false)));
            given(usuarioRepository.findByEmail("nadie@test.com")).willReturn(Optional.empty());

            String desactivado = mensajeDeError(new LoginRequestDTO(EMAIL, CONTRASENA));
            String inexistente = mensajeDeError(new LoginRequestDTO("nadie@test.com", CONTRASENA));
            given(usuarioRepository.findByEmail(EMAIL)).willReturn(Optional.of(usuario(true)));
            String contrasenaMala = mensajeDeError(new LoginRequestDTO(EMAIL, "otra"));

            assertThat(desactivado).isEqualTo(inexistente).isEqualTo(contrasenaMala);
        }

        private String mensajeDeError(LoginRequestDTO request) {
            try {
                authService.login(request);
                throw new AssertionError("Se esperaba CredencialesInvalidasException");
            } catch (CredencialesInvalidasException e) {
                return e.getMessage();
            }
        }
    }
}
