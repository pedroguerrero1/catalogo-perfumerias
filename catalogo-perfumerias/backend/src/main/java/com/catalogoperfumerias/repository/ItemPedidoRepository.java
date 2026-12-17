package com.catalogoperfumerias.repository;

import com.catalogoperfumerias.entity.ItemPedido;
import org.springframework.data.jpa.repository.JpaRepository;

// Los items se guardan y se leen con su pedido (PedidoRepository). Acá solo lo que se consulta por producto.
public interface ItemPedidoRepository extends JpaRepository<ItemPedido, Long> {

    // Eliminar un producto con pedidos → 409 (D-009): se oculta con activo = false.
    // El service ya verificó que el producto es de la perfumería, igual que con existsByMarcaId.
    boolean existsByProductoId(Long productoId);
}
