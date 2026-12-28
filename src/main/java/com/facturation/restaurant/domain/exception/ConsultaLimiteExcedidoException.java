package com.facturation.restaurant.domain.exception;

public class ConsultaLimiteExcedidoException extends DomainException {

    public ConsultaLimiteExcedidoException() {
        super("CONSULTA_LIMITE_EXCEDIDO",
                "Se agotó el límite mensual de consultas. Ingresa los datos manualmente");
    }
}
