package com.catalogoperfumerias.dto;

import org.springframework.data.domain.Sort;

/**
 * Órdenes permitidos en el catálogo público (D-025). Es otra lista que la del panel (OrdenProducto):
 * al cliente no le sirve ordenar por stock ni por fecha de alta, y el stock exacto no se expone (D-031).
 */
public enum OrdenProductoPublico {

    NOMBRE(Sort.by("nombre")),
    PRECIO_ASC(Sort.by("precio")),
    PRECIO_DESC(Sort.by(Sort.Direction.DESC, "precio"));

    private final Sort sort;

    OrdenProductoPublico(Sort sort) {
        this.sort = sort;
    }

    /** El id como desempate, por el mismo motivo que en OrdenProducto. */
    public Sort aSort() {
        return sort.and(Sort.by("id"));
    }
}
