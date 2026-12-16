package com.catalogoperfumerias.dto;

import com.catalogoperfumerias.entity.Genero;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Filtros opcionales del listado público (D-031). Un campo en null (o un texto vacío) no filtra.
 * Los nombres son los de los parámetros de la URL: ?buscar=sauv&marca=3&genero=HOMBRE&precioMin=1000.
 * Un id de marca o categoría que no existe no es un error: el listado sale vacío, igual que un
 * precioMin mayor que precioMax. Un valor que no se puede convertir (?marca=abc) responde 400.
 *
 * @param buscar    texto parcial; se busca en el nombre del producto y en el de la marca
 * @param marca     id de la marca
 * @param categoria id de la categoría
 * @param precioMin precio mínimo, incluido
 * @param precioMax precio máximo, incluido
 */
public record FiltroCatalogoDTO(
        @Size(max = 100, message = "La búsqueda no puede superar los 100 caracteres")
        String buscar,
        Long marca,
        Long categoria,
        Genero genero,
        @PositiveOrZero(message = "El precio mínimo no puede ser negativo")
        BigDecimal precioMin,
        @PositiveOrZero(message = "El precio máximo no puede ser negativo")
        BigDecimal precioMax
) {

    /** Sin ningún filtro: todos los productos activos de la perfumería. */
    public static FiltroCatalogoDTO vacio() {
        return new FiltroCatalogoDTO(null, null, null, null, null, null);
    }
}
