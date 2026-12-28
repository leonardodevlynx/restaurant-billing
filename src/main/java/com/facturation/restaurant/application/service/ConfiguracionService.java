package com.facturation.restaurant.application.service;

import com.facturation.restaurant.domain.exception.DomainException;
import com.facturation.restaurant.domain.model.AccionAuditoria;
import com.facturation.restaurant.domain.model.DatosRestaurante;
import com.facturation.restaurant.domain.model.TasaIgv;
import com.facturation.restaurant.domain.port.in.ConfiguracionUseCase;
import com.facturation.restaurant.domain.port.out.AuditoriaPort;
import com.facturation.restaurant.domain.port.out.DatosRestauranteRepositoryPort;
import com.facturation.restaurant.domain.port.out.TasaIgvRepositoryPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class ConfiguracionService implements ConfiguracionUseCase {

    private final DatosRestauranteRepositoryPort datosRepository;
    private final TasaIgvRepositoryPort tasaIgvRepository;
    private final AuditoriaPort auditoria;
    private final Clock reloj;

    public ConfiguracionService(DatosRestauranteRepositoryPort datosRepository,
                                TasaIgvRepositoryPort tasaIgvRepository,
                                AuditoriaPort auditoria,
                                Clock reloj) {
        this.datosRepository = datosRepository;
        this.tasaIgvRepository = tasaIgvRepository;
        this.auditoria = auditoria;
        this.reloj = reloj;
    }

    @Override
    public DatosRestaurante obtenerDatos() {
        return datosRepository.obtener();
    }

    @Override
    public DatosRestaurante actualizarDatos(DatosRestaurante datos) {
        auditoria.registrar(AccionAuditoria.DATOS_RESTAURANTE_ACTUALIZADOS, datos.nombreComercial());
        return datosRepository.guardar(datos);
    }

    @Override
    public List<TasaIgv> listarTasasIgv() {
        return tasaIgvRepository.buscarTodas();
    }

    @Override
    public TasaIgv programarTasaIgv(BigDecimal porcentaje, LocalDate vigenteDesde) {
        if (vigenteDesde.isBefore(LocalDate.now(reloj))) {
            throw new DomainException("FECHA_PASADA",
                    "La tasa debe regir desde hoy o una fecha futura");
        }
        UUID reemplazada = tasaIgvRepository.buscarPorFechaInicio(vigenteDesde).map(TasaIgv::id).orElse(null);
        TasaIgv guardada = tasaIgvRepository.guardar(new TasaIgv(reemplazada, porcentaje, vigenteDesde));
        auditoria.registrar(AccionAuditoria.IGV_PROGRAMADO, porcentaje + " % desde " + vigenteDesde);
        return guardada;
    }

    @Override
    public void eliminarTasaIgv(UUID id) {
        TasaIgv tasa = tasaIgvRepository.buscarPorId(id)
                .orElseThrow(() -> new DomainException("TASA_IGV_NOT_FOUND",
                        "No se encontró la tasa con ID: " + id));
        if (!tasa.vigenteDesde().isAfter(LocalDate.now(reloj))) {
            throw new DomainException("TASA_IGV_VIGENTE",
                    "Solo se pueden eliminar tasas que aún no empiezan a regir");
        }
        tasaIgvRepository.eliminarPorId(id);
        auditoria.registrar(AccionAuditoria.IGV_ELIMINADO,
                tasa.porcentaje() + " % desde " + tasa.vigenteDesde());
    }
}
