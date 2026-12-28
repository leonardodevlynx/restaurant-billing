package com.facturation.restaurant;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Lo que hace el administrador por HTTP y lo que ven después el mozo y el resto. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AdministracionIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private String admin;

    @BeforeEach
    void iniciarSesion() throws Exception {
        admin = token("admin", "admin-demo");
    }

    @Test
    void deberia_mostrar_al_mozo_el_producto_agotado_pero_no_el_retirado() throws Exception {
        String mozo = token("mozo", "mozo-demo");
        String categoria = crear("/categorias", "{\"nombre\":\"Pescados\"}");
        String producto = crear("/productos",
                "{\"nombre\":\"Ceviche\",\"precio\":38.50,\"categoriaId\":\"%s\"}".formatted(categoria));

        pedir(admin, "PATCH", "/productos/" + producto + "/disponible?valor=false", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categoria").value("Pescados"))
                .andExpect(jsonPath("$.disponible").value(false));
        pedir(mozo, "GET", "/productos", null).andExpect(jsonPath("$[*].nombre", hasItem("Ceviche")));
        pedir(mozo, "GET", "/productos/disponibles", null)
                .andExpect(jsonPath("$[*].nombre", not(hasItem("Ceviche"))));

        pedir(admin, "PATCH", "/productos/" + producto + "/activo?valor=false", null).andExpect(status().isOk());
        pedir(mozo, "GET", "/productos", null).andExpect(jsonPath("$[*].nombre", not(hasItem("Ceviche"))));
        pedir(admin, "GET", "/productos/todos", null).andExpect(jsonPath("$[*].nombre", hasItem("Ceviche")));

        pedir(admin, "DELETE", "/categorias/" + categoria, null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("CATEGORIA_EN_USO"));
        pedir(admin, "GET", "/auditoria?tamano=1", null)
                .andExpect(jsonPath("$[0].accion").value("PRODUCTO_RETIRADO"))
                .andExpect(jsonPath("$[0].username").value("admin"))
                .andExpect(jsonPath("$[0].detalle").value("Ceviche"));
    }

    @Test
    void deberia_cortar_la_sesion_abierta_cuando_se_desactiva_al_usuario() throws Exception {
        String id = crear("/usuarios",
                "{\"username\":\"Rosa\",\"password\":\"clave-de-rosa\",\"nombre\":\"Rosa\",\"rol\":\"MOZO\"}");
        String rosa = token("rosa", "clave-de-rosa");
        pedir(rosa, "GET", "/mesas", null).andExpect(status().isOk());

        pedir(admin, "PATCH", "/usuarios/" + id + "/activo?valor=false", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        pedir(rosa, "GET", "/mesas", null)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("NO_AUTENTICADO"));
    }

    @Test
    void deberia_bloquear_el_login_tras_cinco_fallos_aunque_luego_acierte() throws Exception {
        crear("/usuarios", "{\"username\":\"luis\",\"password\":\"clave-de-luis\",\"nombre\":\"Luis\",\"rol\":\"MOZO\"}");
        for (int i = 0; i < 5; i++) {
            login("luis", "incorrecta").andExpect(status().isUnauthorized());
        }

        login("luis", "clave-de-luis")
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.codigo").value("DEMASIADOS_INTENTOS"));
    }

    @Test
    void deberia_programar_y_cancelar_un_cambio_de_igv() throws Exception {
        LocalDate manana = LocalDate.now().plusDays(1);
        String id = crear("/configuracion/igv",
                "{\"porcentaje\":15,\"vigenteDesde\":\"%s\"}".formatted(manana));

        pedir(admin, "GET", "/configuracion/igv", null)
                .andExpect(jsonPath("$[0].porcentaje").value(15.0))
                .andExpect(jsonPath("$[0].vigenteDesde").value(manana.toString()))
                .andExpect(jsonPath("$[1].porcentaje").value(18.0));
        pedir(admin, "DELETE", "/configuracion/igv/" + id, null).andExpect(status().isNoContent());
    }

    @Test
    void deberia_guardar_los_datos_del_restaurante() throws Exception {
        pedir(admin, "PUT", "/configuracion/restaurante",
                "{\"nombreComercial\":\"La Causa\",\"ruc\":\"20123456789\"}").andExpect(status().isOk());

        pedir(admin, "GET", "/configuracion/restaurante", null)
                .andExpect(jsonPath("$.nombreComercial").value("La Causa"))
                .andExpect(jsonPath("$.ruc").value("20123456789"));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "POST | /usuarios                  | {\"username\":\"a b\",\"password\":\"clave-larga\",\"nombre\":\"A\",\"rol\":\"MOZO\"}",
            "POST | /usuarios                  | {\"username\":\"abc\",\"password\":\"corta\",\"nombre\":\"A\",\"rol\":\"MOZO\"}",
            "PUT  | /configuracion/restaurante | {\"nombreComercial\":\"X\",\"ruc\":\"123\"}",
            "POST | /configuracion/igv         | {\"porcentaje\":80,\"vigenteDesde\":\"2030-01-01\"}",
            "GET  | /auditoria?tamano=5000     |",
            "POST | /productos                 | {\"nombre\":\"X\",\"precio\":1.234}"
    })
    void deberia_responder_400_cuando_los_datos_no_son_validos(String metodo, String ruta, String cuerpo)
            throws Exception {
        pedir(admin, metodo, ruta, cuerpo).andExpect(status().isBadRequest());
    }

    private String crear(String ruta, String cuerpo) throws Exception {
        String respuesta = pedir(admin, "POST", ruta, cuerpo)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(respuesta, "$.id");
    }

    private ResultActions pedir(String token, String metodo, String ruta, String cuerpo) throws Exception {
        return mockMvc.perform(request(HttpMethod.valueOf(metodo), ruta)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(cuerpo == null ? "" : cuerpo));
    }

    private ResultActions login(String username, String password) throws Exception {
        return mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, password)));
    }

    private String token(String username, String password) throws Exception {
        String respuesta = login(username, password).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(respuesta, "$.token");
    }
}
