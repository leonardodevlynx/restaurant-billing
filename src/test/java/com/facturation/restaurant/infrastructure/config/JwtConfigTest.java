package com.facturation.restaurant.infrastructure.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.security.oauth2.jwt.JwtDecoder;

import static org.assertj.core.api.Assertions.assertThat;

class JwtConfigTest {

    private final ApplicationContextRunner contexto = new ApplicationContextRunner()
            .withUserConfiguration(JwtConfig.class);

    @Test
    void deberia_impedir_el_arranque_cuando_el_secreto_es_corto() {
        contexto.withPropertyValues("seguridad.jwt.secreto=corto")
                .run(ctx -> assertThat(ctx).getFailure().rootCause()
                        .hasMessageContaining("JWT_SECRET debe tener al menos 32 bytes"));
    }

    @Test
    void deberia_usar_una_clave_temporal_cuando_no_hay_secreto() {
        contexto.withPropertyValues("seguridad.jwt.secreto=")
                .run(ctx -> assertThat(ctx).hasSingleBean(JwtDecoder.class));
    }
}
