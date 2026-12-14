package com.catalogoperfumerias.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "usuarios")
public class Usuario extends EntidadBase {

    // Un usuario nunca cambia de perfumería: updatable = false lo garantiza también en JPA.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "perfumeria_id", updatable = false)
    private Perfumeria perfumeria;

    private String email;

    // Hash BCrypt, nunca la contraseña en texto plano.
    private String passwordHash;

    private String nombre;

    @Enumerated(EnumType.STRING)
    private Rol rol = Rol.ADMIN;

    private boolean activo = true;

    public Perfumeria getPerfumeria() {
        return perfumeria;
    }

    public void setPerfumeria(Perfumeria perfumeria) {
        this.perfumeria = perfumeria;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public Rol getRol() {
        return rol;
    }

    public void setRol(Rol rol) {
        this.rol = rol;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }
}
