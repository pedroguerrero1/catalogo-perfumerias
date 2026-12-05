package com.catalogoperfumerias.repository;

import com.catalogoperfumerias.entity.TipoProducto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

// Toda consulta filtra por perfumería (ver MarcaRepository).
public interface TipoProductoRepository extends JpaRepository<TipoProducto, Long> {

    List<TipoProducto> findByPerfumeriaIdOrderByNombreAsc(Long perfumeriaId);

    Optional<TipoProducto> findByIdAndPerfumeriaId(Long id, Long perfumeriaId);

    // Nombre repetido en la perfumería → 409, sin distinguir mayúsculas ni tildes (ver MarcaRepository).
    boolean existsByPerfumeriaIdAndNombre(Long perfumeriaId, String nombre);

    // Para editar: excluye al propio tipo.
    boolean existsByPerfumeriaIdAndNombreAndIdNot(Long perfumeriaId, String nombre, Long id);
}
