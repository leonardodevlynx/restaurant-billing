package com.facturation.restaurant.application.dto.response;

import java.util.UUID;

public record UsuarioResponse(UUID id, String username, String nombre, String rol, Boolean activo) {}
