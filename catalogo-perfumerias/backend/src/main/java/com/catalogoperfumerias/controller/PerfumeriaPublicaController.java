package com.catalogoperfumerias.controller;

import com.catalogoperfumerias.dto.PerfumeriaPublicaResponseDTO;
import com.catalogoperfumerias.service.PerfumeriaService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Datos públicos de una perfumería para el catálogo (D-004): nombre, contacto, colores y SEO.
 * Abierto sin login por la regla /api/publico/** de SecurityConfig.
 * Va separado del controller del panel: otra ruta, otro DTO y otras reglas de seguridad.
 * El listado y el detalle de productos públicos (Etapa 9) van a colgar de /api/publico/{slug}/...
 */
@Tag(name = "Catálogo público")
@RestController
@RequestMapping("/api/publico/{slug}")
public class PerfumeriaPublicaController {

    private final PerfumeriaService perfumeriaService;

    public PerfumeriaPublicaController(PerfumeriaService perfumeriaService) {
        this.perfumeriaService = perfumeriaService;
    }

    /** Inexistente o inactiva → el mismo 404, para no revelar qué slugs existen. */
    @GetMapping
    public PerfumeriaPublicaResponseDTO obtener(@PathVariable String slug) {
        return perfumeriaService.obtenerPublica(slug);
    }
}
