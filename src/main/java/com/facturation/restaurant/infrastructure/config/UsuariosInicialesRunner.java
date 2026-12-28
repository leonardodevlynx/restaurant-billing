package com.facturation.restaurant.infrastructure.config;

import com.facturation.restaurant.domain.port.in.RegistrarUsuarioUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** Crea al arrancar los usuarios configurados que aún no existan. */
@Slf4j
@Component
@RequiredArgsConstructor
public class UsuariosInicialesRunner implements ApplicationRunner {

    private final SeguridadProperties propiedades;
    private final RegistrarUsuarioUseCase registrarUsuarioUseCase;

    @Override
    public void run(ApplicationArguments args) {
        for (SeguridadProperties.UsuarioInicial usuario : propiedades.usuariosIniciales()) {
            boolean creado = registrarUsuarioUseCase.registrarSiNoExiste(
                    usuario.username(), usuario.password(), usuario.nombre(), usuario.rol());
            if (creado) {
                log.info("Usuario inicial creado: {} ({})", usuario.username(), usuario.rol());
            }
        }
    }
}
