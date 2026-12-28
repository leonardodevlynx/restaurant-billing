package com.facturation.restaurant.infrastructure.adapter.in.rest.controller;

import com.facturation.restaurant.application.dto.request.CategoriaRequest;
import com.facturation.restaurant.application.dto.request.OrdenCategoriasRequest;
import com.facturation.restaurant.domain.model.Categoria;
import com.facturation.restaurant.domain.port.in.GestionCategoriaUseCase;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/categorias")
@RequiredArgsConstructor
public class CategoriaController {

    private final GestionCategoriaUseCase gestionCategoriaUseCase;

    @GetMapping
    public ResponseEntity<List<Categoria>> listarCategorias() {
        return ResponseEntity.ok(gestionCategoriaUseCase.listarCategorias());
    }

    @PostMapping
    public ResponseEntity<Categoria> crearCategoria(@Valid @RequestBody CategoriaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(gestionCategoriaUseCase.crearCategoria(request.nombre()));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Categoria> renombrarCategoria(
            @PathVariable UUID id,
            @Valid @RequestBody CategoriaRequest request) {
        return ResponseEntity.ok(gestionCategoriaUseCase.renombrarCategoria(id, request.nombre()));
    }

    @PutMapping("/orden")
    public ResponseEntity<List<Categoria>> ordenarCategorias(@Valid @RequestBody OrdenCategoriasRequest request) {
        return ResponseEntity.ok(gestionCategoriaUseCase.ordenarCategorias(request.ids()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarCategoria(@PathVariable UUID id) {
        gestionCategoriaUseCase.eliminarCategoria(id);
        return ResponseEntity.noContent().build();
    }
}
