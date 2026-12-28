package com.facturation.restaurant.domain.port.in;

import com.facturation.restaurant.domain.model.Rol;

public interface RegistrarUsuarioUseCase {
    /** Crea el usuario solo si el username está libre; nunca modifica uno existente. */
    boolean registrarSiNoExiste(String username, String password, String nombre, Rol rol);
}
