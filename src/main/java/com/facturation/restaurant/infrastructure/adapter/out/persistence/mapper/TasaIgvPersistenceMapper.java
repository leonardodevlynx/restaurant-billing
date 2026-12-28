package com.facturation.restaurant.infrastructure.adapter.out.persistence.mapper;

import com.facturation.restaurant.domain.model.TasaIgv;
import com.facturation.restaurant.infrastructure.adapter.out.persistence.entity.TasaIgvEntity;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface TasaIgvPersistenceMapper {

    TasaIgv toDomain(TasaIgvEntity entity);

    TasaIgvEntity toEntity(TasaIgv domain);
}
