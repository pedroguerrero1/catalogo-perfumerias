package com.catalogoperfumerias.dto;

import com.catalogoperfumerias.entity.EstadoPedido;
import com.catalogoperfumerias.entity.TipoEntrega;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Una fila del listado de pedidos del panel. Los items y los datos de contacto están en el detalle. */
public record PedidoResumenResponseDTO(
        Long id,
        String codigo,
        EstadoPedido estado,
        String compradorNombre,
        TipoEntrega tipoEntrega,
        BigDecimal total,
        LocalDateTime creadoEn
) {
}
