package com.catalogoperfumerias.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "perfumerias")
public class Perfumeria extends EntidadBase {

    // Fijo después de crearse: es parte de todas las URLs públicas (D-004, D-014).
    @Column(updatable = false)
    private String slug;

    private String nombre;

    private String descripcion;

    private String logoUrl;

    private String logoId;

    // La columna es CHAR(7): sin esto Hibernate espera VARCHAR y la validación del esquema falla.
    @JdbcTypeCode(SqlTypes.CHAR)
    private String colorPrincipal;

    private String whatsapp;

    private String instagram;

    private String direccion;

    private String emailContacto;

    // Se guarda el nombre del valor (VARCHAR + CHECK, D-015), no su posición.
    @Enumerated(EnumType.STRING)
    private ComportamientoSinStock comportamientoSinStock = ComportamientoSinStock.DESHABILITAR_BOTON;

    private String seoTitulo;

    private String seoDescripcion;

    private boolean activa = true;

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getLogoUrl() {
        return logoUrl;
    }

    public void setLogoUrl(String logoUrl) {
        this.logoUrl = logoUrl;
    }

    public String getLogoId() {
        return logoId;
    }

    public void setLogoId(String logoId) {
        this.logoId = logoId;
    }

    public String getColorPrincipal() {
        return colorPrincipal;
    }

    public void setColorPrincipal(String colorPrincipal) {
        this.colorPrincipal = colorPrincipal;
    }

    public String getWhatsapp() {
        return whatsapp;
    }

    public void setWhatsapp(String whatsapp) {
        this.whatsapp = whatsapp;
    }

    public String getInstagram() {
        return instagram;
    }

    public void setInstagram(String instagram) {
        this.instagram = instagram;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }

    public String getEmailContacto() {
        return emailContacto;
    }

    public void setEmailContacto(String emailContacto) {
        this.emailContacto = emailContacto;
    }

    public ComportamientoSinStock getComportamientoSinStock() {
        return comportamientoSinStock;
    }

    public void setComportamientoSinStock(ComportamientoSinStock comportamientoSinStock) {
        this.comportamientoSinStock = comportamientoSinStock;
    }

    public String getSeoTitulo() {
        return seoTitulo;
    }

    public void setSeoTitulo(String seoTitulo) {
        this.seoTitulo = seoTitulo;
    }

    public String getSeoDescripcion() {
        return seoDescripcion;
    }

    public void setSeoDescripcion(String seoDescripcion) {
        this.seoDescripcion = seoDescripcion;
    }

    public boolean isActiva() {
        return activa;
    }

    public void setActiva(boolean activa) {
        this.activa = activa;
    }
}
