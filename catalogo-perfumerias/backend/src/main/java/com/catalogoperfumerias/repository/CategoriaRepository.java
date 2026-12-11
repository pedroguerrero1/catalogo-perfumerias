package com.catalogoperfumerias.repository;

import com.catalogoperfumerias.entity.Categoria;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

// Toda consulta filtra por perfumería (ver MarcaRepository).
public interface CategoriaRepository extends JpaRepository<Categoria, Long> {

    List<Categoria> findByPerfumeriaIdOrderByNombreAsc(Long perfumeriaId);

    Optional<Categoria> findByIdAndPerfumeriaId(Long id, Long perfumeriaId);

    // Página pública de categoría: el slug es único por perfumería, no global (D-014).
    Optional<Categoria> findByPerfumeriaIdAndSlug(Long perfumeriaId, String slug);

    // Nombre repetido en la perfumería → 409 (ver MarcaRepository).
    boolean existsByPerfumeriaIdAndNombre(Long perfumeriaId, String nombre);

    boolean existsByPerfumeriaIdAndNombreAndIdNot(Long perfumeriaId, String nombre, Long id);

    // Para que GeneradorSlug elija un slug libre en la perfumería (D-014).
    boolean existsByPerfumeriaIdAndSlug(Long perfumeriaId, String slug);
}
