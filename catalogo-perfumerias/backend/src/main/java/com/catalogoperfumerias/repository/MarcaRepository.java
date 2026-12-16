package com.catalogoperfumerias.repository;

import com.catalogoperfumerias.entity.Marca;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

// Toda consulta filtra por perfumería. findById (heredado) no se usa en los services:
// devolvería marcas de cualquier perfumería.
public interface MarcaRepository extends JpaRepository<Marca, Long> {

    List<Marca> findByPerfumeriaIdOrderByNombreAsc(Long perfumeriaId);

    // Opciones del filtro de marca en el catálogo público: igual que en CategoriaRepository,
    // solo las que tienen algún producto activo.
    @Query("""
            SELECT m FROM Marca m
            WHERE m.perfumeria.id = :perfumeriaId
              AND EXISTS (SELECT 1 FROM Producto p WHERE p.marca = m AND p.activo = true)
            ORDER BY m.nombre""")
    List<Marca> buscarConProductosActivos(Long perfumeriaId);

    // Vacío si la marca no existe o es de otra perfumería: el service responde 404 en los dos casos (D-013).
    Optional<Marca> findByIdAndPerfumeriaId(Long id, Long perfumeriaId);

    // Nombre repetido en la perfumería → 409. La collation ai_ci hace que "Dior" y "dior" cuenten como iguales (D-015).
    boolean existsByPerfumeriaIdAndNombre(Long perfumeriaId, String nombre);

    // Para editar: excluye a la propia marca.
    boolean existsByPerfumeriaIdAndNombreAndIdNot(Long perfumeriaId, String nombre, Long id);
}
