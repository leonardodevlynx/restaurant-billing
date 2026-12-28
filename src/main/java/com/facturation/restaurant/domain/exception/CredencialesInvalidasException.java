package com.facturation.restaurant.domain.exception;

public class CredencialesInvalidasException extends DomainException {

    public CredencialesInvalidasException() {
        super("CREDENCIALES_INVALIDAS", "Usuario o contraseña incorrectos");
    }
}
