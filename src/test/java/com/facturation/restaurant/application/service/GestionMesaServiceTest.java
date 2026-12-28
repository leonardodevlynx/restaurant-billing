package com.facturation.restaurant.application.service;

import com.facturation.restaurant.domain.exception.DomainException;
import com.facturation.restaurant.domain.model.EstadoMesa;
import com.facturation.restaurant.domain.model.Mesa;
import com.facturation.restaurant.domain.port.out.MesaRepositoryPort;
import com.facturation.restaurant.domain.port.out.PedidoRepositoryPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GestionMesaServiceTest {

    private static final UUID MESA_ID = UUID.randomUUID();

    @Mock
    private MesaRepositoryPort mesaRepository;
    @Mock
    private PedidoRepositoryPort pedidoRepository;
    @InjectMocks
    private GestionMesaService service;

    @ParameterizedTest
    @CsvSource({"DISPONIBLE,RESERVADA", "RESERVADA,DISPONIBLE", "OCUPADA,DISPONIBLE"})
    void deberia_cambiar_el_estado_cuando_la_mesa_no_tiene_pedido_activo(EstadoMesa actual, EstadoMesa nuevo) {
        Mesa mesa = givenMesa(actual);
        when(mesaRepository.guardar(mesa)).thenReturn(mesa);

        assertThat(service.actualizarEstadoMesa(MESA_ID, nuevo.name()).getEstado()).isEqualTo(nuevo);
    }

    @Test
    void deberia_rechazar_el_cambio_cuando_la_mesa_tiene_pedido_activo() {
        givenMesa(EstadoMesa.OCUPADA);
        when(pedidoRepository.existeActivoPorMesa(MESA_ID)).thenReturn(true);

        assertRechazo("MESA_CON_PEDIDO_ACTIVO", "DISPONIBLE");
    }

    @ParameterizedTest
    @CsvSource({"OCUPADA,ESTADO_NO_PERMITIDO", "ROTA,ESTADO_INVALIDO"})
    void deberia_rechazar_el_cambio_cuando_el_estado_no_se_puede_asignar(String estado, String codigo) {
        givenMesa(EstadoMesa.DISPONIBLE);

        assertRechazo(codigo, estado);
    }

    @Test
    void deberia_rechazar_la_mesa_cuando_el_numero_ya_existe() {
        when(mesaRepository.existePorNumero(5)).thenReturn(true);

        assertThatThrownBy(() -> service.crearMesa(new Mesa(null, 5, 4, null)))
                .isInstanceOf(DomainException.class)
                .extracting("codigo").isEqualTo("MESA_DUPLICADA");
    }

    private Mesa givenMesa(EstadoMesa estado) {
        Mesa mesa = new Mesa(MESA_ID, 5, 4, estado);
        when(mesaRepository.buscarPorId(MESA_ID)).thenReturn(Optional.of(mesa));
        return mesa;
    }

    private void assertRechazo(String codigo, String estado) {
        assertThatThrownBy(() -> service.actualizarEstadoMesa(MESA_ID, estado))
                .isInstanceOf(DomainException.class)
                .extracting("codigo").isEqualTo(codigo);
        verify(mesaRepository, never()).guardar(any());
    }
}
