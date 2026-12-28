package com.facturation.restaurant.domain.model;

import java.util.UUID;

/** Sección de la carta. El orden define en qué posición la ve el mozo. */
public record Categoria(UUID id, String nombre, Integer orden) {}
