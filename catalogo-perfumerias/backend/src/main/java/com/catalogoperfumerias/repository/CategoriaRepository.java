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
}
