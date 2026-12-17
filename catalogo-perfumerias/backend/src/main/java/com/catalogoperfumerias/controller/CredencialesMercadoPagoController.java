package com.catalogoperfumerias.controller;

import com.catalogoperfumerias.dto.CredencialesMercadoPagoRequestDTO;
import com.catalogoperfumerias.dto.CredencialesMercadoPagoResponseDTO;
import com.catalogoperfumerias.security.UsuarioActual;
import com.catalogoperfumerias.service.CredencialesMercadoPagoService;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Credenciales de Mercado Pago de la perfumería del panel (D-018). Igual que la configuración, sin id en la URL:
 * siempre son las de la perfumería del usuario autenticado (D-021, D-024).
 * Ninguna respuesta trae el token ni el secreto: solo si están cargados, el modo y si están activos.
 */
@Tag(name = "Mercado Pago (panel)")
@RestController
@RequestMapping("/api/admin/mercadopago")
public class CredencialesMercadoPagoController {

    private final CredencialesMercadoPagoService credencialesService;

    public CredencialesMercadoPagoController(CredencialesMercadoPagoService credencialesService) {
        this.credencialesService = credencialesService;
    }

    @GetMapping
    public CredencialesMercadoPagoResponseDTO obtener(@AuthenticationPrincipal UsuarioActual usuario) {
        return credencialesService.obtener(usuario.perfumeriaId());
    }

    /** Crea o actualiza. Token o secreto vacíos conservan los guardados; la primera vez son obligatorios. */
    @PutMapping
    @ApiResponse(responseCode = "200", description = "Credenciales guardadas (cifradas)")
    @ApiResponse(responseCode = "400", description = "Falta el token o el secreto la primera vez, o un dato no es válido")
    public CredencialesMercadoPagoResponseDTO guardar(@Valid @RequestBody CredencialesMercadoPagoRequestDTO request,
                                                      @AuthenticationPrincipal UsuarioActual usuario) {
        return credencialesService.guardar(request, usuario.perfumeriaId());
    }
}
