package com.facturation.restaurant.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class RelojConfig {

    /** Hora del servidor. Se inyecta para poder probar reglas que dependen de la fecha. */
    @Bean
    Clock reloj() {
        return Clock.systemDefaultZone();
    }
}
