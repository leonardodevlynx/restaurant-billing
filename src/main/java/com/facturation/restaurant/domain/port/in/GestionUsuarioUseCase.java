package com.facturation.restaurant.domain.port.in;

import com.facturation.restaurant.domain.model.Rol;
import com.facturation.restaurant.domain.model.Usuario;

import java.util.List;
import java.util.UUID;

public interface GestionUsuarioUseCase {
    List<Usuario> listarUsuarios();
    Usuario crearUsuario(String username, String password, String nombre, Rol rol);
    Usuario actualizarUsuario(UUID id, String nombre, Rol rol);
    Usuario cambiarActivo(UUID id, boolean activo);
    void cambiarPassword(UUID id, String password);
}
