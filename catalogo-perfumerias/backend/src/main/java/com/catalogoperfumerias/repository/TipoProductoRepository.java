package com.catalogoperfumerias.repository;

import com.catalogoperfumerias.entity.TipoProducto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

// Toda consulta filtra por perfumería (ver MarcaRepository).
public interface TipoProductoRepository extends JpaRepository<TipoProducto, Long> {

    List<TipoProducto> findByPerfumeriaIdOrderByNombreAsc(Long perfumeriaId);

    Optional<TipoProducto> findByIdAndPerfumeriaId(Long id, Long perfumeriaId);
}
