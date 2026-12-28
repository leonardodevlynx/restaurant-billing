package com.facturation.restaurant.domain.exception;

public class DemasiadosIntentosException extends DomainException {

    public DemasiadosIntentosException() {
        super("DEMASIADOS_INTENTOS", "Demasiados intentos fallidos. Espera 5 minutos y vuelve a intentarlo");
    }
}
