package com.catalogoperfumerias.repository;

import com.catalogoperfumerias.entity.Producto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

// Toda consulta filtra por perfumería (ver MarcaRepository).
// El listado público con filtros y búsqueda se agrega en la Etapa 9, cuando se defina cómo se arma.
public interface ProductoRepository extends JpaRepository<Producto, Long> {

    // Listado del panel: incluye inactivos (D-009). Paginado porque una perfumería puede tener cientos.
    // EntityGraph: trae marca, categoría y tipo en el mismo SELECT (JOIN). Sin esto, armar la respuesta
    // de cada producto dispararía consultas extra para cada relación (problema N+1).
    @EntityGraph(attributePaths = {"marca", "categoria", "tipoProducto"})
    Page<Producto> findByPerfumeriaId(Long perfumeriaId, Pageable pageable);

    Optional<Producto> findByIdAndPerfumeriaId(Long id, Long perfumeriaId);

    // Para que GeneradorSlug elija un slug libre en la perfumería (D-014).
    boolean existsByPerfumeriaIdAndSlug(Long perfumeriaId, String slug);

    // Eliminar una marca con productos → 409 (D-009). El service ya verificó que la marca es de la perfumería.
    boolean existsByMarcaId(Long marcaId);

    // Ídem para categorías y tipos de producto.
    boolean existsByCategoriaId(Long categoriaId);

    boolean existsByTipoProductoId(Long tipoProductoId);
}
