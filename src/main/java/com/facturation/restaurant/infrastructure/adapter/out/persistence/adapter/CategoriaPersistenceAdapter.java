package com.facturation.restaurant.infrastructure.adapter.out.persistence.adapter;

import com.facturation.restaurant.domain.model.Categoria;
import com.facturation.restaurant.domain.port.out.CategoriaRepositoryPort;
import com.facturation.restaurant.infrastructure.adapter.out.persistence.mapper.CategoriaPersistenceMapper;
import com.facturation.restaurant.infrastructure.adapter.out.persistence.repository.CategoriaJpaRepository;
import com.facturation.restaurant.infrastructure.adapter.out.persistence.repository.ProductoJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class CategoriaPersistenceAdapter implements CategoriaRepositoryPort {

    private final CategoriaJpaRepository categoriaJpaRepository;
    private final ProductoJpaRepository productoJpaRepository;
    private final CategoriaPersistenceMapper categoriaPersistenceMapper;

    @Override
    public Categoria guardar(Categoria categoria) {
        return categoriaPersistenceMapper.toDomain(
                categoriaJpaRepository.save(categoriaPersistenceMapper.toEntity(categoria)));
    }

    @Override
    public Optional<Categoria> buscarPorId(UUID id) {
        return categoriaJpaRepository.findById(id).map(categoriaPersistenceMapper::toDomain);
    }

    @Override
    public Optional<Categoria> buscarPorNombre(String nombre) {
        return categoriaJpaRepository.findByNombreIgnoreCase(nombre).map(categoriaPersistenceMapper::toDomain);
    }

    @Override
    public List<Categoria> buscarTodas() {
        return categoriaJpaRepository.findAllByOrderByOrden().stream()
                .map(categoriaPersistenceMapper::toDomain)
                .toList();
    }

    @Override
    public boolean tieneProductos(UUID id) {
        return productoJpaRepository.existsByCategoriaId(id);
    }

    @Override
    public void eliminarPorId(UUID id) {
        categoriaJpaRepository.deleteById(id);
    }
}
