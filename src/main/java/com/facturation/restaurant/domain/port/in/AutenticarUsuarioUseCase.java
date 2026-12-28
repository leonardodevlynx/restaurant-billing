package com.facturation.restaurant.domain.port.in;

import com.facturation.restaurant.domain.model.Sesion;

public interface AutenticarUsuarioUseCase {
    Sesion autenticar(String username, String password);
}
