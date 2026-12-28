package com.facturation.restaurant.domain.port.out;

public interface ControlIntentosLoginPort {
    boolean estaBloqueado(String username);
    void registrarFallo(String username);
    void reiniciar(String username);
}
