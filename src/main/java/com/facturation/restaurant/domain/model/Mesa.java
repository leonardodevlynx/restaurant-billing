package com.facturation.restaurant.domain.model;

import java.util.UUID;

public class Mesa {
    private UUID id;
    private Integer numero;
    private Integer capacidad;
    private EstadoMesa estado;
    private String zona;
    private Boolean activa;   // false = retirada del salón

    public Mesa() {}

    public Mesa(UUID id, Integer numero, Integer capacidad, EstadoMesa estado,
                String zona, Boolean activa) {
        this.id = id;
        this.numero = numero;
        this.capacidad = capacidad;
        this.estado = estado;
        this.zona = zona;
        this.activa = activa;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public Integer getNumero() { return numero; }
    public void setNumero(Integer numero) { this.numero = numero; }
    public Integer getCapacidad() { return capacidad; }
    public void setCapacidad(Integer capacidad) { this.capacidad = capacidad; }
    public EstadoMesa getEstado() { return estado; }
    public void setEstado(EstadoMesa estado) { this.estado = estado; }

    public String getZona() { return zona; }
    public void setZona(String zona) { this.zona = zona; }

    public Boolean getActiva() { return activa; }
    public void setActiva(Boolean activa) { this.activa = activa; }
}
