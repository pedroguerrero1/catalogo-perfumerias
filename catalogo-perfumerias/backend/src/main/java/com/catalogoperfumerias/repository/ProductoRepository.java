package com.catalogoperfumerias.repository;

import com.catalogoperfumerias.entity.Producto;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

// Toda consulta filtra por perfumería (ver MarcaRepository).
// JpaSpecificationExecutor: los listados arman su WHERE según los filtros que lleguen (D-031).
public interface ProductoRepository extends JpaRepository<Producto, Long>, JpaSpecificationExecutor<Producto> {

    // Listados del panel y público: las condiciones salen de ProductoSpecifications (panel y catalogoPublico).
    // Se redeclara solo para sumar el EntityGraph: trae marca, categoría y tipo en el mismo SELECT (JOIN).
    // Sin esto, armar la respuesta de cada producto dispararía consultas extra para cada relación (problema N+1).
    @Override
    @EntityGraph(attributePaths = {"marca", "categoria", "tipoProducto"})
    Page<Producto> findAll(Specification<Producto> specification, Pageable pageable);

    Optional<Producto> findByIdAndPerfumeriaId(Long id, Long perfumeriaId);

    // Detalle público: /{perfumeria}/productos/{slug}. Un producto inactivo se trata como inexistente (D-009).
    @EntityGraph(attributePaths = {"marca", "categoria", "tipoProducto"})
    Optional<Producto> findByPerfumeriaIdAndSlugAndActivoTrue(Long perfumeriaId, String slug);

    // Productos de un pedido nuevo (D-013): solo los activos de la perfumería del slug, en una sola consulta.
    // Un id de otra perfumería o de un producto oculto no vuelve, y el service responde 404.
    List<Producto> findByIdInAndPerfumeriaIdAndActivoTrue(Collection<Long> ids, Long perfumeriaId);

    /**
     * Pago aprobado (D-017): los productos del pedido, bloqueados con SELECT ... FOR UPDATE hasta que termine la
     * transacción, para verificar el stock de todos antes de descontar. Sin filtrar por activo: un producto que se
     * ocultó después del pedido igual se vendió. Ordenados por id: dos pagos con los mismos productos los bloquean
     * en el mismo orden y no se traban entre sí (deadlock).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Producto p WHERE p.id IN :ids AND p.perfumeria.id = :perfumeriaId ORDER BY p.id")
    List<Producto> bloquearParaDescontar(Collection<Long> ids, Long perfumeriaId);

    /**
     * Descuenta stock solo si alcanza: la condición es una segunda barrera contra el stock negativo, además del
     * control con los productos bloqueados (modelo-datos.md, paso 3.5).
     *
     * @return 1 si descontó, 0 si no alcanzaba
     */
    @Modifying
    @Query("UPDATE Producto p SET p.stock = p.stock - :cantidad WHERE p.id = :id AND p.stock >= :cantidad")
    int descontarStock(Long id, int cantidad);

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
