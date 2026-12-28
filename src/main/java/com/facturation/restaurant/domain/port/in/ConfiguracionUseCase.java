package com.facturation.restaurant.domain.port.in;

import com.facturation.restaurant.domain.model.DatosRestaurante;
import com.facturation.restaurant.domain.model.TasaIgv;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface ConfiguracionUseCase {
    DatosRestaurante obtenerDatos();
    DatosRestaurante actualizarDatos(DatosRestaurante datos);

    List<TasaIgv> listarTasasIgv();
    /** Si ya hay una tasa para esa fecha, la reemplaza. */
    TasaIgv programarTasaIgv(BigDecimal porcentaje, LocalDate vigenteDesde);
    void eliminarTasaIgv(UUID id);
}
