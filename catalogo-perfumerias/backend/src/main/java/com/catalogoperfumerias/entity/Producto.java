package com.catalogoperfumerias.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;

@Entity
@Table(name = "productos")
public class Producto extends EntidadBase {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "perfumeria_id", updatable = false)
    private Perfumeria perfumeria;

    // Marca, categoría y tipo tienen que ser de la misma perfumería:
    // lo valida el service con findByIdAndPerfumeriaId (D-013), no la base.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "marca_id")
    private Marca marca;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categoria_id")
    private Categoria categoria;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tipo_producto_id")
    private TipoProducto tipoProducto;

    private String nombre;

    // Fijo después de crearse (D-014).
    @Column(updatable = false)
    private String slug;

    @Enumerated(EnumType.STRING)
    private Genero genero;

    // La columna es SMALLINT UNSIGNED (0 a 65535). Short no alcanza (llega a 32767),
    // así que se usa Integer y se le indica a Hibernate el tipo real de la columna.
    @JdbcTypeCode(SqlTypes.SMALLINT)
    private Integer mililitros;

    // BigDecimal y no double: el dinero no se redondea (D-015).
    private BigDecimal precio;

    private String descripcion;

    private String notasSalida;

    private String notasCorazon;

    private String notasFondo;

    private String imagenUrl;

    private String imagenId;

    // Cantidad disponible (D-017). "Sin stock" es stock = 0: no se guarda aparte.
    private int stock;

    // false = oculto del catálogo público (D-009).
    private boolean activo = true;

    public Perfumeria getPerfumeria() {
        return perfumeria;
    }

    public void setPerfumeria(Perfumeria perfumeria) {
        this.perfumeria = perfumeria;
    }

    public Marca getMarca() {
        return marca;
    }

    public void setMarca(Marca marca) {
        this.marca = marca;
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public void setCategoria(Categoria categoria) {
        this.categoria = categoria;
    }

    public TipoProducto getTipoProducto() {
        return tipoProducto;
    }

    public void setTipoProducto(TipoProducto tipoProducto) {
        this.tipoProducto = tipoProducto;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public Genero getGenero() {
        return genero;
    }

    public void setGenero(Genero genero) {
        this.genero = genero;
    }

    public Integer getMililitros() {
        return mililitros;
    }

    public void setMililitros(Integer mililitros) {
        this.mililitros = mililitros;
    }

    public BigDecimal getPrecio() {
        return precio;
    }

    public void setPrecio(BigDecimal precio) {
        this.precio = precio;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getNotasSalida() {
        return notasSalida;
    }

    public void setNotasSalida(String notasSalida) {
        this.notasSalida = notasSalida;
    }

    public String getNotasCorazon() {
        return notasCorazon;
    }

    public void setNotasCorazon(String notasCorazon) {
        this.notasCorazon = notasCorazon;
    }

    public String getNotasFondo() {
        return notasFondo;
    }

    public void setNotasFondo(String notasFondo) {
        this.notasFondo = notasFondo;
    }

    public String getImagenUrl() {
        return imagenUrl;
    }

    public void setImagenUrl(String imagenUrl) {
        this.imagenUrl = imagenUrl;
    }

    public String getImagenId() {
        return imagenId;
    }

    public void setImagenId(String imagenId) {
        this.imagenId = imagenId;
    }

    public int getStock() {
        return stock;
    }

    public void setStock(int stock) {
        this.stock = stock;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }
}
