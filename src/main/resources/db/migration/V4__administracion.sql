-- Bloque 6: administrador, carta por categorías, zonas, IGV por vigencia y auditoría.

-- ── Rol administrador ────────────────────────────────────────
ALTER TABLE usuarios DROP CONSTRAINT chk_usuario_rol;
ALTER TABLE usuarios ADD CONSTRAINT chk_usuario_rol CHECK (rol IN ('ADMIN', 'MOZO', 'CAJERO'));

-- ── Categorías: antes eran texto libre en cada producto ──────
CREATE TABLE categorias (
    id     UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    nombre VARCHAR(50) NOT NULL,
    orden  INTEGER     NOT NULL
);
CREATE UNIQUE INDEX uq_categorias_nombre ON categorias (LOWER(nombre));

-- "entradas" y "Entradas" pasan a ser la misma categoría
INSERT INTO categorias (nombre, orden)
SELECT nombre, ROW_NUMBER() OVER (ORDER BY nombre)
FROM (SELECT DISTINCT ON (LOWER(TRIM(categoria)))
             UPPER(LEFT(TRIM(categoria), 1)) || SUBSTR(TRIM(categoria), 2) AS nombre
      FROM productos
      ORDER BY LOWER(TRIM(categoria)), categoria) existentes;

ALTER TABLE productos ADD COLUMN categoria_id UUID REFERENCES categorias (id);
UPDATE productos p
SET categoria_id = c.id
FROM categorias c
WHERE LOWER(TRIM(p.categoria)) = LOWER(c.nombre);
ALTER TABLE productos ALTER COLUMN categoria_id SET NOT NULL;
ALTER TABLE productos DROP COLUMN categoria;
CREATE INDEX idx_productos_categoria ON productos (categoria_id);

-- disponible = hay o está agotado hoy; activo = sigue en la carta
ALTER TABLE productos ADD COLUMN activo BOOLEAN NOT NULL DEFAULT TRUE;

-- ── Mesas por zona ───────────────────────────────────────────
ALTER TABLE mesas ADD COLUMN zona VARCHAR(50) NOT NULL DEFAULT 'Salón';
ALTER TABLE mesas ADD COLUMN activa BOOLEAN NOT NULL DEFAULT TRUE;

-- ── IGV por fecha de vigencia ────────────────────────────────
CREATE TABLE tasas_igv (
    id            UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    porcentaje    NUMERIC(5, 2) NOT NULL,
    vigente_desde DATE          NOT NULL UNIQUE,
    CONSTRAINT chk_tasa_igv_porcentaje CHECK (porcentaje > 0 AND porcentaje <= 100)
);
INSERT INTO tasas_igv (porcentaje, vigente_desde) VALUES (18.00, '2011-03-01');

-- Cada comprobante conserva la tasa con la que se emitió; hasta hoy todos usaron 18 %
ALTER TABLE comprobantes ADD COLUMN igv_porcentaje NUMERIC(5, 2);
UPDATE comprobantes SET igv_porcentaje = 18.00;
ALTER TABLE comprobantes ALTER COLUMN igv_porcentaje SET NOT NULL;

-- ── Datos del restaurante: una sola fila ─────────────────────
CREATE TABLE datos_restaurante (
    id               INTEGER PRIMARY KEY DEFAULT 1,
    nombre_comercial VARCHAR(100) NOT NULL,
    razon_social     VARCHAR(200),
    ruc              VARCHAR(11),
    direccion        VARCHAR(200),
    telefono         VARCHAR(20),
    CONSTRAINT chk_datos_restaurante_unico CHECK (id = 1)
);
INSERT INTO datos_restaurante (id, nombre_comercial) VALUES (1, 'Restaurant');

-- ── Auditoría ────────────────────────────────────────────────
CREATE TABLE auditoria (
    id       UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    fecha    TIMESTAMP   NOT NULL,
    username VARCHAR(50) NOT NULL,
    accion   VARCHAR(50) NOT NULL,
    detalle  TEXT        NOT NULL
);
CREATE INDEX idx_auditoria_fecha ON auditoria (fecha DESC);
