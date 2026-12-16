package com.catalogoperfumerias.controller;

import com.catalogoperfumerias.dto.CategoriaResponseDTO;
import com.catalogoperfumerias.dto.MarcaResponseDTO;
import com.catalogoperfumerias.service.CatalogoPublicoService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Categorías y marcas del catálogo público (D-004): menú, opciones de filtro y página de categoría.
 * Sin login, por la regla /api/publico/** de SecurityConfig. Sin paginar: una perfumería tiene
 * decenas de categorías y marcas, no miles.
 */
@Tag(name = "Catálogo público")
@RestController
@RequestMapping("/api/publico/{slug}")
public class CatalogoPublicoController {

    private final CatalogoPublicoService catalogoPublicoService;

    public CatalogoPublicoController(CatalogoPublicoService catalogoPublicoService) {
        this.catalogoPublicoService = catalogoPublicoService;
    }

    /** Las que tienen algún producto activo, ordenadas por nombre. */
    @GetMapping("/categorias")
    public List<CategoriaResponseDTO> listarCategorias(@PathVariable String slug) {
        return catalogoPublicoService.listarCategorias(slug);
    }

    @GetMapping("/categorias/{categoria}")
    public CategoriaResponseDTO obtenerCategoria(@PathVariable String slug, @PathVariable String categoria) {
        return catalogoPublicoService.obtenerCategoria(slug, categoria);
    }

    /** Las que tienen algún producto activo, ordenadas por nombre. */
    @GetMapping("/marcas")
    public List<MarcaResponseDTO> listarMarcas(@PathVariable String slug) {
        return catalogoPublicoService.listarMarcas(slug);
    }
}
