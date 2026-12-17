package com.catalogoperfumerias.repository;

import com.catalogoperfumerias.dto.FiltroCatalogoDTO;
import com.catalogoperfumerias.entity.Genero;
import com.catalogoperfumerias.entity.Producto;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Condiciones de los listados de productos (D-031). Cada método es un WHERE chico;
 * catalogoPublico() y panel() juntan los que correspondan según los filtros que llegaron.
 */
public final class ProductoSpecifications {

    /**
     * Carácter de escape del LIKE. No se usa la barra invertida: en MySQL también escapa dentro
     * de los textos SQL, y "ESCAPE '\'" termina en un error de sintaxis.
     */
    static final char ESCAPE = '!';

    private ProductoSpecifications() {
    }

    /**
     * Lo que ve un cliente en el catálogo de una perfumería: solo sus productos activos (D-009),
     * más los filtros que haya pedido. La perfumería va siempre, no depende del filtro.
     */
    public static Specification<Producto> catalogoPublico(Long perfumeriaId, FiltroCatalogoDTO filtro) {
        List<Specification<Producto>> condiciones = new ArrayList<>();
        condiciones.add(dePerfumeria(perfumeriaId));
        condiciones.add(activos());
        if (filtro.buscar() != null && !filtro.buscar().isBlank()) {
            condiciones.add(nombreOMarcaContiene(filtro.buscar()));
        }
        if (filtro.marca() != null) {
            condiciones.add(deMarca(filtro.marca()));
        }
        if (filtro.categoria() != null) {
            condiciones.add(deCategoria(filtro.categoria()));
        }
        if (filtro.genero() != null) {
            condiciones.add(deGenero(filtro.genero()));
        }
        if (filtro.precioMin() != null) {
            condiciones.add(precioDesde(filtro.precioMin()));
        }
        if (filtro.precioMax() != null) {
            condiciones.add(precioHasta(filtro.precioMax()));
        }
        return Specification.allOf(condiciones);
    }

    /**
     * Listado del panel: todos los productos de la perfumería, también los inactivos (D-009), para que el admin
     * pueda volver a activarlos. La búsqueda es la misma que la del catálogo: nombre o marca, sin tildes ni mayúsculas.
     */
    public static Specification<Producto> panel(Long perfumeriaId, String buscar) {
        Specification<Producto> condiciones = dePerfumeria(perfumeriaId);
        if (buscar != null && !buscar.isBlank()) {
            condiciones = condiciones.and(nombreOMarcaContiene(buscar));
        }
        return condiciones;
    }

    static Specification<Producto> dePerfumeria(Long perfumeriaId) {
        return (root, query, cb) -> cb.equal(root.get("perfumeria").get("id"), perfumeriaId);
    }

    static Specification<Producto> activos() {
        return (root, query, cb) -> cb.isTrue(root.get("activo"));
    }

    /**
     * Texto parcial en el nombre del producto o de la marca: "sauv" encuentra "Sauvage" y "DIOR"
     * encuentra los productos de la marca Dior. No se pasa nada a minúsculas ni se sacan tildes:
     * lo resuelve la collation utf8mb4_0900_ai_ci de las columnas (D-015).
     */
    static Specification<Producto> nombreOMarcaContiene(String texto) {
        String patron = "%" + escaparLike(texto.trim()) + "%";
        return (root, query, cb) -> cb.or(
                cb.like(root.get("nombre"), patron, ESCAPE),
                cb.like(root.get("marca").get("nombre"), patron, ESCAPE));
    }

    static Specification<Producto> deMarca(Long marcaId) {
        return (root, query, cb) -> cb.equal(root.get("marca").get("id"), marcaId);
    }

    static Specification<Producto> deCategoria(Long categoriaId) {
        return (root, query, cb) -> cb.equal(root.get("categoria").get("id"), categoriaId);
    }

    static Specification<Producto> deGenero(Genero genero) {
        return (root, query, cb) -> cb.equal(root.get("genero"), genero);
    }

    static Specification<Producto> precioDesde(BigDecimal minimo) {
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("precio"), minimo);
    }

    static Specification<Producto> precioHasta(BigDecimal maximo) {
        return (root, query, cb) -> cb.lessThanOrEqualTo(root.get("precio"), maximo);
    }

    /**
     * % y _ son comodines del LIKE: sin escaparlos, buscar "%" traería todo el catálogo.
     * Primero se escapa el propio carácter de escape, para que "!" se busque como texto.
     */
    static String escaparLike(String texto) {
        return texto.replace(String.valueOf(ESCAPE), "" + ESCAPE + ESCAPE)
                .replace("%", ESCAPE + "%")
                .replace("_", ESCAPE + "_");
    }
}
