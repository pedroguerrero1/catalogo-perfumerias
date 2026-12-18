package com.catalogoperfumerias.dto;

import com.catalogoperfumerias.entity.EstadoPedido;
import com.catalogoperfumerias.entity.TipoEntrega;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Detalle del pedido en el panel: a diferencia de PedidoPublicoResponseDTO, con los datos del comprador,
 * que el admin necesita para coordinar la entrega. Solo lo ve el admin de la perfumería del pedido.
 *
 * @param pagos los pagos de Mercado Pago del pedido, del más viejo al más nuevo (vacío si nunca se intentó pagar)
 */
public record PedidoResponseDTO(
        Long id,
        String codigo,
        EstadoPedido estado,
        String compradorNombre,
        String compradorEmail,
        String compradorTelefono,
        TipoEntrega tipoEntrega,
        String direccionEntrega,
        BigDecimal total,
        LocalDateTime creadoEn,
        LocalDateTime venceEn,
        LocalDateTime pagadoEn,
        List<ItemPedidoResponseDTO> items,
        List<PagoResponseDTO> pagos
) {
}
