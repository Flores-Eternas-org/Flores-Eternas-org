-- Migracion manual Fase 2: unidades de medida, stock decimal y precio de venta en inventario.
-- Ejecutar en PostgreSQL antes de desplegar la aplicacion actualizada. Hacer respaldo previo de inventario.

ALTER TABLE inventario
    ALTER COLUMN stock TYPE NUMERIC(12,3)
    USING stock::numeric;

ALTER TABLE inventario
    ADD COLUMN IF NOT EXISTS unidad_medida VARCHAR(30) NOT NULL DEFAULT 'UNIDAD';

ALTER TABLE inventario
    ADD COLUMN IF NOT EXISTS precio_venta NUMERIC(12,2);

UPDATE inventario
    SET precio_venta = precio_costo
    WHERE precio_venta IS NULL;

CREATE TABLE IF NOT EXISTS tipo_flor_precio (
    id_tipo_flor_precio BIGSERIAL PRIMARY KEY,
    id_tipo_flor BIGINT NOT NULL REFERENCES tipo_flor(id_tipo_flor) ON DELETE CASCADE,
    cantidad INTEGER NOT NULL,
    precio NUMERIC(12,2) NOT NULL,
    CONSTRAINT uq_tipo_flor_precio_cantidad UNIQUE (id_tipo_flor, cantidad)
);

CREATE TABLE IF NOT EXISTS ramo_color (
    id_ramo_color BIGSERIAL PRIMARY KEY,
    id_ramo BIGINT NOT NULL REFERENCES ramo(id_ramo) ON DELETE CASCADE,
    id_color_flor BIGINT NOT NULL REFERENCES color_flor(id_color_flor) ON DELETE CASCADE,
    CONSTRAINT uq_ramo_color UNIQUE (id_ramo, id_color_flor)
);

CREATE TABLE IF NOT EXISTS ramo_adicion (
    id_ramo_adicion BIGSERIAL PRIMARY KEY,
    id_ramo BIGINT NOT NULL REFERENCES ramo(id_ramo) ON DELETE CASCADE,
    id_inventario BIGINT NOT NULL REFERENCES inventario(id_inventario) ON DELETE CASCADE,
    CONSTRAINT uq_ramo_adicion UNIQUE (id_ramo, id_inventario)
);

ALTER TABLE detalle_pedido
    ADD COLUMN IF NOT EXISTS color_ramo VARCHAR(100);

CREATE TABLE IF NOT EXISTS detalle_pedido_adicion (
    id_detalle_pedido_adicion BIGSERIAL PRIMARY KEY,
    id_detalle_pedido BIGINT NOT NULL REFERENCES detalle_pedido(id) ON DELETE CASCADE,
    id_inventario BIGINT NOT NULL REFERENCES inventario(id_inventario),
    nombre_adicion VARCHAR(150),
    cantidad INTEGER NOT NULL,
    precio_unitario NUMERIC(12,2) NOT NULL,
    subtotal NUMERIC(12,2) NOT NULL
);
