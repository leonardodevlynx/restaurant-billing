package com.facturation.restaurant.infrastructure.adapter.out.persistence.adapter;

import com.facturation.restaurant.domain.model.Usuario;
import com.facturation.restaurant.domain.port.out.UsuarioRepositoryPort;
import com.facturation.restaurant.infrastructure.adapter.out.persistence.mapper.UsuarioPersistenceMapper;
import com.facturation.restaurant.infrastructure.adapter.out.persistence.repository.UsuarioJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class UsuarioPersistenceAdapter implements UsuarioRepositoryPort {

    private final UsuarioJpaRepository usuarioJpaRepository;
    private final UsuarioPersistenceMapper usuarioPersistenceMapper;

    @Override
    public Usuario guardar(Usuario usuario) {
        return usuarioPersistenceMapper.toDomain(
                usuarioJpaRepository.save(usuarioPersistenceMapper.toEntity(usuario)));
    }

    @Override
    public Optional<Usuario> buscarPorId(UUID id) {
        return usuarioJpaRepository.findById(id).map(usuarioPersistenceMapper::toDomain);
    }

    @Override
    public List<Usuario> buscarTodos() {
        return usuarioJpaRepository.findAllByOrderByNombre().stream()
                .map(usuarioPersistenceMapper::toDomain)
                .toList();
    }

    @Override
    public Optional<Usuario> buscarPorUsername(String username) {
        return usuarioJpaRepository.findByUsername(username)
                .map(usuarioPersistenceMapper::toDomain);
    }
}
