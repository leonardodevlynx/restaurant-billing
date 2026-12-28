package com.facturation.restaurant.infrastructure.adapter.out.persistence.adapter;

import com.facturation.restaurant.domain.model.DatosRestaurante;
import com.facturation.restaurant.domain.port.out.DatosRestauranteRepositoryPort;
import com.facturation.restaurant.infrastructure.adapter.out.persistence.entity.DatosRestauranteEntity;
import com.facturation.restaurant.infrastructure.adapter.out.persistence.mapper.DatosRestaurantePersistenceMapper;
import com.facturation.restaurant.infrastructure.adapter.out.persistence.repository.DatosRestauranteJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DatosRestaurantePersistenceAdapter implements DatosRestauranteRepositoryPort {

    private final DatosRestauranteJpaRepository datosRestauranteJpaRepository;
    private final DatosRestaurantePersistenceMapper datosRestaurantePersistenceMapper;

    @Override
    public DatosRestaurante obtener() {
        // La fila la crea la migración V4, así que siempre existe
        return datosRestaurantePersistenceMapper.toDomain(
                datosRestauranteJpaRepository.findById(DatosRestauranteEntity.ID_UNICO).orElseThrow());
    }

    @Override
    public DatosRestaurante guardar(DatosRestaurante datos) {
        return datosRestaurantePersistenceMapper.toDomain(
                datosRestauranteJpaRepository.save(datosRestaurantePersistenceMapper.toEntity(datos)));
    }
}
