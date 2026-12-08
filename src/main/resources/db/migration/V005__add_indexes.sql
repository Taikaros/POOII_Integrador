CREATE INDEX idx_inscripcion_taller_estado ON inscripcion (taller_id, estado);

CREATE INDEX idx_inscripcion_taller_doc_estado ON inscripcion (taller_id, documento, estado);

CREATE INDEX idx_inscripcion_estado_id ON inscripcion (estado, id);

CREATE INDEX idx_taller_fecha_inicio_id ON taller (fecha_inicio, id);

CREATE INDEX idx_taller_estado_limite_id ON taller (estado, fecha_limite, id);
