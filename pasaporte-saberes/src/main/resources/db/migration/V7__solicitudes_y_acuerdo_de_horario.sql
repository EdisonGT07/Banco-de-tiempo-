ALTER TABLE sesion
    ALTER COLUMN inicia_en DROP NOT NULL,
    DROP CONSTRAINT ck_sesion_estado,
    ADD CONSTRAINT ck_sesion_estado
        CHECK (estado IN ('SOLICITADA', 'HORARIO_PROPUESTO', 'PROGRAMADA',
                          'RESERVADA', 'EN_CURSO', 'PENDIENTE_CONFIRMACION',
                          'COMPLETADA', 'CANCELADA', 'NO_ASISTIO', 'EXPIRADA',
                          'DISPUTADA', 'RESUELTA')),
    ADD CONSTRAINT ck_sesion_inicio_solicitud
        CHECK ((estado = 'SOLICITADA' AND inicia_en IS NULL)
               OR (estado <> 'SOLICITADA'
                   AND (inicia_en IS NOT NULL OR estado = 'CANCELADA')));

CREATE INDEX ix_sesion_solicitudes
    ON sesion (aprendiz_id, estado, creada_en)
    WHERE estado IN ('SOLICITADA', 'HORARIO_PROPUESTO');
