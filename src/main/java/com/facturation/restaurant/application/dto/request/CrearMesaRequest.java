package com.facturation.restaurant.application.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class CrearMesaRequest {

    @NotNull(message = "El número de mesa es obligatorio")
    @Min(value = 1, message = "El número de mesa debe ser mayor a 0")
    @Max(value = 50, message = "El número de mesa no puede superar 50")
    private Integer numero;

    @NotNull(message = "La capacidad es obligatoria")
    @Min(value = 1, message = "La capacidad debe ser mayor a 0")
    @Max(value = 20, message = "La capacidad no puede superar 20 personas")
    private Integer capacidad;

    @NotBlank(message = "La zona es obligatoria")
    @Size(max = 50, message = "La zona no puede superar 50 caracteres")
    private String zona;

    public Integer getNumero() { return numero; }
    public void setNumero(Integer numero) { this.numero = numero; }
    public Integer getCapacidad() { return capacidad; }
    public void setCapacidad(Integer capacidad) { this.capacidad = capacidad; }

    public String getZona() { return zona; }
    public void setZona(String zona) { this.zona = zona; }
}
