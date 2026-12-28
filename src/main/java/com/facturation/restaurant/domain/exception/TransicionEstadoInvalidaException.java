package com.facturation.restaurant.domain.exception;

import com.facturation.restaurant.domain.model.EstadoPedido;

public class TransicionEstadoInvalidaException extends DomainException {

    public TransicionEstadoInvalidaException(EstadoPedido estadoActual) {
        super("TRANSICION_INVALIDA", mensajePara(estadoActual));
    }

    private static String mensajePara(EstadoPedido estadoActual) {
        return estadoActual == EstadoPedido.POR_PAGAR
                ? "El pedido está por pagar: se cierra al emitir el comprobante en caja"
                : "El pedido ya está " + estadoActual + " y no puede avanzar";
    }
}
