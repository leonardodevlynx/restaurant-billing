package com.facturation.restaurant.domain.exception;

public class ConsultaNoDisponibleException extends DomainException {

    public ConsultaNoDisponibleException(String codigo, String mensaje) {
        super(codigo, mensaje);
    }
}
