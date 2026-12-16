package com.catalogoperfumerias.repository;

import com.catalogoperfumerias.entity.Categoria;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

// Toda consulta filtra por perfumería (ver MarcaRepository).
public interface CategoriaRepository extends JpaRepository<Categoria, Long> {

    List<Categoria> findByPerfumeriaIdOrderByNombreAsc(Long perfumeriaId);

    /**
     * Menú del catálogo público: solo las categorías con al menos un producto activo, para que ningún
     * enlace lleve a un listado vacío. EXISTS y no JOIN: una categoría con 50 productos sale una sola vez.
     */
    @Query("""
            SELECT c FROM Categoria c
            WHERE c.perfumeria.id = :perfumeriaId
              AND EXISTS (SELECT 1 FROM Producto p WHERE p.categoria = c AND p.activo = true)
            ORDER BY c.nombre""")
    List<Categoria> buscarConProductosActivos(Long perfumeriaId);

    /**
     * Sitemap (D-034): las categorías con productos activos de todas las perfumerías activas, en una sola
     * consulta. Devuelve solo el id de la perfumería y el slug, no la entidad entera.
     */
    @Query("""
            SELECT c.perfumeria.id AS perfumeriaId, c.slug AS slug FROM Categoria c
            WHERE c.perfumeria.activa = true
              AND EXISTS (SELECT 1 FROM Producto p WHERE p.categoria = c AND p.activo = true)
            ORDER BY c.slug""")
    List<CategoriaParaSitemap> buscarParaSitemap();

    /** Proyección: Spring Data completa los getters con los alias de la consulta. */
    interface CategoriaParaSitemap {
        Long getPerfumeriaId();

        String getSlug();
    }

    Optional<Categoria> findByIdAndPerfumeriaId(Long id, Long perfumeriaId);

    // Página pública de categoría: el slug es único por perfumería, no global (D-014).
    Optional<Categoria> findByPerfumeriaIdAndSlug(Long perfumeriaId, String slug);

    // Nombre repetido en la perfumería → 409 (ver MarcaRepository).
    boolean existsByPerfumeriaIdAndNombre(Long perfumeriaId, String nombre);

    boolean existsByPerfumeriaIdAndNombreAndIdNot(Long perfumeriaId, String nombre, Long id);

    // Para que GeneradorSlug elija un slug libre en la perfumería (D-014).
    boolean existsByPerfumeriaIdAndSlug(Long perfumeriaId, String slug);
}
