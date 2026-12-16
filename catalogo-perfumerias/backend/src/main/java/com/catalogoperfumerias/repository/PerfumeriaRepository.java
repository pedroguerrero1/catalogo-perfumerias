package com.catalogoperfumerias.repository;

import com.catalogoperfumerias.entity.Perfumeria;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PerfumeriaRepository extends JpaRepository<Perfumeria, Long> {

    // Catálogo público (D-004): la perfumería sale del slug de la URL.
    // Una perfumería inactiva se trata igual que una inexistente (404).
    Optional<Perfumeria> findBySlugAndActivaTrue(String slug);

    // Sitemap (D-034): todas las perfumerías publicadas.
    List<Perfumeria> findByActivaTrueOrderBySlugAsc();
}
