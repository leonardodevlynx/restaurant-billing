package com.facturation.restaurant.domain.port.out;

import com.facturation.restaurant.domain.model.DatosRestaurante;

public interface DatosRestauranteRepositoryPort {
    DatosRestaurante obtener();
    DatosRestaurante guardar(DatosRestaurante datos);
}
