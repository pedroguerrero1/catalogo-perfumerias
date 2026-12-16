package com.catalogoperfumerias.dto;

import com.catalogoperfumerias.entity.Genero;

import java.math.BigDecimal;

/**
 * Filtros opcionales del listado público (D-031). Un campo en null (o un texto vacío) no filtra.
 * Los nombres son los de los parámetros de la URL: ?buscar=sauv&marca=3&genero=HOMBRE&precioMin=1000.
 * Las validaciones se agregan cuando lo reciba el controller (tarea 9.3).
 *
 * @param buscar    texto parcial; se busca en el nombre del producto y en el de la marca
 * @param marca     id de la marca
 * @param categoria id de la categoría
 * @param precioMin precio mínimo, incluido
 * @param precioMax precio máximo, incluido
 */
public record FiltroCatalogoDTO(
        String buscar,
        Long marca,
        Long categoria,
        Genero genero,
        BigDecimal precioMin,
        BigDecimal precioMax
) {

    /** Sin ningún filtro: todos los productos activos de la perfumería. */
    public static FiltroCatalogoDTO vacio() {
        return new FiltroCatalogoDTO(null, null, null, null, null, null);
    }
}
