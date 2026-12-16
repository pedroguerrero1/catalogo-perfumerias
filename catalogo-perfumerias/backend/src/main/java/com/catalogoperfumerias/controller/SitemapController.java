package com.catalogoperfumerias.controller;

import com.catalogoperfumerias.dto.SitemapPerfumeriaDTO;
import com.catalogoperfumerias.service.SitemapService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Datos para el sitemap.xml que arma Next (D-034). Sin login, por la regla /api/publico/** de SecurityConfig:
 * solo expone lo que ya es público (slugs de perfumerías, categorías y productos activos).
 * La ruta fija /api/publico/sitemap le gana a /api/publico/{slug}, así que "sitemap" no puede ser
 * el slug de una perfumería (como "admin", D-004).
 */
@Tag(name = "Catálogo público")
@RestController
public class SitemapController {

    private final SitemapService sitemapService;

    public SitemapController(SitemapService sitemapService) {
        this.sitemapService = sitemapService;
    }

    @GetMapping("/api/publico/sitemap")
    public List<SitemapPerfumeriaDTO> obtener() {
        return sitemapService.obtener();
    }
}
