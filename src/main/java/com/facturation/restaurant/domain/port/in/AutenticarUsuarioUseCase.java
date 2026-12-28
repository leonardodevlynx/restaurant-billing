package com.facturation.restaurant.domain.port.in;

import com.facturation.restaurant.domain.model.Sesion;

public interface AutenticarUsuarioUseCase {
    Sesion autenticar(String username, String password);

    /** Falso si el usuario se desactivó o cambió de rol después de recibir su token. */
    boolean sesionVigente(String username, String rol);
}
