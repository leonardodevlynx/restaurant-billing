package com.facturation.restaurant.domain.port.out;

public interface CodificadorPasswordPort {
    String codificar(String password);
    boolean coincide(String password, String hash);
}
