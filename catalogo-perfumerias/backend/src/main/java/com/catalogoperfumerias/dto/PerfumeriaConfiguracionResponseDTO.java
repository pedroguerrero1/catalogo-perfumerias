package com.catalogoperfumerias.dto;

import com.catalogoperfumerias.entity.ComportamientoSinStock;

/** Configuración para el panel: los valores tal como están guardados, para editarlos. */
public record PerfumeriaConfiguracionResponseDTO(
        Long id,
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
