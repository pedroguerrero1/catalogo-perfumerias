package com.catalogoperfumerias.entity;

/**
 * Valores permitidos por ck_pedidos_estado. El diagrama completo está en docs/modelo-datos.md ("Estados del pedido").
 */
public enum EstadoPedido {
    PENDIENTE_PAGO,
    PAGADO,
    REQUIERE_REVISION,
    ENTREGADO,
    VENCIDO,
    CANCELADO,
    REEMBOLSADO;

    /**
     * Los cambios que el admin puede hacer desde el panel. Las demás transiciones son del sistema: el vencimiento
     * (VencimientoPedidosTarea) y el webhook de Mercado Pago (Etapa 13: PAGADO, REQUIERE_REVISION y REEMBOLSADO).
     * El admin nunca marca pagado un pedido pendiente: el pago lo confirma solo el webhook (CLAUDE.md).
     */
    public boolean admiteCambioDelAdminA(EstadoPedido destino) {
        return switch (this) {
            // Un pedido sin pagar que el comprador ya no quiere.
            case PENDIENTE_PAGO -> destino == CANCELADO;
            case PAGADO -> destino == ENTREGADO;
            // El pago se aprobó pero faltó stock o el monto no coincidía, y el admin lo resolvió (consiguió el producto).
            // Si en cambio devuelve el dinero, lo hace en Mercado Pago y el webhook pasa el pedido a REEMBOLSADO.
            case REQUIERE_REVISION -> destino == PAGADO;
            case ENTREGADO, VENCIDO, CANCELADO, REEMBOLSADO -> false;
        };
    }
}
