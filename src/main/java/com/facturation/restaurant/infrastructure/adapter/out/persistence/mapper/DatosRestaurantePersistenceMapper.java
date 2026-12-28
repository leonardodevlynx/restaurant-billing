package com.facturation.restaurant.infrastructure.adapter.out.persistence.mapper;

import com.facturation.restaurant.domain.model.DatosRestaurante;
import com.facturation.restaurant.infrastructure.adapter.out.persistence.entity.DatosRestauranteEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface DatosRestaurantePersistenceMapper {

    DatosRestaurante toDomain(DatosRestauranteEntity entity);

    @Mapping(target = "id", ignore = true)
    DatosRestauranteEntity toEntity(DatosRestaurante domain);
}
