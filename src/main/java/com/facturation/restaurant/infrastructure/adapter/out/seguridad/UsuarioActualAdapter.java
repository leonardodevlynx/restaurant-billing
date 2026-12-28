package com.facturation.restaurant.infrastructure.adapter.out.seguridad;

import com.facturation.restaurant.domain.port.out.UsuarioActualPort;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class UsuarioActualAdapter implements UsuarioActualPort {

    private static final String SIN_SESION = "sistema";   // tareas de arranque, sin nadie conectado

    @Override
    public String username() {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        return autenticacion == null ? SIN_SESION : autenticacion.getName();
    }
}
