package com.catalogoperfumerias.entity;

import java.util.Map;

/**
 * Valores permitidos por ck_pagos_estado: el estado de un pago en Mercado Pago, traducido (modelo-datos.md, "pagos").
 * Es el estado del pago, no del pedido: un pedido puede tener varios pagos (uno rechazado y después uno aprobado).
 */
public enum EstadoPago {
    PENDIENTE,
    EN_PROCESO,
    APROBADO,
    RECHAZADO,
    CANCELADO,
    REEMBOLSADO,
    CONTRACARGO,
    EN_MEDIACION;

    /**
     * El "status" de la API de pagos de Mercado Pago. "authorized" (autorizado, todavía sin capturar) cuenta como
     * en proceso: Checkout Pro captura en el momento, así que no debería llegar, pero no es un pago aprobado.
     */
    private static final Map<String, EstadoPago> DESDE_MERCADO_PAGO = Map.of(
            "pending", PENDIENTE,
            "in_process", EN_PROCESO,
            "authorized", EN_PROCESO,
            "approved", APROBADO,
            "rejected", RECHAZADO,
            "cancelled", CANCELADO,
            "refunded", REEMBOLSADO,
            "charged_back", CONTRACARGO,
            "in_mediation", EN_MEDIACION);

    /**
     * @throws IllegalArgumentException un status que Mercado Pago no documenta: mejor fallar (y que reintente)
     *                                  que guardar un estado inventado
     */
    public static EstadoPago desdeMercadoPago(String status) {
        EstadoPago estado = status == null ? null : DESDE_MERCADO_PAGO.get(status);
        if (estado == null) {
            throw new IllegalArgumentException("Estado de pago de Mercado Pago desconocido: " + status);
        }
        return estado;
    }
}
