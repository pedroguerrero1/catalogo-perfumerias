package com.catalogoperfumerias.dto;

import com.catalogoperfumerias.entity.Genero;

import java.math.BigDecimal;

/**
 * Un producto en el catálogo público: el mismo DTO para la grilla y para el detalle.
 * Sin stock exacto, activo ni imagenId (D-031): solo si está disponible. El catálogo nunca
 * recibe un producto inactivo, así que activo siempre valdría true.
 *
 * @param disponible stock mayor a 0. Sin stock se muestra "Sin stock" y no se puede agregar al carrito
 */
public record ProductoPublicoResponseDTO(
        Long id,
        String nombre,
        String slug,
        MarcaResponseDTO marca,
        CategoriaResponseDTO categoria,
        TipoProductoResponseDTO tipoProducto,
        Genero genero,
        Integer mililitros,
        BigDecimal precio,
        boolean disponible,
        String descripcion,
        String notasSalida,
        String notasCorazon,
        String notasFondo,
        String imagenUrl
) {
}
