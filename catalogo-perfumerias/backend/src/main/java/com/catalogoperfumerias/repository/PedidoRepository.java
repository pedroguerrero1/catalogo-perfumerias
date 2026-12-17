package com.catalogoperfumerias.repository;

import com.catalogoperfumerias.entity.Pedido;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

// Toda consulta filtra por perfumería (ver MarcaRepository).
public interface PedidoRepository extends JpaRepository<Pedido, Long> {

    // Detalle del panel. Trae los items en el mismo SELECT: el detalle siempre los muestra.
    @EntityGraph(attributePaths = "items")
    Optional<Pedido> findByIdAndPerfumeriaId(Long id, Long perfumeriaId);

    // Página pública del pedido (/{slug}/pedido/{codigo}) y, en la Etapa 13, el webhook.
    // El código es único en toda la tabla, pero se busca igual con la perfumería:
    // un código válido con el slug de otra perfumería responde 404.
    @EntityGraph(attributePaths = "items")
    Optional<Pedido> findByCodigoAndPerfumeriaId(String codigo, Long perfumeriaId);

    // Para que el generador descarte un código que ya existe (cualquier perfumería: la columna es UNIQUE global).
    boolean existsByCodigo(String codigo);
}
