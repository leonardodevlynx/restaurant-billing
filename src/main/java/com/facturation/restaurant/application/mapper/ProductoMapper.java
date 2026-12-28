package com.facturation.restaurant.application.mapper;

import com.facturation.restaurant.application.dto.request.CrearProductoRequest;
import com.facturation.restaurant.application.dto.response.ProductoResponse;
import com.facturation.restaurant.domain.model.Categoria;
import com.facturation.restaurant.domain.model.Producto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.UUID;

@Mapper(componentModel = "spring")
public interface ProductoMapper {

    // Request → Domain
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "disponible", ignore = true)
    @Mapping(target = "activo", ignore = true)
    @Mapping(target = "categoria", source = "categoriaId")
    Producto toDomain(CrearProductoRequest request);

    // El servicio completa el nombre y el orden a partir del id
    default Categoria categoriaPorId(UUID id) {
        return new Categoria(id, null, null);
    }

    // Domain → Response
    @Mapping(target = "categoriaId", source = "categoria.id")
    @Mapping(target = "categoria", source = "categoria.nombre")
    ProductoResponse toResponse(Producto producto);
}