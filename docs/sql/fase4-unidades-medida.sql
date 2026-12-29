-- Migracion Fase 4: simplificacion de unidades de medida.
-- ROLLO pasa a medirse en METRO (las cintas se consumen por metro).
-- PAR, LITRO y MILILITRO se normalizan a UNIDAD.

UPDATE inventario
SET unidad_medida = 'METRO'
WHERE unidad_medida = 'ROLLO';

UPDATE inventario
SET unidad_medida = 'UNIDAD'
WHERE unidad_medida IN ('PAR', 'LITRO', 'MILILITRO');
