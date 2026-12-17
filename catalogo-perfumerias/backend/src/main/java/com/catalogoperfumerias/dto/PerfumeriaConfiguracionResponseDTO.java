package com.catalogoperfumerias.dto;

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
        String seoTitulo,
        String seoDescripcion
) {
}
