package com.facturation.restaurant.application.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TasaIgvRequest(
        @NotNull(message = "El porcentaje es obligatorio")
        @DecimalMin(value = "1", message = "El porcentaje debe ser 1 o más")
        @DecimalMax(value = "30", message = "El porcentaje no puede superar 30")
        @Digits(integer = 2, fraction = 2, message = "El porcentaje admite hasta 2 decimales")
        BigDecimal porcentaje,

        @NotNull(message = "La fecha es obligatoria")
        LocalDate vigenteDesde) {}
