package com.catalogoperfumerias.controller;

import com.catalogoperfumerias.dto.PerfumeriaConfiguracionRequestDTO;
import com.catalogoperfumerias.dto.PerfumeriaConfiguracionResponseDTO;
import com.catalogoperfumerias.security.UsuarioActual;
import com.catalogoperfumerias.service.PerfumeriaService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Configuración de la perfumería del panel. La ruta va en singular y sin id: cada admin tiene una sola
 * perfumería y es siempre la del usuario autenticado (D-021, D-024). Así no hay un id en la URL que
 * alguien pueda cambiar para intentar leer o editar otra.
 * Sin POST ni DELETE: las perfumerías se crean por script en el MVP (D-010).
 */
@Tag(name = "Configuración de la perfumería (panel)")
@RestController
@RequestMapping("/api/admin/perfumeria")
public class PerfumeriaController {

    private final PerfumeriaService perfumeriaService;

    public PerfumeriaController(PerfumeriaService perfumeriaService) {
        this.perfumeriaService = perfumeriaService;
    }

    @GetMapping
    public PerfumeriaConfiguracionResponseDTO obtener(@AuthenticationPrincipal UsuarioActual usuario) {
        return perfumeriaService.obtenerConfiguracion(usuario.perfumeriaId());
    }

    /** PUT: el formulario completo de configuración. Slug, activa y logo no se editan acá. */
    @PutMapping
    public PerfumeriaConfiguracionResponseDTO actualizar(@Valid @RequestBody PerfumeriaConfiguracionRequestDTO request,
                                                         @AuthenticationPrincipal UsuarioActual usuario) {
        return perfumeriaService.actualizarConfiguracion(request, usuario.perfumeriaId());
    }
}
