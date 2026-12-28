package com.facturation.restaurant.domain.model;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class ComprobanteTest {

    @ParameterizedTest
    @CsvSource({
            "118.00, 18.00, 100.00, 18.00",
            "71.00,  18.00, 60.17,  10.83",
            "115.00, 15.00, 100.00, 15.00",
            "71.00,  10.50, 64.25,  6.75",
            "0.01,   18.00, 0.01,   0.00"
    })
    void deberia_desglosar_el_igv_cuando_recibe_el_total(
            BigDecimal total, BigDecimal porcentaje, BigDecimal valorVenta, BigDecimal igv) {
        Comprobante comprobante = new Comprobante();

        comprobante.calcularMontos(total, porcentaje);

        assertThat(comprobante.getValorVenta()).isEqualTo(valorVenta);
        assertThat(comprobante.getIgvPorcentaje()).isEqualTo(porcentaje);
        assertThat(comprobante.getIgv()).isEqualTo(igv);
        assertThat(comprobante.getValorVenta().add(comprobante.getIgv())).isEqualTo(total);
    }
}
