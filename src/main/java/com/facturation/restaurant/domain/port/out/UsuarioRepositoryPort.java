package com.facturation.restaurant.domain.port.out;

import com.facturation.restaurant.domain.model.Usuario;

import java.util.Optional;

public interface UsuarioRepositoryPort {
    Usuario guardar(Usuario usuario);
    Optional<Usuario> buscarPorUsername(String username);
}
