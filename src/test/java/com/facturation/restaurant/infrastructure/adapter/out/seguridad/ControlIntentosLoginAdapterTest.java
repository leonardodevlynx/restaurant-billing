package com.facturation.restaurant.infrastructure.adapter.out.seguridad;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class ControlIntentosLoginAdapterTest {

    private static final Instant INICIO = Instant.parse("2026-12-28T20:00:00Z");

    @Mock
    private Clock reloj;
    private ControlIntentosLoginAdapter control;

    @BeforeEach
    void crearControl() {
        lenient().when(reloj.instant()).thenReturn(INICIO);
        control = new ControlIntentosLoginAdapter(reloj);
    }

    @Test
    void deberia_bloquear_solo_al_usuario_que_llega_al_maximo_de_fallos() {
        fallar(ControlIntentosLoginAdapter.MAXIMO_FALLOS - 1);
        assertThat(control.estaBloqueado("ana")).isFalse();

        fallar(1);

        assertThat(control.estaBloqueado("ana")).isTrue();
        assertThat(control.estaBloqueado("luz")).isFalse();
    }

    @Test
    void deberia_desbloquear_y_contar_desde_cero_cuando_pasa_la_espera() {
        fallar(ControlIntentosLoginAdapter.MAXIMO_FALLOS);
        lenient().when(reloj.instant())
                .thenReturn(INICIO.plus(ControlIntentosLoginAdapter.ESPERA).plusSeconds(1));

        assertThat(control.estaBloqueado("ana")).isFalse();
        fallar(1);
        assertThat(control.estaBloqueado("ana")).isFalse();
    }

    @Test
    void deberia_olvidar_los_fallos_cuando_el_login_es_correcto() {
        fallar(ControlIntentosLoginAdapter.MAXIMO_FALLOS - 1);
        control.reiniciar("ana");
        fallar(1);

        assertThat(control.estaBloqueado("ana")).isFalse();
    }

    private void fallar(int veces) {
        for (int i = 0; i < veces; i++) {
            control.registrarFallo("ana");
        }
    }
}
