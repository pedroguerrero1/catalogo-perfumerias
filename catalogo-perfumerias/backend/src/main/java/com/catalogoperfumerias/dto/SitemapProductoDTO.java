package com.catalogoperfumerias.dto;

import java.time.LocalDate;

/**
 * Un producto activo en el sitemap.
 *
 * @param actualizado día de la última modificación (precio, stock, textos): el lastmod del sitemap.
 *                    Fecha sin hora: el formato del sitemap exige zona horaria si lleva hora, y el día alcanza.
 */
public record SitemapProductoDTO(String slug, LocalDate actualizado) {
}
