package com.facturation.restaurant.domain.port.out;

import com.facturation.restaurant.domain.model.Categoria;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CategoriaRepositoryPort {
    Categoria guardar(Categoria categoria);
    Optional<Categoria> buscarPorId(UUID id);
    Optional<Categoria> buscarPorNombre(String nombre);
    List<Categoria> buscarTodas();
    boolean tieneProductos(UUID id);
    void eliminarPorId(UUID id);
}
