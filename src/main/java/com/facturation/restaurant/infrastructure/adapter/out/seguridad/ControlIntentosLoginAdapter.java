package com.facturation.restaurant.infrastructure.adapter.out.seguridad;

import com.facturation.restaurant.domain.port.out.ControlIntentosLoginPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Bloquea un usuario por unos minutos tras varios fallos seguidos. Vive en memoria: hay un solo backend. */
@Slf4j
@Component
@RequiredArgsConstructor
public class ControlIntentosLoginAdapter implements ControlIntentosLoginPort {

    static final int MAXIMO_FALLOS = 5;
    static final Duration ESPERA = Duration.ofMinutes(5);

    private final Clock reloj;
    private final Map<String, Intentos> intentosPorUsuario = new ConcurrentHashMap<>();

    @Override
    public boolean estaBloqueado(String username) {
        Intentos intentos = intentosPorUsuario.get(username);
        return intentos != null && intentos.fallos() >= MAXIMO_FALLOS && !vencido(intentos);
    }

    @Override
    public void registrarFallo(String username) {
        // Sin esta limpieza, probar nombres al azar haría crecer el mapa sin límite
        intentosPorUsuario.values().removeIf(this::vencido);
        Intentos actual = intentosPorUsuario.merge(username, new Intentos(1, reloj.instant()),
                (previo, nuevo) -> new Intentos(previo.fallos() + 1, nuevo.ultimo()));
        if (actual.fallos() == MAXIMO_FALLOS) {
            log.warn("Login bloqueado {} minutos por intentos fallidos: {}", ESPERA.toMinutes(), username);
        }
    }

    @Override
    public void reiniciar(String username) {
        intentosPorUsuario.remove(username);
    }

    private boolean vencido(Intentos intentos) {
        return intentos.ultimo().plus(ESPERA).isBefore(reloj.instant());
    }

    private record Intentos(int fallos, Instant ultimo) {}
}
