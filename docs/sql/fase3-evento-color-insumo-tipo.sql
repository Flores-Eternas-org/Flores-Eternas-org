-- Migracion Fase 3: color de eventos, tipo de inventario (INSUMO/ADICION)
-- y precios fijos por cantidad para flores sin tramos configurados.

ALTER TABLE categoria_ramo
    ADD COLUMN IF NOT EXISTS color VARCHAR(20);

ALTER TABLE inventario
    ADD COLUMN IF NOT EXISTS tipo VARCHAR(20) NOT NULL DEFAULT 'INSUMO';

UPDATE inventario
    SET tipo = 'ADICION'
    WHERE id_categoria IN (
        SELECT id_categoria_objeto FROM categoria_objeto WHERE descripcion_categoria ILIKE 'Accesorio'
    )
    OR nombre_inventario IN ('Mariposas Doradas', 'Carta de gatito');

INSERT INTO tipo_flor_precio (id_tipo_flor, cantidad, precio)
SELECT t.id_tipo_flor, 1, t.precio_unidad
FROM tipo_flor t
WHERE t.precio_unidad IS NOT NULL
  AND NOT EXISTS (
      SELECT 1 FROM tipo_flor_precio p WHERE p.id_tipo_flor = t.id_tipo_flor
  );
