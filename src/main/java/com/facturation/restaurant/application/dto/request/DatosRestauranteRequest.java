package com.facturation.restaurant.application.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record DatosRestauranteRequest(
        @NotBlank(message = "El nombre comercial es obligatorio")
        @Size(max = 100, message = "El nombre comercial no puede superar 100 caracteres")
        String nombreComercial,

        @Size(max = 200, message = "La razón social no puede superar 200 caracteres")
        String razonSocial,

        // Opcional hasta conectar SUNAT, pero si se escribe debe estar completo
        @Pattern(regexp = "|\\d{11}", message = "El RUC debe tener 11 dígitos")
        String ruc,

        @Size(max = 200, message = "La dirección no puede superar 200 caracteres")
        String direccion,

        @Size(max = 20, message = "El teléfono no puede superar 20 caracteres")
        String telefono) {}
