package com.catalogoperfumerias.mapper;

import com.catalogoperfumerias.dto.ItemPedidoResponseDTO;
import com.catalogoperfumerias.dto.PedidoPublicoResponseDTO;
import com.catalogoperfumerias.dto.PedidoResponseDTO;
import com.catalogoperfumerias.dto.PedidoResumenResponseDTO;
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
                pedido.getItems().stream().map(this::aItem).toList());
    }

    /** Una fila del listado del panel. */
    public PedidoResumenResponseDTO aResumen(Pedido pedido) {
        return new PedidoResumenResponseDTO(
                pedido.getId(),
                pedido.getCodigo(),
                pedido.getEstado(),
                pedido.getCompradorNombre(),
                pedido.getTipoEntrega(),
                pedido.getTotal(),
                pedido.getCreadoEn());
    }

    /** Detalle del panel, con los datos del comprador. */
    public PedidoResponseDTO aResponse(Pedido pedido) {
        return new PedidoResponseDTO(
                pedido.getId(),
                pedido.getCodigo(),
                pedido.getEstado(),
                pedido.getCompradorNombre(),
                pedido.getCompradorEmail(),
                pedido.getCompradorTelefono(),
                pedido.getTipoEntrega(),
                pedido.getDireccionEntrega(),
                pedido.getTotal(),
                pedido.getCreadoEn(),
                pedido.getVenceEn(),
                pedido.getPagadoEn(),
                pedido.getItems().stream().map(this::aItem).toList());
    }

    private ItemPedidoResponseDTO aItem(ItemPedido item) {
        return new ItemPedidoResponseDTO(
                item.getProducto().getId(),
                item.getNombreProducto(),
                item.getMililitros(),
                item.getPrecioUnitario(),
                item.getCantidad(),
                item.getSubtotal());
    }
}
