package com.catalogoperfumerias.dto;

import org.springframework.data.domain.Sort;

/**
 * Órdenes permitidos en el listado de productos del panel (D-025). Es una lista cerrada:
 * el cliente no puede ordenar por cualquier campo, solo elegir una de estas opciones.
 */
public enum OrdenProducto {

    NOMBRE(Sort.by("nombre")),
    PRECIO_ASC(Sort.by("precio")),
    PRECIO_DESC(Sort.by(Sort.Direction.DESC, "precio")),
    // Los de menos stock primero: para ver qué hay que reponer.
    STOCK_ASC(Sort.by("stock")),
    RECIENTES(Sort.by(Sort.Direction.DESC, "creadoEn"));

    private final Sort sort;

    OrdenProducto(Sort sort) {
        this.sort = sort;
    }

    /**
     * El id como desempate: con valores repetidos (dos productos con el mismo precio) MySQL no garantiza
     * el orden, y un producto podría aparecer en dos páginas o en ninguna.
     */
    public Sort aSort() {
        return sort.and(Sort.by("id"));
    }
}
