package com.facturation.restaurant.application.dto.request;

import com.facturation.restaurant.domain.model.Rol;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CrearUsuarioRequest(
        @NotBlank(message = "El usuario es obligatorio")
        @Pattern(regexp = "\\s*[A-Za-z0-9._-]{3,50}\\s*",
                message = "El usuario debe tener de 3 a 50 letras, números, puntos o guiones")
        String username,

        @NotBlank(message = "La contraseña es obligatoria")
        @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres")
        String password,

        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 100, message = "El nombre no puede superar 100 caracteres")
        String nombre,

        @NotNull(message = "El rol es obligatorio")
        Rol rol) {}
