-- Los pedidos cancelados se conservan como historial en lugar de borrarse.
ALTER TABLE pedidos DROP CONSTRAINT chk_pedido_estado;

ALTER TABLE pedidos ADD CONSTRAINT chk_pedido_estado CHECK (estado IN (
    'PENDIENTE', 'PREPARANDO', 'ENTREGADO', 'POR_PAGAR', 'FACTURADO', 'CANCELADO'
));
