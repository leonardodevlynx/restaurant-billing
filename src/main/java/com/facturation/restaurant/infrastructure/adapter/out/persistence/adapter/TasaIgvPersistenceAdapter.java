package com.facturation.restaurant.infrastructure.adapter.out.persistence.adapter;

import com.facturation.restaurant.domain.model.TasaIgv;
import com.facturation.restaurant.domain.port.out.TasaIgvRepositoryPort;
import com.facturation.restaurant.infrastructure.adapter.out.persistence.mapper.TasaIgvPersistenceMapper;
import com.facturation.restaurant.infrastructure.adapter.out.persistence.repository.TasaIgvJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class TasaIgvPersistenceAdapter implements TasaIgvRepositoryPort {

    private final TasaIgvJpaRepository tasaIgvJpaRepository;
    private final TasaIgvPersistenceMapper tasaIgvPersistenceMapper;

    @Override
    public TasaIgv guardar(TasaIgv tasa) {
        return tasaIgvPersistenceMapper.toDomain(
                tasaIgvJpaRepository.save(tasaIgvPersistenceMapper.toEntity(tasa)));
    }

    @Override
    public Optional<TasaIgv> buscarPorId(UUID id) {
        return tasaIgvJpaRepository.findById(id).map(tasaIgvPersistenceMapper::toDomain);
    }

    @Override
    public Optional<TasaIgv> buscarPorFechaInicio(LocalDate vigenteDesde) {
        return tasaIgvJpaRepository.findByVigenteDesde(vigenteDesde).map(tasaIgvPersistenceMapper::toDomain);
    }

    @Override
    public Optional<TasaIgv> buscarVigente(LocalDate fecha) {
        return tasaIgvJpaRepository.findFirstByVigenteDesdeLessThanEqualOrderByVigenteDesdeDesc(fecha)
                .map(tasaIgvPersistenceMapper::toDomain);
    }

    @Override
    public List<TasaIgv> buscarTodas() {
        return tasaIgvJpaRepository.findAllByOrderByVigenteDesdeDesc().stream()
                .map(tasaIgvPersistenceMapper::toDomain)
                .toList();
    }

    @Override
    public void eliminarPorId(UUID id) {
        tasaIgvJpaRepository.deleteById(id);
    }
}
