package com.facturation.restaurant.application.service;

import com.facturation.restaurant.domain.model.TasaIgv;
import com.facturation.restaurant.domain.port.out.AuditoriaPort;
import com.facturation.restaurant.domain.port.out.DatosRestauranteRepositoryPort;
import com.facturation.restaurant.domain.port.out.TasaIgvRepositoryPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConfiguracionServiceTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 28);
    private static final BigDecimal QUINCE = new BigDecimal("15.00");

    @Mock
    private DatosRestauranteRepositoryPort datosRepository;
    @Mock
    private TasaIgvRepositoryPort tasaIgvRepository;
    @Mock
    private AuditoriaPort auditoria;
    @Spy
    private Clock reloj = Clock.fixed(Instant.parse("2026-12-28T15:00:00Z"), ZoneId.of("America/Lima"));
    @InjectMocks
    private ConfiguracionService service;

    @Test
    void deberia_reemplazar_la_tasa_cuando_ya_hay_una_para_esa_fecha() {
        TasaIgv previa = new TasaIgv(UUID.randomUUID(), new BigDecimal("18.00"), HOY);
        when(tasaIgvRepository.buscarPorFechaInicio(HOY)).thenReturn(Optional.of(previa));
        when(tasaIgvRepository.guardar(any())).thenAnswer(inv -> inv.getArgument(0));

        assertThat(service.programarTasaIgv(QUINCE, HOY)).isEqualTo(new TasaIgv(previa.id(), QUINCE, HOY));
    }

    @Test
    void deberia_rechazar_la_tasa_cuando_la_fecha_ya_paso() {
        assertThatThrownBy(() -> service.programarTasaIgv(QUINCE, HOY.minusDays(1)))
                .extracting("codigo").isEqualTo("FECHA_PASADA");
        verify(tasaIgvRepository, never()).guardar(any());
    }

    @Test
    void deberia_impedir_eliminar_la_tasa_cuando_ya_rige() {
        UUID id = UUID.randomUUID();
        when(tasaIgvRepository.buscarPorId(id)).thenReturn(Optional.of(new TasaIgv(id, QUINCE, HOY)));

        assertThatThrownBy(() -> service.eliminarTasaIgv(id))
                .extracting("codigo").isEqualTo("TASA_IGV_VIGENTE");
        verify(tasaIgvRepository, never()).eliminarPorId(any());
    }

    @Test
    void deberia_eliminar_la_tasa_cuando_aun_no_empieza() {
        UUID id = UUID.randomUUID();
        when(tasaIgvRepository.buscarPorId(id)).thenReturn(Optional.of(new TasaIgv(id, QUINCE, HOY.plusDays(4))));

        service.eliminarTasaIgv(id);

        verify(tasaIgvRepository).eliminarPorId(id);
    }
}
