package com.catalogoperfumerias.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Un pago de Mercado Pago sobre un pedido, tal como lo informa su API (nunca el body del webhook, D-016).
 * Un pedido puede tener varios: uno rechazado y después uno aprobado, o uno aprobado que después se reembolsa.
 *
 * mp_pago_id es único en toda la tabla: es la base de la idempotencia del webhook. Si el mismo aviso llega dos veces,
 * se actualiza la misma fila en lugar de crear otra.
 */
@Entity
@Table(name = "pagos")
public class Pago extends EntidadBase {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "perfumeria_id", updatable = false)
    private Perfumeria perfumeria;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pedido_id", updatable = false)
    private Pedido pedido;

    // El id del pago en Mercado Pago. Texto aunque hoy sea numérico: es un identificador ajeno, no un número para operar.
    @Column(updatable = false)
    private String mpPagoId;

    @Enumerated(EnumType.STRING)
    private EstadoPago estado;

    // "status_detail" de Mercado Pago (ej.: "cc_rejected_insufficient_amount"): explica un rechazo en el panel.
    private String estadoDetalle;

    // Lo que Mercado Pago dice que se cobró. Se compara con el total del pedido antes de marcarlo pagado.
    private BigDecimal monto;

    // "payment_method_id" de Mercado Pago (ej.: "visa", "account_money").
    private String medioPago;

    private LocalDateTime aprobadoEn;

    public Perfumeria getPerfumeria() {
        return perfumeria;
    }

    public void setPerfumeria(Perfumeria perfumeria) {
        this.perfumeria = perfumeria;
    }

    public Pedido getPedido() {
        return pedido;
    }

    public void setPedido(Pedido pedido) {
        this.pedido = pedido;
    }

    public String getMpPagoId() {
        return mpPagoId;
    }

    public void setMpPagoId(String mpPagoId) {
        this.mpPagoId = mpPagoId;
    }

    public EstadoPago getEstado() {
        return estado;
    }

    public void setEstado(EstadoPago estado) {
        this.estado = estado;
    }

    public String getEstadoDetalle() {
        return estadoDetalle;
    }

    public void setEstadoDetalle(String estadoDetalle) {
        this.estadoDetalle = estadoDetalle;
    }

    public BigDecimal getMonto() {
        return monto;
    }

    public void setMonto(BigDecimal monto) {
        this.monto = monto;
    }

    public String getMedioPago() {
        return medioPago;
    }

    public void setMedioPago(String medioPago) {
        this.medioPago = medioPago;
    }

    public LocalDateTime getAprobadoEn() {
        return aprobadoEn;
    }

    public void setAprobadoEn(LocalDateTime aprobadoEn) {
        this.aprobadoEn = aprobadoEn;
    }
}
