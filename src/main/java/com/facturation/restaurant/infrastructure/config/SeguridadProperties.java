package com.facturation.restaurant.infrastructure.config;

import com.facturation.restaurant.domain.model.Rol;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.List;

@Validated
@ConfigurationProperties("seguridad")
public record SeguridadProperties(
        @Valid @NotNull Jwt jwt,
        @Valid @DefaultValue List<UsuarioInicial> usuariosIniciales) {

    public record Jwt(String secreto, @DefaultValue("8h") Duration duracion) {}

    public record UsuarioInicial(
            @NotBlank String username,
            @NotBlank String password,
            @NotBlank String nombre,
            @NotNull Rol rol) {}
}
