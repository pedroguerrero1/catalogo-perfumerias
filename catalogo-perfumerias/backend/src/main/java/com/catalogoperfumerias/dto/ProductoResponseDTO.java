package com.catalogoperfumerias.dto;

import com.catalogoperfumerias.entity.Genero;

import java.math.BigDecimal;

/** Marca, categoría y tipo van con id y nombre: el panel los muestra en la grilla sin pedirlos aparte. */
public record ProductoResponseDTO(
        Long id,
        String nombre,
        String slug,
        MarcaResponseDTO marca,
        CategoriaResponseDTO categoria,
        TipoProductoResponseDTO tipoProducto,
        Genero genero,
        Integer mililitros,
        BigDecimal precio,
        int stock,
        boolean activo,
        String descripcion,
        String notasSalida,
        String notasCorazon,
        String notasFondo,
        String imagenUrl
) {
}
