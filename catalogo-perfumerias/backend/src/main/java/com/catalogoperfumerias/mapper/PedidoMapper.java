package com.catalogoperfumerias.mapper;

import com.catalogoperfumerias.dto.ItemPedidoResponseDTO;
import com.catalogoperfumerias.dto.PedidoPublicoResponseDTO;
import com.catalogoperfumerias.entity.ItemPedido;
import com.catalogoperfumerias.entity.Pedido;
import org.springframework.stereotype.Component;

/** Conversión de Pedido a sus DTOs, escrita a mano (D-022). */
@Component
public class PedidoMapper {

    /** Para el comprador: sin sus datos personales (ver PedidoPublicoResponseDTO). */
    public PedidoPublicoResponseDTO aPublico(Pedido pedido) {
        return new PedidoPublicoResponseDTO(
                pedido.getCodigo(),
                pedido.getEstado(),
                pedido.getTipoEntrega(),
                pedido.getTotal(),
                pedido.getCreadoEn(),
                pedido.getVenceEn(),
                pedido.getPagadoEn(),
                pedido.getItems().stream().map(this::aResponse).toList());
    }

    private ItemPedidoResponseDTO aResponse(ItemPedido item) {
        return new ItemPedidoResponseDTO(
                item.getProducto().getId(),
                item.getNombreProducto(),
                item.getMililitros(),
                item.getPrecioUnitario(),
                item.getCantidad(),
                item.getSubtotal());
    }
}
