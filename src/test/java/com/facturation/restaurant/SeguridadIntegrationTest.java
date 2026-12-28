package com.facturation.restaurant;

import com.facturation.restaurant.infrastructure.config.JwtConfig;
import com.jayway.jsonpath.JsonPath;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Login real con los usuarios del perfil dev y permisos de cada rol sobre la API completa. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class SeguridadIntegrationTest {

    private static final String ID = "00000000-0000-0000-0000-000000000001";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JwtEncoder jwtEncoder;

    @Test
    void deberia_devolver_un_token_utilizable_cuando_el_login_es_correcto() throws Exception {
        login("mozo", "mozo-demo")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("MOZO"))
                .andExpect(jsonPath("$.username").value("mozo"))
                .andExpect(jsonPath("$.nombre").value("Mozo de prueba"))
                .andExpect(jsonPath("$.expiraEn").exists())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        conToken(tokenDe("MOZO"), "GET", "/mesas").andExpect(status().isOk());
    }

    @ParameterizedTest
    @CsvSource({"mozo,incorrecta", "nadie,mozo-demo"})
    void deberia_responder_igual_cuando_falla_el_usuario_o_la_password(String username, String password)
            throws Exception {
        login(username, password)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("CREDENCIALES_INVALIDAS"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/mesas", "/productos", "/pedidos/activos", "/consultas/dni/12345678", "/no-existe"})
    void deberia_responder_401_cuando_no_hay_token(String ruta) throws Exception {
        mockMvc.perform(get(ruta))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("NO_AUTENTICADO"));
    }

    @ParameterizedTest
    @CsvSource({
            "MOZO,   POST,   /comprobantes",
            "MOZO,   GET,    /consultas/ruc/20123456789",
            "MOZO,   POST,   /productos",
            "MOZO,   PATCH,  /productos/" + ID + "/disponible?valor=false",
            "MOZO,   POST,   /mesas",
            "MOZO,   GET,    /mesas/todas",
            "MOZO,   GET,    /usuarios",
            "CAJERO, POST,   /productos",
            "CAJERO, POST,   /mesas",
            "CAJERO, POST,   /categorias",
            "CAJERO, GET,    /productos/todos",
            "CAJERO, POST,   /usuarios",
            "CAJERO, GET,    /auditoria",
            "CAJERO, POST,   /configuracion/igv",
            "CAJERO, POST,   /pedidos",
            "CAJERO, POST,   /pedidos/" + ID + "/detalles",
            "CAJERO, PATCH,  /pedidos/" + ID + "/avanzar-estado",
            "CAJERO, PATCH,  /pedidos/" + ID + "/cancelar",
            "CAJERO, PATCH,  /mesas/" + ID + "/estado?estado=RESERVADA"
    })
    void deberia_responder_403_cuando_el_rol_no_tiene_permiso(String rol, String metodo, String ruta)
            throws Exception {
        conToken(tokenDe(rol), metodo, ruta)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("ACCESO_DENEGADO"));
    }

    @ParameterizedTest
    @CsvSource({
            "MOZO,   GET,    /mesas",
            "MOZO,   GET,    /productos/disponibles",
            "MOZO,   GET,    /pedidos/activos",
            "MOZO,   POST,   /pedidos",
            "MOZO,   PATCH,  /pedidos/" + ID + "/avanzar-estado",
            "MOZO,   DELETE, /pedidos/" + ID + "/detalles/" + ID,
            "MOZO,   PATCH,  /mesas/" + ID + "/estado?estado=RESERVADA",
            "CAJERO, GET,    /mesas",
            "CAJERO, GET,    /pedidos/activos",
            "CAJERO, POST,   /comprobantes",
            "CAJERO, GET,    /consultas/ruc/123",
            "CAJERO, GET,    /categorias",
            "ADMIN,  POST,   /productos",
            "ADMIN,  POST,   /mesas",
            "ADMIN,  GET,    /mesas/todas",
            "ADMIN,  GET,    /productos/todos",
            "ADMIN,  GET,    /usuarios",
            "ADMIN,  GET,    /auditoria",
            "ADMIN,  GET,    /configuracion/igv",
            "ADMIN,  POST,   /pedidos",
            "ADMIN,  POST,   /comprobantes"
    })
    void deberia_llegar_al_controlador_cuando_el_rol_tiene_permiso(String rol, String metodo, String ruta)
            throws Exception {
        int estado = conToken(tokenDe(rol), metodo, ruta).andReturn().getResponse().getStatus();

        assertThat(estado).isNotIn(401, 403, 500);
    }

    @Test
    void deberia_rechazar_el_token_cuando_ya_expiro() throws Exception {
        String expirado = firmar(jwtEncoder, Instant.now().minus(Duration.ofHours(1)));

        conToken(expirado, "GET", "/mesas").andExpect(status().isUnauthorized());
    }

    @Test
    void deberia_rechazar_el_token_cuando_lo_firma_otra_clave() throws Exception {
        JwtEncoder ajeno = new NimbusJwtEncoder(new ImmutableSecret<>(new byte[32]));
        String falsificado = firmar(ajeno, Instant.now().plus(Duration.ofHours(1)));

        conToken(falsificado, "GET", "/mesas")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("NO_AUTENTICADO"));
    }

    @Test
    void deberia_permitir_health_y_documentacion_sin_token() throws Exception {
        mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
        mockMvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
    }

    @Test
    void deberia_aceptar_el_preflight_del_frontend_sin_token() throws Exception {
        mockMvc.perform(options("/pedidos")
                        .header("Origin", "http://localhost:4200")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:4200"));
    }

    private ResultActions login(String username, String password) throws Exception {
        return mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, password)));
    }

    private String tokenDe(String rol) throws Exception {
        String username = rol.toLowerCase();
        String respuesta = login(username, username + "-demo").andReturn().getResponse().getContentAsString();
        return JsonPath.read(respuesta, "$.token");
    }

    private ResultActions conToken(String token, String metodo, String ruta) throws Exception {
        return mockMvc.perform(request(HttpMethod.valueOf(metodo), ruta)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"));
    }

    private static String firmar(JwtEncoder encoder, Instant expiraEn) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(JwtConfig.EMISOR)
                .subject("mozo")
                .claim(JwtConfig.CLAIM_ROL, "MOZO")
                .issuedAt(expiraEn.minus(Duration.ofHours(8)))
                .expiresAt(expiraEn)
                .build();
        return encoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }
}
