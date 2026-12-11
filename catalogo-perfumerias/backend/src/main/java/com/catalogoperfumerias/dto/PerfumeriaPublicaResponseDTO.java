package com.catalogoperfumerias.dto;

import com.catalogoperfumerias.entity.ComportamientoSinStock;

/**
 * Datos de la perfumería para el catálogo público. Sin id, activa ni identificadores internos.
 * seoTitulo y seoDescripcion ya vienen con su valor por defecto aplicado (modelo-datos.md).
 */
public record PerfumeriaPublicaResponseDTO(
        String slug,
        String nombre,
        String descripcion,
        String logoUrl,
        String colorPrincipal,
        String whatsapp,
        String instagram,
        String direccion,
        String emailContacto,
        ComportamientoSinStock comportamientoSinStock,
        String seoTitulo,
        String seoDescripcion
) {
}
