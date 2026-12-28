package com.facturation.restaurant.domain.port.out;

import com.facturation.restaurant.domain.model.TokenAcceso;
import com.facturation.restaurant.domain.model.Usuario;

public interface GeneradorTokenPort {
    TokenAcceso generar(Usuario usuario);
}
