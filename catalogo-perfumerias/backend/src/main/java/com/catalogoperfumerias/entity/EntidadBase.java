package com.catalogoperfumerias.entity;

import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * Columnas que tienen todas las tablas (D-015): id autoincremental y fechas de auditoría.
 * No es una tabla: cada entidad hereda estos campos en su propia tabla.
 */
@MappedSuperclass
public abstract class EntidadBase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Hibernate completa las fechas al insertar y al actualizar, así la entidad
    // las tiene en memoria sin volver a leer la fila. Los DEFAULT de la base
    // quedan para los scripts SQL (datos de demo, migración del cliente).
    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime creadoEn;

    @UpdateTimestamp
    private LocalDateTime actualizadoEn;

    public Long getId() {
        return id;
    }

    public LocalDateTime getCreadoEn() {
        return creadoEn;
    }

    public LocalDateTime getActualizadoEn() {
        return actualizadoEn;
    }
}
