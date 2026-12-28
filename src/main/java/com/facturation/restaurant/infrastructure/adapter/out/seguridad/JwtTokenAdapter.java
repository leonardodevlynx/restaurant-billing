package com.facturation.restaurant.infrastructure.adapter.out.seguridad;

import com.facturation.restaurant.domain.model.TokenAcceso;
import com.facturation.restaurant.domain.model.Usuario;
import com.facturation.restaurant.domain.port.out.GeneradorTokenPort;
import com.facturation.restaurant.infrastructure.config.JwtConfig;
import com.facturation.restaurant.infrastructure.config.SeguridadProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
@RequiredArgsConstructor
public class JwtTokenAdapter implements GeneradorTokenPort {

    private final JwtEncoder jwtEncoder;
    private final SeguridadProperties propiedades;

    @Override
    public TokenAcceso generar(Usuario usuario) {
        Instant ahora = Instant.now();
        Instant expiraEn = ahora.plus(propiedades.jwt().duracion());
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(JwtConfig.EMISOR)
                .subject(usuario.getUsername())
                .claim(JwtConfig.CLAIM_ROL, usuario.getRol().name())
                .issuedAt(ahora)
                .expiresAt(expiraEn)
                .build();
        JwsHeader cabecera = JwsHeader.with(MacAlgorithm.HS256).build();

        String valor = jwtEncoder.encode(JwtEncoderParameters.from(cabecera, claims)).getTokenValue();
        return new TokenAcceso(valor, expiraEn);
    }
}
