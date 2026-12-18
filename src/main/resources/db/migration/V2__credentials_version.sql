-- Versión de las credenciales: se incrementa al cambiar la contraseña maestra.
-- Los tokens llevan la versión con la que se emitieron; si no coincide, se rechazan.
ALTER TABLE users ADD COLUMN credentials_version INTEGER NOT NULL DEFAULT 0;
