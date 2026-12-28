package com.facturation.restaurant.infrastructure.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI restaurantOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Restaurant Billing API")
                .description("Gestión de mesas, pedidos y comprobantes de pago para un restaurante en Perú")
                .version("v1"));
    }
}
