package com.catalogoperfumerias.dto;

import java.util.List;

/**
 * Lo que el sitemap necesita de una perfumería activa (D-034). Solo slugs: las URLs las arma el frontend,
 * que es el que sabe cómo son sus rutas (/{slug}/categorias/{categoria}, /{slug}/productos/{producto}).
 *
 * @param categorias slugs de las categorías con algún producto activo: ninguna lleva a un listado vacío
 * @param productos  productos activos
 */
public record SitemapPerfumeriaDTO(
        String slug,
        List<String> categorias,
        List<SitemapProductoDTO> productos
) {
}
