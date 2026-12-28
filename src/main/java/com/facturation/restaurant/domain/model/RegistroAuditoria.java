package com.facturation.restaurant.domain.model;

import java.time.LocalDateTime;
import java.util.UUID;

public record RegistroAuditoria(UUID id, LocalDateTime fecha, String username,
                                AccionAuditoria accion, String detalle) {}
