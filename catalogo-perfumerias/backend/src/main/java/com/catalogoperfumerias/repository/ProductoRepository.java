package com.catalogoperfumerias.repository;

import com.catalogoperfumerias.entity.Producto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

// Toda consulta filtra por perfumería (ver MarcaRepository).
// JpaSpecificationExecutor: el listado público arma su WHERE según los filtros que lleguen (D-031).
public interface ProductoRepository extends JpaRepository<Producto, Long>, JpaSpecificationExecutor<Producto> {

    // Listado del panel: incluye inactivos (D-009). Paginado porque una perfumería puede tener cientos.
    // EntityGraph: trae marca, categoría y tipo en el mismo SELECT (JOIN). Sin esto, armar la respuesta
    // de cada producto dispararía consultas extra para cada relación (problema N+1).
    @EntityGraph(attributePaths = {"marca", "categoria", "tipoProducto"})
    Page<Producto> findByPerfumeriaId(Long perfumeriaId, Pageable pageable);

    // Listado público: las condiciones (perfumería, activos y filtros) salen de ProductoSpecifications.catalogoPublico.
    // Se redeclara solo para sumar el EntityGraph, por el mismo N+1 que el listado del panel.
    @Override
    @EntityGraph(attributePaths = {"marca", "categoria", "tipoProducto"})
    Page<Producto> findAll(Specification<Producto> specification, Pageable pageable);

    Optional<Producto> findByIdAndPerfumeriaId(Long id, Long perfumeriaId);

    // Detalle público: /{perfumeria}/productos/{slug}. Un producto inactivo se trata como inexistente (D-009).
    @EntityGraph(attributePaths = {"marca", "categoria", "tipoProducto"})
    Optional<Producto> findByPerfumeriaIdAndSlugAndActivoTrue(Long perfumeriaId, String slug);

    /**
     * Sitemap (D-034): los productos activos de todas las perfumerías activas, en una sola consulta.
     * Solo lo que va en el XML: perfumería, slug y fecha de actualización.
     */
    @Query("""
            SELECT p.perfumeria.id AS perfumeriaId, p.slug AS slug, p.actualizadoEn AS actualizadoEn
            FROM Producto p
            WHERE p.activo = true AND p.perfumeria.activa = true
            ORDER BY p.slug""")
    List<ProductoParaSitemap> buscarParaSitemap();

    /** Proyección: Spring Data completa los getters con los alias de la consulta. */
    interface ProductoParaSitemap {
        Long getPerfumeriaId();

        String getSlug();

        LocalDateTime getActualizadoEn();
    }

    // Para que GeneradorSlug elija un slug libre en la perfumería (D-014).
    boolean existsByPerfumeriaIdAndSlug(Long perfumeriaId, String slug);

    // Eliminar una marca con productos → 409 (D-009). El service ya verificó que la marca es de la perfumería.
    boolean existsByMarcaId(Long marcaId);

    // Ídem para categorías y tipos de producto.
    boolean existsByCategoriaId(Long categoriaId);

    boolean existsByTipoProductoId(Long tipoProductoId);
}
