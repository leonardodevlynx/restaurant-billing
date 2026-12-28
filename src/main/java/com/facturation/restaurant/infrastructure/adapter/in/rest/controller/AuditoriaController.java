package com.facturation.restaurant.infrastructure.adapter.in.rest.controller;

import com.facturation.restaurant.domain.model.RegistroAuditoria;
import com.facturation.restaurant.domain.port.in.ConsultarAuditoriaUseCase;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/auditoria")
@RequiredArgsConstructor
public class AuditoriaController {

    private final ConsultarAuditoriaUseCase consultarAuditoriaUseCase;

    @GetMapping
    public ResponseEntity<List<RegistroAuditoria>> listarRecientes(
            @RequestParam(defaultValue = "0") @Min(0) int pagina,
            @RequestParam(defaultValue = "50") @Min(1) @Max(100) int tamano) {
        return ResponseEntity.ok(consultarAuditoriaUseCase.listarRecientes(pagina, tamano));
    }
}
