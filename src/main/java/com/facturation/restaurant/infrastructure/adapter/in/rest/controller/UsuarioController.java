package com.facturation.restaurant.infrastructure.adapter.in.rest.controller;

import com.facturation.restaurant.application.dto.request.ActualizarUsuarioRequest;
import com.facturation.restaurant.application.dto.request.CambiarPasswordRequest;
import com.facturation.restaurant.application.dto.request.CrearUsuarioRequest;
import com.facturation.restaurant.application.dto.response.UsuarioResponse;
import com.facturation.restaurant.application.mapper.UsuarioMapper;
import com.facturation.restaurant.domain.model.Usuario;
import com.facturation.restaurant.domain.port.in.GestionUsuarioUseCase;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/usuarios")
@RequiredArgsConstructor
public class UsuarioController {

    private final GestionUsuarioUseCase gestionUsuarioUseCase;
    private final UsuarioMapper usuarioMapper;

    @GetMapping
    public ResponseEntity<List<UsuarioResponse>> listarUsuarios() {
        List<UsuarioResponse> response = gestionUsuarioUseCase.listarUsuarios().stream()
                .map(usuarioMapper::toResponse)
                .toList();
        return ResponseEntity.ok(response);
    }

    @PostMapping
    public ResponseEntity<UsuarioResponse> crearUsuario(@Valid @RequestBody CrearUsuarioRequest request) {
        Usuario creado = gestionUsuarioUseCase.crearUsuario(
                request.username(), request.password(), request.nombre(), request.rol());
        return ResponseEntity.status(HttpStatus.CREATED).body(usuarioMapper.toResponse(creado));
    }

    @PutMapping("/{id}")
    public ResponseEntity<UsuarioResponse> actualizarUsuario(
            @PathVariable UUID id,
            @Valid @RequestBody ActualizarUsuarioRequest request) {
        Usuario actualizado = gestionUsuarioUseCase.actualizarUsuario(id, request.nombre(), request.rol());
        return ResponseEntity.ok(usuarioMapper.toResponse(actualizado));
    }

    @PatchMapping("/{id}/activo")
    public ResponseEntity<UsuarioResponse> cambiarActivo(@PathVariable UUID id, @RequestParam boolean valor) {
        return ResponseEntity.ok(usuarioMapper.toResponse(gestionUsuarioUseCase.cambiarActivo(id, valor)));
    }

    @PutMapping("/{id}/password")
    public ResponseEntity<Void> cambiarPassword(
            @PathVariable UUID id,
            @Valid @RequestBody CambiarPasswordRequest request) {
        gestionUsuarioUseCase.cambiarPassword(id, request.password());
        return ResponseEntity.noContent().build();
    }
}
