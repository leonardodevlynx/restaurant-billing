package com.facturation.restaurant;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.containers.PostgreSQLContainer;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/** La V4 transforma datos existentes; los demás tests parten de una base vacía y no lo notarían. */
class MigracionAdministracionTest {

    @Test
    void deberia_conservar_productos_y_comprobantes_cuando_ya_habia_datos() {
        try (PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15-alpine")) {
            postgres.start();
            comprobarMigracion(postgres);
        }
    }

    private static void comprobarMigracion(PostgreSQLContainer<?> postgres) {
        DriverManagerDataSource datos = new DriverManagerDataSource(
                postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
        JdbcClient jdbc = JdbcClient.create(datos);
        Flyway.configure().dataSource(datos).target("3").load().migrate();
        jdbc.sql("""
                INSERT INTO productos (nombre, precio, categoria) VALUES
                    ('Lomo saltado', 45, 'Platos de fondo'),
                    ('Salchipapa', 20, 'entradas'),
                    ('Causa', 25, ' Entradas ');
                INSERT INTO mesas (numero, capacidad) VALUES (1, 4);
                INSERT INTO pedidos (mesa_id, estado, total) SELECT id, 'FACTURADO', 20 FROM mesas;
                INSERT INTO comprobantes (pedido_id, tipo, serie, numero, valor_venta, igv, total)
                    SELECT id, 'BOLETA', 'B001', 1, 16.95, 3.05, 20 FROM pedidos;
                """).update();

        Flyway.configure().dataSource(datos).load().migrate();

        assertThat(jdbc.sql("""
                SELECT p.nombre || ': ' || c.nombre FROM productos p
                JOIN categorias c ON c.id = p.categoria_id ORDER BY p.nombre
                """).query(String.class).list())
                .satisfiesExactly(
                        causa -> assertThat(causa).isEqualToIgnoringCase("Causa: Entradas"),
                        lomo -> assertThat(lomo).isEqualTo("Lomo saltado: Platos de fondo"),
                        salchipapa -> assertThat(salchipapa).isEqualToIgnoringCase("Salchipapa: Entradas"));
        assertThat(jdbc.sql("SELECT COUNT(*) FROM categorias").query(Integer.class).single()).isEqualTo(2);
        assertThat(jdbc.sql("SELECT igv_porcentaje FROM comprobantes").query(BigDecimal.class).single())
                .isEqualByComparingTo("18");
        assertThat(jdbc.sql("SELECT zona FROM mesas").query(String.class).single()).isEqualTo("Salón");
    }
}
