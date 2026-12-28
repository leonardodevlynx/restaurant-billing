package com.facturation.restaurant.domain.model;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

public enum EstadoPedido {
    PENDIENTE,
    PREPARANDO,
    ENTREGADO,
    POR_PAGAR,
    FACTURADO,
    CANCELADO;

    /** Estados en los que el pedido ya no ocupa la mesa. */
    public static final Set<EstadoPedido> CERRADOS =
            Collections.unmodifiableSet(EnumSet.of(FACTURADO, CANCELADO));

    /** El cliente puede pedir más mientras no haya solicitado la cuenta. */
    public boolean permiteAgregarProductos() {
        return this == PENDIENTE || this == PREPARANDO || this == ENTREGADO;
    }
}
