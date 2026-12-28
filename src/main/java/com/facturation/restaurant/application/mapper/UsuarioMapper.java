package com.facturation.restaurant.application.mapper;

import com.facturation.restaurant.application.dto.response.UsuarioResponse;
import com.facturation.restaurant.domain.model.Usuario;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface UsuarioMapper {

    // Domain → Response: el hash de la contraseña nunca sale de la API
    UsuarioResponse toResponse(Usuario usuario);
}
