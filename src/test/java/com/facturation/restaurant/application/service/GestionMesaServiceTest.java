package com.facturation.restaurant.application.service;

import com.facturation.restaurant.domain.exception.DomainException;
import com.facturation.restaurant.domain.model.EstadoMesa;
import com.facturation.restaurant.domain.model.Mesa;
import com.facturation.restaurant.domain.port.out.AuditoriaPort;
import com.facturation.restaurant.domain.port.out.MesaRepositoryPort;
import com.facturation.restaurant.domain.port.out.PedidoRepositoryPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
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
    @Mock
    private AuditoriaPort auditoria;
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

        assertThatThrownBy(() -> service.crearMesa(new Mesa(null, 5, 4, null, "Salón", null)))
                .isInstanceOf(DomainException.class)
                .extracting("codigo").isEqualTo("MESA_DUPLICADA");
    }

    @Test
    void deberia_rechazar_la_edicion_cuando_el_nuevo_numero_es_de_otra_mesa() {
        givenMesa(EstadoMesa.DISPONIBLE);
        when(mesaRepository.existePorNumero(8)).thenReturn(true);

        assertThatThrownBy(() -> service.actualizarMesa(MESA_ID, new Mesa(null, 8, 4, null, "Terraza", null)))
                .extracting("codigo").isEqualTo("MESA_DUPLICADA");
    }

    @Test
    void deberia_cambiar_zona_y_capacidad_sin_tocar_el_estado_cuando_conserva_su_numero() {
        Mesa mesa = givenMesa(EstadoMesa.OCUPADA);
        when(mesaRepository.guardar(mesa)).thenReturn(mesa);

        Mesa editada = service.actualizarMesa(MESA_ID, new Mesa(null, 5, 6, null, " Terraza ", null));

        assertThat(editada.getZona()).isEqualTo("Terraza");
        assertThat(editada.getCapacidad()).isEqualTo(6);
        assertThat(editada.getEstado()).isEqualTo(EstadoMesa.OCUPADA);
    }

    @ParameterizedTest
    @CsvSource({"OCUPADA", "RESERVADA"})
    void deberia_impedir_retirar_la_mesa_cuando_esta_en_uso(EstadoMesa estado) {
        givenMesa(estado);

        assertThatThrownBy(() -> service.cambiarActiva(MESA_ID, false))
                .extracting("codigo").isEqualTo("MESA_EN_USO");
        verify(mesaRepository, never()).guardar(any());
    }

    @Test
    void deberia_ocultar_del_salon_las_mesas_retiradas() {
        Mesa enUso = new Mesa(MESA_ID, 5, 4, EstadoMesa.DISPONIBLE, "Salón", true);
        Mesa retirada = new Mesa(UUID.randomUUID(), 6, 4, EstadoMesa.DISPONIBLE, "Salón", false);
        when(mesaRepository.buscarTodas()).thenReturn(List.of(enUso, retirada));

        assertThat(service.listarMesas()).containsExactly(enUso);
        assertThat(service.listarTodas()).containsExactly(enUso, retirada);
    }

    private Mesa givenMesa(EstadoMesa estado) {
        Mesa mesa = new Mesa(MESA_ID, 5, 4, estado, "Salón", true);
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
