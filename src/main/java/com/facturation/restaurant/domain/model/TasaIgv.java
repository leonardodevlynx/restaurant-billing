package com.facturation.restaurant.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Tasa de IGV que rige desde una fecha hasta que empieza la siguiente. */
public record TasaIgv(UUID id, BigDecimal porcentaje, LocalDate vigenteDesde) {}
