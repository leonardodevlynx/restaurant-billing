package com.facturation.restaurant.application.mapper;

import com.facturation.restaurant.application.dto.response.SesionResponse;
import com.facturation.restaurant.domain.model.Sesion;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface SesionMapper {

    @Mapping(target = "token", source = "token.valor")
    @Mapping(target = "expiraEn", source = "token.expiraEn")
    @Mapping(target = "username", source = "usuario.username")
    @Mapping(target = "nombre", source = "usuario.nombre")
    @Mapping(target = "rol", source = "usuario.rol")
    SesionResponse toResponse(Sesion sesion);
}
