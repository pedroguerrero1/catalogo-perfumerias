package com.catalogoperfumerias.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Presentación o concentración: EDP, EDT, Body Splash, Decant... (D-008). */
@Entity
@Table(name = "tipos_producto")
public class TipoProducto extends EntidadBase {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "perfumeria_id", updatable = false)
    private Perfumeria perfumeria;

    private String nombre;

    public Perfumeria getPerfumeria() {
        return perfumeria;
    }

    public void setPerfumeria(Perfumeria perfumeria) {
        this.perfumeria = perfumeria;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }
}
