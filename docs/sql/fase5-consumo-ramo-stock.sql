-- Migracion Fase 5: insumos de ramos y descuento al publicar.
-- Las reglas antiguas de flor/adicion/base personalizado ya no se usan.

DELETE FROM consumo_estandar
WHERE id_ramo IS NULL;

DROP INDEX IF EXISTS idx_consumo_flor;
DROP INDEX IF EXISTS idx_consumo_adicion;

ALTER TABLE consumo_estandar
    DROP COLUMN IF EXISTS id_tipo_flor,
    DROP COLUMN IF EXISTS id_inventario_adicion,
    DROP COLUMN IF EXISTS base_personalizado;
