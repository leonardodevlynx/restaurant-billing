package com.facturation.restaurant.domain.model;

import java.time.Instant;

public record TokenAcceso(String valor, Instant expiraEn) {}
