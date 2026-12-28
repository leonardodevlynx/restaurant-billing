package com.facturation.restaurant.domain.port.in;

import com.facturation.restaurant.domain.model.Categoria;

import java.util.List;
import java.util.UUID;

public interface GestionCategoriaUseCase {
    List<Categoria> listarCategorias();
    Categoria crearCategoria(String nombre);
    Categoria renombrarCategoria(UUID id, String nombre);
    List<Categoria> ordenarCategorias(List<UUID> ids);
    void eliminarCategoria(UUID id);
}
