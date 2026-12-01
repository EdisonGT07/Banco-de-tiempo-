ALTER TABLE reporte
    ALTER COLUMN autor_id DROP NOT NULL,
    ADD COLUMN automatico BOOLEAN NOT NULL DEFAULT FALSE,
    ADD CONSTRAINT ck_reporte_origen_automatico
        CHECK ((automatico AND autor_id IS NULL)
               OR (NOT automatico AND autor_id IS NOT NULL));

CREATE INDEX ix_sesion_confirmacion_pendiente
    ON sesion (estado, fin_conf_tutor_en, fin_conf_apr_en);
