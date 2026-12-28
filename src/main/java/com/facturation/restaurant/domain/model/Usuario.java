package com.facturation.restaurant.domain.model;

import java.util.Locale;
import java.util.UUID;

public class Usuario {

    private UUID id;
    private String username;
    private String passwordHash;
    private String nombre;
    private Rol rol;
    private Boolean activo;

    public Usuario() {}

    public Usuario(UUID id, String username, String passwordHash, String nombre, Rol rol, Boolean activo) {
        this.id = id;
        this.username = username;
        this.passwordHash = passwordHash;
        this.nombre = nombre;
        this.rol = rol;
        this.activo = activo;
    }

    /** Los celulares ponen mayúscula inicial: "Ana" y "ana" son el mismo usuario. */
    public static String normalizarUsername(String username) {
        return username.trim().toLowerCase(Locale.ROOT);
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public Rol getRol() { return rol; }
    public void setRol(Rol rol) { this.rol = rol; }

    public Boolean getActivo() { return activo; }
    public void setActivo(Boolean activo) { this.activo = activo; }
}
