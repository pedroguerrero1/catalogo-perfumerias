package com.catalogoperfumerias.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Pedido de un comprador sin cuenta (D-016). Los datos del comprador quedan en el pedido.
 * El total lo calcula el service con los precios de la base, nunca con lo que manda el navegador.
 */
@Entity
@Table(name = "pedidos")
public class Pedido extends EntidadBase {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "perfumeria_id", updatable = false)
    private Perfumeria perfumeria;

    // Aleatorio, no secuencial y fijo: es el external_reference en Mercado Pago.
    // La columna es CHAR(10): sin el tipo, Hibernate espera VARCHAR y la validación del esquema falla.
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(updatable = false)
    private String codigo;

    @Enumerated(EnumType.STRING)
    private EstadoPedido estado = EstadoPedido.PENDIENTE_PAGO;

    private String compradorNombre;

    private String compradorEmail;

    private String compradorTelefono;

    @Enumerated(EnumType.STRING)
    private TipoEntrega tipoEntrega;

    // Obligatoria solo con ENVIO: lo valida el service.
    private String direccionEntrega;

    private BigDecimal total;

    // Se completa en la Etapa 13, al crear la preferencia de Checkout Pro.
    private String mpPreferenciaId;

    private LocalDateTime venceEn;

    private LocalDateTime pagadoEn;

    // Los items se guardan junto con el pedido (cascade) y no cambian después.
    // Siempre se agregan con agregarItem, que completa el pedido y la perfumería de cada uno.
    @OneToMany(mappedBy = "pedido", cascade = CascadeType.PERSIST)
    @OrderBy("id")
    private List<ItemPedido> items = new ArrayList<>();

    public void agregarItem(ItemPedido item) {
        item.setPedido(this);
        item.setPerfumeria(perfumeria);
        items.add(item);
    }

    public List<ItemPedido> getItems() {
        return Collections.unmodifiableList(items);
    }

    public Perfumeria getPerfumeria() {
        return perfumeria;
    }

    public void setPerfumeria(Perfumeria perfumeria) {
        this.perfumeria = perfumeria;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public EstadoPedido getEstado() {
        return estado;
    }

    public void setEstado(EstadoPedido estado) {
        this.estado = estado;
    }

    public String getCompradorNombre() {
        return compradorNombre;
    }

    public void setCompradorNombre(String compradorNombre) {
        this.compradorNombre = compradorNombre;
    }

    public String getCompradorEmail() {
        return compradorEmail;
    }

    public void setCompradorEmail(String compradorEmail) {
        this.compradorEmail = compradorEmail;
    }

    public String getCompradorTelefono() {
        return compradorTelefono;
    }

    public void setCompradorTelefono(String compradorTelefono) {
        this.compradorTelefono = compradorTelefono;
    }

    public TipoEntrega getTipoEntrega() {
        return tipoEntrega;
    }

    public void setTipoEntrega(TipoEntrega tipoEntrega) {
        this.tipoEntrega = tipoEntrega;
    }

    public String getDireccionEntrega() {
        return direccionEntrega;
    }

    public void setDireccionEntrega(String direccionEntrega) {
        this.direccionEntrega = direccionEntrega;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public String getMpPreferenciaId() {
        return mpPreferenciaId;
    }

    public void setMpPreferenciaId(String mpPreferenciaId) {
        this.mpPreferenciaId = mpPreferenciaId;
    }

    public LocalDateTime getVenceEn() {
        return venceEn;
    }

    public void setVenceEn(LocalDateTime venceEn) {
        this.venceEn = venceEn;
    }

    public LocalDateTime getPagadoEn() {
        return pagadoEn;
    }

    public void setPagadoEn(LocalDateTime pagadoEn) {
        this.pagadoEn = pagadoEn;
    }
}
