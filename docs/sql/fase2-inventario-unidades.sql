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
