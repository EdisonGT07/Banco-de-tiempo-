ALTER TABLE usuario
    ADD COLUMN foto_perfil_ruta VARCHAR(255),
    ADD COLUMN avatar_perfil VARCHAR(12)
        CHECK (avatar_perfil IN ('INICIALES', 'HOMBRE', 'MUJER'));
