package com.facturation.restaurant.application.mapper;

import com.facturation.restaurant.application.dto.request.DatosRestauranteRequest;
import com.facturation.restaurant.domain.model.DatosRestaurante;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface DatosRestauranteMapper {

    // Request → Domain
    DatosRestaurante toDomain(DatosRestauranteRequest request);
}
