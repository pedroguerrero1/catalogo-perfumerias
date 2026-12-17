package com.catalogoperfumerias.repository;

import com.catalogoperfumerias.entity.CredencialesMercadoPago;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

// Toda consulta filtra por perfumería (ver MarcaRepository). Hay a lo sumo una fila por perfumería (UNIQUE).
public interface CredencialesMercadoPagoRepository extends JpaRepository<CredencialesMercadoPago, Long> {

    // Panel (la perfumería del usuario), catálogo (¿tiene pagos habilitados?) y webhook (la del id en la URL).
    Optional<CredencialesMercadoPago> findByPerfumeriaId(Long perfumeriaId);

    // Catálogo público: ¿la perfumería cobra online? Sin traer la fila con los secretos cifrados.
    boolean existsByPerfumeriaIdAndActivoTrue(Long perfumeriaId);
}
