ALTER TABLE taller RENAME COLUMN fecha TO fecha_inicio;

ALTER TABLE taller ADD COLUMN fecha_limite DATE;

ALTER TABLE taller ADD COLUMN fecha_alta DATE;

-- Backfill válido para talleres existentes: el límite coincide con el inicio
-- y el alta queda un día antes, de modo que fecha_alta < fecha_limite <= fecha_inicio.
UPDATE taller
SET fecha_limite = fecha_inicio, fecha_alta = DATEADD('DAY', -1, fecha_inicio)
WHERE fecha_limite IS NULL AND fecha_alta IS NULL;

ALTER TABLE taller ALTER COLUMN fecha_limite SET NOT NULL;

ALTER TABLE taller ALTER COLUMN fecha_alta SET NOT NULL;

ALTER TABLE taller ADD CONSTRAINT ck_taller_fechas
    CHECK (fecha_alta < fecha_limite AND fecha_limite <= fecha_inicio);
