package com.facturation.restaurant.infrastructure.config;

import com.facturation.restaurant.domain.model.Rol;
import com.facturation.restaurant.domain.port.in.AutenticarUsuarioUseCase;
import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.access.hierarchicalroles.RoleHierarchy;
import org.springframework.security.access.hierarchicalroles.RoleHierarchyImpl;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.web.servlet.HandlerExceptionResolver;

@Configuration
public class SecurityConfig {

    private static final String ADMIN = Rol.ADMIN.name();
    private static final String MOZO = Rol.MOZO.name();
    private static final String CAJERO = Rol.CAJERO.name();

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            AutenticarUsuarioUseCase autenticarUsuario,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolver) throws Exception {
        // Los rechazos pasan por GlobalExceptionHandler: mismo ErrorResponse en toda la API
        AuthenticationEntryPoint sinSesion = (request, response, ex) ->
                resolver.resolveException(request, response, null, ex);
        AccessDeniedHandler sinPermiso = (request, response, ex) ->
                resolver.resolveException(request, response, null, ex);

        return http
                .cors(Customizer.withDefaults())
                // Sin cookies de sesión: el token viaja en Authorization, así que CSRF no aplica
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(sesion -> sesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(rutas -> rutas
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.POST, "/auth/login").permitAll()
                        .requestMatchers("/actuator/health", "/v3/api-docs/**",
                                "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers("/usuarios/**", "/auditoria/**", "/configuracion/**",
                                "/mesas/todas", "/productos/todos").hasRole(ADMIN)
                        .requestMatchers("/comprobantes/**", "/consultas/**").hasRole(CAJERO)
                        .requestMatchers(HttpMethod.GET, "/mesas/**", "/pedidos/**",
                                "/productos/**", "/categorias/**").hasAnyRole(MOZO, CAJERO)
                        .requestMatchers("/pedidos/**").hasRole(MOZO)
                        .requestMatchers(HttpMethod.PATCH, "/mesas/*/estado").hasRole(MOZO)
                        .requestMatchers("/mesas/**", "/productos/**", "/categorias/**").hasRole(ADMIN)
                        .anyRequest().denyAll())
                .oauth2ResourceServer(servidor -> servidor
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(rolDesdeToken(autenticarUsuario)))
                        .authenticationEntryPoint(sinSesion)
                        .accessDeniedHandler(sinPermiso))
                .exceptionHandling(errores -> errores
                        .authenticationEntryPoint(sinSesion)
                        .accessDeniedHandler(sinPermiso))
                .build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** El administrador puede cubrir el salón y la caja. */
    @Bean
    RoleHierarchy jerarquiaRoles() {
        return RoleHierarchyImpl.withDefaultRolePrefix()
                .role(ADMIN).implies(MOZO, CAJERO)
                .build();
    }

    private static Converter<Jwt, AbstractAuthenticationToken> rolDesdeToken(
            AutenticarUsuarioUseCase autenticarUsuario) {
        JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName(JwtConfig.CLAIM_ROL);
        roles.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter convertidor = new JwtAuthenticationConverter();
        convertidor.setJwtGrantedAuthoritiesConverter(roles);
        return token -> {
            // El token dura todo el turno: sin esto, un usuario desactivado seguiría entrando
            if (!autenticarUsuario.sesionVigente(token.getSubject(), token.getClaimAsString(JwtConfig.CLAIM_ROL))) {
                throw new InvalidBearerTokenException("El usuario fue desactivado o cambió de rol");
            }
            return convertidor.convert(token);
        };
    }
}
