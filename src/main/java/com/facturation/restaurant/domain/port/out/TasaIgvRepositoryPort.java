package com.facturation.restaurant.domain.port.out;

import com.facturation.restaurant.domain.model.TasaIgv;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TasaIgvRepositoryPort {
    TasaIgv guardar(TasaIgv tasa);
    Optional<TasaIgv> buscarPorId(UUID id);
    Optional<TasaIgv> buscarPorFechaInicio(LocalDate vigenteDesde);
    Optional<TasaIgv> buscarVigente(LocalDate fecha);
    List<TasaIgv> buscarTodas();
    void eliminarPorId(UUID id);
}
