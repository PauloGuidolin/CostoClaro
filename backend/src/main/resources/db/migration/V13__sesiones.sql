-- Historia #4, criterio 5: al cerrar sesión el token queda invalidado (se guarda su identificador hasta que vence).
CREATE TABLE token_revocado (
    jti    CHAR(36) NOT NULL PRIMARY KEY,
    vence  DATETIME NOT NULL,
    INDEX ix_token_revocado_vence (vence)
) DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- Historia #5, criterio 5: al cambiar la contraseña se cierran las demás sesiones. Cada token lleva la versión de
-- sesión del usuario; al cambiar la contraseña la versión aumenta y los tokens anteriores dejan de valer.
ALTER TABLE usuario ADD COLUMN version_sesion INT NOT NULL DEFAULT 0;
