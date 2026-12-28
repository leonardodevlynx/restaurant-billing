package com.facturation.restaurant.domain.port.out;

import com.facturation.restaurant.domain.model.Usuario;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UsuarioRepositoryPort {
    Usuario guardar(Usuario usuario);
    Optional<Usuario> buscarPorId(UUID id);
    List<Usuario> buscarTodos();
    Optional<Usuario> buscarPorUsername(String username);
}
