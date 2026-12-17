package com.catalogoperfumerias.dto;

/**
 * Datos de la perfumería para el catálogo público. Sin id, activa ni identificadores internos.
 * seoTitulo y seoDescripcion ya vienen con su valor por defecto aplicado (modelo-datos.md).
 * pagosHabilitados: tiene Mercado Pago cargado y activo. Sin eso, el catálogo no muestra los botones de compra (D-036).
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
        String seoTitulo,
        String seoDescripcion,
        boolean pagosHabilitados
) {
}
