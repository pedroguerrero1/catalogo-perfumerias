package com.catalogoperfumerias.repository;

import com.catalogoperfumerias.entity.Marca;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

// Toda consulta filtra por perfumería. findById (heredado) no se usa en los services:
// devolvería marcas de cualquier perfumería.
public interface MarcaRepository extends JpaRepository<Marca, Long> {

    List<Marca> findByPerfumeriaIdOrderByNombreAsc(Long perfumeriaId);

    // Vacío si la marca no existe o es de otra perfumería: el service responde 404 en los dos casos (D-013).
    Optional<Marca> findByIdAndPerfumeriaId(Long id, Long perfumeriaId);
}
