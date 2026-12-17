package com.catalogoperfumerias.controller;

import com.catalogoperfumerias.dto.PerfumeriaConfiguracionRequestDTO;
import com.catalogoperfumerias.dto.PerfumeriaConfiguracionResponseDTO;
import com.catalogoperfumerias.security.UsuarioActual;
import com.catalogoperfumerias.service.PerfumeriaService;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Configuración de la perfumería del panel. La ruta va en singular y sin id: cada admin tiene una sola
 * perfumería y es siempre la del usuario autenticado (D-021, D-024). Así no hay un id en la URL que
 * alguien pueda cambiar para intentar leer o editar otra.
 * Sin crear ni dar de baja perfumerías: se crean por script en el MVP (D-010). POST y DELETE son solo del logo.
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

    /**
     * Sube o reemplaza el logo (D-003): multipart/form-data con el archivo en la parte "archivo".
     * JPG, PNG o WEBP de hasta 5 MB. Devuelve la configuración con la URL nueva.
     */
    @PostMapping(path = "/logo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ApiResponse(responseCode = "200", description = "Logo guardado. El anterior se borra de Cloudinary")
    @ApiResponse(responseCode = "400", description = "Sin archivo, o no es JPG, PNG ni WEBP")
    @ApiResponse(responseCode = "413", description = "La imagen supera los 5 MB")
    @ApiResponse(responseCode = "502", description = "Cloudinary no pudo guardar la imagen")
    public PerfumeriaConfiguracionResponseDTO cambiarLogo(@RequestPart("archivo") MultipartFile archivo,
                                                          @AuthenticationPrincipal UsuarioActual usuario) {
        return perfumeriaService.cambiarLogo(archivo, usuario.perfumeriaId());
    }

    @DeleteMapping("/logo")
    public PerfumeriaConfiguracionResponseDTO quitarLogo(@AuthenticationPrincipal UsuarioActual usuario) {
        return perfumeriaService.quitarLogo(usuario.perfumeriaId());
    }
}
