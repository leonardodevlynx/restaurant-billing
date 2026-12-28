package com.facturation.restaurant.application.dto.response;

import java.time.Instant;

public class SesionResponse {

    private String token;
    private Instant expiraEn;
    private String username;
    private String nombre;
    private String rol;

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }

    public Instant getExpiraEn() { return expiraEn; }
    public void setExpiraEn(Instant expiraEn) { this.expiraEn = expiraEn; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getRol() { return rol; }
    public void setRol(String rol) { this.rol = rol; }
}
