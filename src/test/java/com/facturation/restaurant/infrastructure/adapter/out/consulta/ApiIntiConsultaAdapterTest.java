package com.facturation.restaurant.infrastructure.adapter.out.consulta;

import com.facturation.restaurant.domain.exception.ConsultaLimiteExcedidoException;
import com.facturation.restaurant.domain.exception.ConsultaNoDisponibleException;
import com.facturation.restaurant.domain.model.DatosCliente;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Simula ApiInti con un servidor HTTP local: no gasta cuota ni necesita token real. */
class ApiIntiConsultaAdapterTest {

    private static final String RUC = "20123456789";

    private HttpServer servidor;
    private ApiIntiConsultaAdapter adapter;
    private int status;
    private String cuerpo = "";
    private String rutaRecibida;
    private String autorizacionRecibida;

    @BeforeEach
    void iniciarServidor() throws IOException {
        servidor = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        servidor.createContext("/", exchange -> {
            rutaRecibida = exchange.getRequestURI().getPath();
            autorizacionRecibida = exchange.getRequestHeaders().getFirst("Authorization");
            byte[] bytes = cuerpo.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        servidor.start();
        String baseUrl = "http://" + servidor.getAddress().getAddress().getHostAddress()
                + ":" + servidor.getAddress().getPort();
        adapter = new ApiIntiConsultaAdapter(baseUrl, "token-de-prueba");
    }

    @AfterEach
    void detenerServidor() {
        servidor.stop(0);
    }

    @Test
    void deberia_mapear_la_empresa_cuando_el_ruc_existe() {
        responder(200, """
                {"success":true,"data":{"ruc":"20123456789","razonSocial":"ACME S.A.C.",
                 "estado":"ACTIVO","direccion":"Av. Lima 123"}}""");

        DatosCliente datos = adapter.consultarRuc(RUC).orElseThrow();

        assertThat(datos.getDocumento()).isEqualTo(RUC);
        assertThat(datos.getNombre()).isEqualTo("ACME S.A.C.");
        assertThat(datos.getDireccion()).isEqualTo("Av. Lima 123");
        assertThat(rutaRecibida).isEqualTo("/ruc/" + RUC);
        assertThat(autorizacionRecibida).isEqualTo("Bearer token-de-prueba");
    }

    @Test
    void deberia_mapear_la_persona_cuando_el_dni_existe() {
        responder(200, """
                {"success":true,"data":{"dni":"12345678","nombreCompleto":"PERSONA DE PRUEBA"}}""");

        DatosCliente datos = adapter.consultarDni("12345678").orElseThrow();

        assertThat(datos.getNombre()).isEqualTo("PERSONA DE PRUEBA");
        assertThat(datos.getDireccion()).isNull();
    }

    @Test
    void deberia_devolver_vacio_cuando_el_proveedor_no_encuentra_el_documento() {
        responder(404, "");
        assertThat(adapter.consultarRuc(RUC)).isEmpty();

        responder(200, "{\"success\":false}");
        assertThat(adapter.consultarRuc(RUC)).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({
            "401, CONSULTA_TOKEN_INVALIDO",
            "403, CONSULTA_TOKEN_INVALIDO",
            "500, CONSULTA_NO_DISPONIBLE"
    })
    void deberia_informar_no_disponible_cuando_el_proveedor_falla(int statusProveedor, String codigo) {
        responder(statusProveedor, "");

        assertThatThrownBy(() -> adapter.consultarRuc(RUC))
                .isInstanceOf(ConsultaNoDisponibleException.class)
                .extracting("codigo").isEqualTo(codigo);
    }

    @Test
    void deberia_informar_no_disponible_cuando_no_hay_conexion() {
        servidor.stop(0);

        assertThatThrownBy(() -> adapter.consultarRuc(RUC))
                .isInstanceOf(ConsultaNoDisponibleException.class)
                .extracting("codigo").isEqualTo("CONSULTA_NO_DISPONIBLE");
    }

    @Test
    void deberia_informar_limite_cuando_se_agota_la_cuota() {
        responder(429, "");

        assertThatThrownBy(() -> adapter.consultarRuc(RUC))
                .isInstanceOf(ConsultaLimiteExcedidoException.class);
    }

    private void responder(int nuevoStatus, String nuevoCuerpo) {
        this.status = nuevoStatus;
        this.cuerpo = nuevoCuerpo;
    }
}
