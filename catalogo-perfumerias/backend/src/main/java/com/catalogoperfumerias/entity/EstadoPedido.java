package com.catalogoperfumerias.entity;

/**
 * Valores permitidos por ck_pedidos_estado. Las transiciones válidas están en docs/modelo-datos.md
 * ("Estados del pedido") y las controla el service, no la base.
 */
public enum EstadoPedido {
    PENDIENTE_PAGO,
    PAGADO,
    REQUIERE_REVISION,
    ENTREGADO,
    VENCIDO,
    CANCELADO,
    REEMBOLSADO
}
