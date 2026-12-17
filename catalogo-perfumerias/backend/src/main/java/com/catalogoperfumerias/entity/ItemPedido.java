package com.catalogoperfumerias.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;

/**
 * Una línea del pedido. Nombre, mililitros y precio son copias del producto al momento de comprar:
 * el pedido muestra lo que se cobró aunque después cambien el precio o el nombre.
 * No tiene setters de pedido ni perfumería públicos: los completa Pedido.agregarItem.
 */
@Entity
@Table(name = "items_pedido")
public class ItemPedido extends EntidadBase {

    // Los completa Pedido.agregarItem: el item siempre es de la perfumería de su pedido.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "perfumeria_id", updatable = false)
    private Perfumeria perfumeria;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pedido_id", updatable = false)
    private Pedido pedido;

    // Para saber qué producto descontar al confirmarse el pago (D-017) y para el 409 al eliminarlo.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "producto_id", updatable = false)
    private Producto producto;

    private String nombreProducto;

    // SMALLINT UNSIGNED: Integer, igual que en Producto.
    @JdbcTypeCode(SqlTypes.SMALLINT)
    private Integer mililitros;

    private BigDecimal precioUnitario;

    @JdbcTypeCode(SqlTypes.SMALLINT)
    private Integer cantidad;

    /** precio unitario × cantidad: cuánto suma esta línea al total. */
    public BigDecimal getSubtotal() {
        return precioUnitario.multiply(BigDecimal.valueOf(cantidad));
    }

    public Perfumeria getPerfumeria() {
        return perfumeria;
    }

    void setPerfumeria(Perfumeria perfumeria) {
        this.perfumeria = perfumeria;
    }

    public Pedido getPedido() {
        return pedido;
    }

    void setPedido(Pedido pedido) {
        this.pedido = pedido;
    }

    public Producto getProducto() {
        return producto;
    }

    public void setProducto(Producto producto) {
        this.producto = producto;
    }

    public String getNombreProducto() {
        return nombreProducto;
    }

    public void setNombreProducto(String nombreProducto) {
        this.nombreProducto = nombreProducto;
    }

    public Integer getMililitros() {
        return mililitros;
    }

    public void setMililitros(Integer mililitros) {
        this.mililitros = mililitros;
    }

    public BigDecimal getPrecioUnitario() {
        return precioUnitario;
    }

    public void setPrecioUnitario(BigDecimal precioUnitario) {
        this.precioUnitario = precioUnitario;
    }

    public Integer getCantidad() {
        return cantidad;
    }

    public void setCantidad(Integer cantidad) {
        this.cantidad = cantidad;
    }
}
