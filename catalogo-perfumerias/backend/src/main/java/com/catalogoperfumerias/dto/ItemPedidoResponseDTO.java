package com.catalogoperfumerias.dto;

import java.math.BigDecimal;

/** Una línea del pedido tal como se cobró: nombre, mililitros y precio son las copias guardadas en el item. */
public record ItemPedidoResponseDTO(
        Long productoId,
        String nombreProducto,
        Integer mililitros,
        BigDecimal precioUnitario,
        Integer cantidad,
        BigDecimal subtotal
) {
}
