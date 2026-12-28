package com.facturation.restaurant.infrastructure.adapter.out.seguridad;

import com.facturation.restaurant.domain.port.out.CodificadorPasswordPort;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PasswordEncoderAdapter implements CodificadorPasswordPort {

    private final PasswordEncoder passwordEncoder;

    @Override
    public String codificar(String password) {
        return passwordEncoder.encode(password);
    }

    @Override
    public boolean coincide(String password, String hash) {
        return passwordEncoder.matches(password, hash);
    }
}
