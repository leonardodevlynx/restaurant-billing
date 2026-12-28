package com.facturation.restaurant.infrastructure.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.util.StringUtils;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;

@Slf4j
@Configuration
@EnableConfigurationProperties(SeguridadProperties.class)
public class JwtConfig {

    public static final String EMISOR = "restaurant-billing";
    public static final String CLAIM_ROL = "rol";

    private static final int BYTES_MINIMOS_CLAVE = 32;   // HS256 exige al menos 256 bits

    @Bean
    SecretKey jwtSecretKey(SeguridadProperties propiedades) {
        return new SecretKeySpec(bytesClave(propiedades.jwt().secreto()), "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey jwtSecretKey) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(jwtSecretKey));
    }

    @Bean
    JwtDecoder jwtDecoder(SecretKey jwtSecretKey) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(jwtSecretKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(EMISOR));
        return decoder;
    }

    private static byte[] bytesClave(String secreto) {
        if (!StringUtils.hasText(secreto)) {
            log.warn("JWT_SECRET no está configurado: se usa una clave temporal y las sesiones se pierden al reiniciar");
            byte[] clave = new byte[BYTES_MINIMOS_CLAVE];
            new SecureRandom().nextBytes(clave);
            return clave;
        }
        byte[] clave = secreto.getBytes(StandardCharsets.UTF_8);
        if (clave.length < BYTES_MINIMOS_CLAVE) {
            throw new IllegalStateException("JWT_SECRET debe tener al menos " + BYTES_MINIMOS_CLAVE + " bytes");
        }
        return clave;
    }
}
