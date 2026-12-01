-- Registra la trazabilidad de cancelaciones, inasistencias, espacios prioritarios
-- y resoluciones administrativas sin modificar migraciones ya aplicadas.

ALTER TABLE sesion
    ADD COLUMN cancelada_en TIMESTAMPTZ,
    ADD COLUMN cancelada_por_id BIGINT REFERENCES persona (usuario_id),
    ADD COLUMN inasistencia_reportada_en TIMESTAMPTZ,
    ADD COLUMN estado_previo_disputa VARCHAR(24),
    ADD COLUMN prioritaria BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN sesion_origen_id BIGINT REFERENCES sesion (id),
    ADD COLUMN resuelto_por_admin_id BIGINT REFERENCES administrador (usuario_id);

UPDATE sesion
SET inasistencia_reportada_en = inicia_en + INTERVAL '30 minutes'
WHERE estado = 'NO_ASISTIO' AND inasistente IS NOT NULL;

UPDATE sesion s
SET estado_previo_disputa = CASE
    WHEN s.fin_conf_tutor_en IS NOT NULL OR s.fin_conf_apr_en IS NOT NULL
        THEN 'PENDIENTE_CONFIRMACION'
    WHEN EXISTS (
        SELECT 1
        FROM evidencia e
        WHERE e.sesion_id = s.id AND e.usado_en IS NOT NULL
    ) THEN 'EN_CURSO'
    ELSE 'RESERVADA'
END
WHERE s.estado = 'DISPUTADA';

DO $$
DECLARE
    restriccion RECORD;
BEGIN
    FOR restriccion IN
        SELECT conname
        FROM pg_constraint
        WHERE conrelid = 'sesion'::regclass
          AND contype = 'c'
          AND pg_get_constraintdef(oid) LIKE '%PROGRAMADA%'
          AND pg_get_constraintdef(oid) LIKE '%DISPUTADA%'
    LOOP
        EXECUTE format('ALTER TABLE sesion DROP CONSTRAINT %I', restriccion.conname);
    END LOOP;

    FOR restriccion IN
        SELECT conname
        FROM pg_constraint
        WHERE conrelid = 'sesion'::regclass
          AND contype = 'c'
          AND pg_get_constraintdef(oid) LIKE '%fin_conf_tutor_en%'
          AND pg_get_constraintdef(oid) LIKE '%COMPLETADA%'
    LOOP
        EXECUTE format('ALTER TABLE sesion DROP CONSTRAINT %I', restriccion.conname);
    END LOOP;
END;
$$;

ALTER TABLE sesion
    ADD CONSTRAINT ck_sesion_estado
        CHECK (estado IN ('PROGRAMADA', 'RESERVADA', 'EN_CURSO',
                          'PENDIENTE_CONFIRMACION', 'COMPLETADA', 'CANCELADA',
                          'NO_ASISTIO', 'EXPIRADA', 'DISPUTADA', 'RESUELTA')),
    ADD CONSTRAINT ck_sesion_completada
        CHECK (estado <> 'COMPLETADA'
               OR (resuelto_por_admin_id IS NOT NULL
                   OR (fin_conf_tutor_en IS NOT NULL AND fin_conf_apr_en IS NOT NULL))),
    ADD CONSTRAINT ck_sesion_inasistencia_reportada
        CHECK (estado <> 'NO_ASISTIO'
               OR (inasistente IS NOT NULL AND inasistencia_reportada_en IS NOT NULL)),
    ADD CONSTRAINT ck_sesion_estado_previo_disputa
        CHECK ((estado = 'DISPUTADA') = (estado_previo_disputa IS NOT NULL)),
    ADD CONSTRAINT ck_sesion_origen_prioritaria
        CHECK (prioritaria = (sesion_origen_id IS NOT NULL));

CREATE UNIQUE INDEX uq_sesion_origen_prioritaria
    ON sesion (sesion_origen_id)
    WHERE sesion_origen_id IS NOT NULL;

CREATE INDEX ix_sesion_prioritaria
    ON sesion (prioritaria, estado, inicia_en);

ALTER TABLE reporte
    ADD COLUMN resolucion VARCHAR(24),
    ADD COLUMN motivo_resolucion TEXT,
    ADD COLUMN horas_reconocidas NUMERIC(8,2),
    ADD COLUMN resuelto_en TIMESTAMPTZ,
    ADD CONSTRAINT ck_reporte_resolucion
        CHECK (resolucion IS NULL OR resolucion IN
               ('COMPLETAR', 'CANCELAR_LIBERAR', 'AJUSTAR_HORAS',
                'DESCARTAR_REANUDAR')),
    ADD CONSTRAINT ck_reporte_horas_reconocidas
        CHECK ((resolucion = 'AJUSTAR_HORAS' AND horas_reconocidas IS NOT NULL)
               OR (resolucion IS DISTINCT FROM 'AJUSTAR_HORAS'
                   AND horas_reconocidas IS NULL)),
    ADD CONSTRAINT ck_reporte_auditoria_resolucion
        CHECK ((resolucion IS NULL AND motivo_resolucion IS NULL AND resuelto_en IS NULL)
               OR (resolucion IS NOT NULL AND motivo_resolucion IS NOT NULL
                   AND length(btrim(motivo_resolucion)) > 0 AND resuelto_en IS NOT NULL));

ALTER TABLE transaccion
    ADD COLUMN reporte_id BIGINT REFERENCES reporte (id),
    ADD COLUMN administrador_id BIGINT REFERENCES administrador (usuario_id),
    ADD COLUMN motivo_auditoria TEXT,
    ADD CONSTRAINT ck_transaccion_auditoria_reporte
        CHECK ((reporte_id IS NULL AND administrador_id IS NULL AND motivo_auditoria IS NULL)
               OR (reporte_id IS NOT NULL AND administrador_id IS NOT NULL
                   AND motivo_auditoria IS NOT NULL
                   AND length(btrim(motivo_auditoria)) > 0));

CREATE INDEX ix_transaccion_reporte ON transaccion (reporte_id);
