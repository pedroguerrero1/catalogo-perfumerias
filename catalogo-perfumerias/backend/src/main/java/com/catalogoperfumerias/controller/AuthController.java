package com.catalogoperfumerias.controller;

import com.catalogoperfumerias.dto.LoginRequestDTO;
import com.catalogoperfumerias.dto.LoginResponseDTO;
import com.catalogoperfumerias.service.AuthService;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Login del panel (D-002). Ruta abierta en SecurityConfig: es la puerta para conseguir el token. */
@Tag(name = "Autenticación")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    @ApiResponse(responseCode = "200", description = "Login correcto: devuelve el JWT")
    @ApiResponse(responseCode = "401", description = "Email o contraseña incorrectos, o usuario desactivado (D-027)")
    public LoginResponseDTO login(@Valid @RequestBody LoginRequestDTO request) {
        return authService.login(request);
    }
}
