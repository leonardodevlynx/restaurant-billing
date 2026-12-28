package com.facturation.restaurant.infrastructure.adapter.in.rest.controller;

import com.facturation.restaurant.application.dto.request.DatosRestauranteRequest;
import com.facturation.restaurant.application.dto.request.TasaIgvRequest;
import com.facturation.restaurant.application.mapper.DatosRestauranteMapper;
import com.facturation.restaurant.domain.model.DatosRestaurante;
import com.facturation.restaurant.domain.model.TasaIgv;
import com.facturation.restaurant.domain.port.in.ConfiguracionUseCase;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/configuracion")
@RequiredArgsConstructor
public class ConfiguracionController {

    private final ConfiguracionUseCase configuracionUseCase;
    private final DatosRestauranteMapper datosRestauranteMapper;

    @GetMapping("/restaurante")
    public ResponseEntity<DatosRestaurante> obtenerDatos() {
        return ResponseEntity.ok(configuracionUseCase.obtenerDatos());
    }

    @PutMapping("/restaurante")
    public ResponseEntity<DatosRestaurante> actualizarDatos(@Valid @RequestBody DatosRestauranteRequest request) {
        return ResponseEntity.ok(configuracionUseCase.actualizarDatos(datosRestauranteMapper.toDomain(request)));
    }

    @GetMapping("/igv")
    public ResponseEntity<List<TasaIgv>> listarTasasIgv() {
        return ResponseEntity.ok(configuracionUseCase.listarTasasIgv());
    }

    @PostMapping("/igv")
    public ResponseEntity<TasaIgv> programarTasaIgv(@Valid @RequestBody TasaIgvRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(configuracionUseCase.programarTasaIgv(request.porcentaje(), request.vigenteDesde()));
    }

    @DeleteMapping("/igv/{id}")
    public ResponseEntity<Void> eliminarTasaIgv(@PathVariable UUID id) {
        configuracionUseCase.eliminarTasaIgv(id);
        return ResponseEntity.noContent().build();
    }
}
