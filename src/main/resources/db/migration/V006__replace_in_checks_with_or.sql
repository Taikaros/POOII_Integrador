-- Corrige bug de H2 2.4.240 en CHECK (... IN (...)): ConditionInConstantSet retiene la
-- SessionLocal que ejecutó el DDL; cuando el pool rota esa conexión, futuros INSERT/UPDATE
-- fallan con [90098-240] "The database has been closed". Usar OR evita ConditionInConstantSet
-- manteniendo exactamente la misma regla de integridad.

ALTER TABLE taller DROP CONSTRAINT ck_taller_estado;

ALTER TABLE taller ADD CONSTRAINT ck_taller_estado
    CHECK (estado = 'ABIERTO' OR estado = 'CERRADO');

ALTER TABLE inscripcion DROP CONSTRAINT ck_inscripcion_estado;

ALTER TABLE inscripcion ADD CONSTRAINT ck_inscripcion_estado
    CHECK (estado = 'VIGENTE' OR estado = 'CANCELADA');
