package com.facturation.restaurant.infrastructure.adapter.in.rest.controller;

import com.facturation.restaurant.application.dto.request.LoginRequest;
import com.facturation.restaurant.application.dto.response.SesionResponse;
import com.facturation.restaurant.application.mapper.SesionMapper;
import com.facturation.restaurant.domain.model.Sesion;
import com.facturation.restaurant.domain.port.in.AutenticarUsuarioUseCase;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AutenticarUsuarioUseCase autenticarUsuarioUseCase;
    private final SesionMapper sesionMapper;

    @PostMapping("/login")
    @SecurityRequirements
    public ResponseEntity<SesionResponse> login(@Valid @RequestBody LoginRequest request) {
        Sesion sesion = autenticarUsuarioUseCase.autenticar(request.getUsername(), request.getPassword());
        return ResponseEntity.ok(sesionMapper.toResponse(sesion));
    }
}
