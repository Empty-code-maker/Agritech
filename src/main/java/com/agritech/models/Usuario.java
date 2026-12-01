/** Representa los datos de un usuario. */


package com.agritech.models;

import java.time.LocalDateTime;

public class Usuario {

    private int id;
    private String nombreUsuario;
    private String passwordHash;
    private LocalDateTime fechaAlta;

    public Usuario(int id, String nombreUsuario, String passwordHash, LocalDateTime fechaAlta) {
        this.id = id;
        this.nombreUsuario = nombreUsuario;
        this.passwordHash = passwordHash;
        this.fechaAlta = fechaAlta;
    }

    public int getId() {
        return id;
    }

    public String getNombreUsuario() {
        return nombreUsuario;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public LocalDateTime getFechaAlta() {
        return fechaAlta;
    }

    public void setId(int id) {
        this.id = id;
    }

    public void setNombreUsuario(String nombreUsuario) {
        this.nombreUsuario = nombreUsuario;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }
}

