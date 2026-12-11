-- Enlaces de un solo uso enviados por email: recuperación de contraseña (historia #3, criterios 6 y 7, vence a los
-- 30 minutos) e invitación para que un usuario o asesor nuevo cree su contraseña (historias #7 y #33).
-- Se guarda el hash SHA-256 del enlace, nunca el enlace en sí.
CREATE TABLE token_usuario (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    usuario_id  BIGINT      NOT NULL,
    token_hash  CHAR(64)    NOT NULL,
    tipo        VARCHAR(20) NOT NULL,   -- RECUPERACION o INVITACION
    vence       DATETIME    NOT NULL,
    usado_en    DATETIME    NULL,
    fecha_alta  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_token_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id) ON DELETE CASCADE,
    CONSTRAINT uq_token_hash UNIQUE (token_hash),
    INDEX ix_token_usuario (usuario_id, tipo)
) DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- Historia #26, criterio 7: el administrador de empresa elige recibir el resumen diario de alertas por email.
ALTER TABLE usuario ADD COLUMN resumen_alertas BOOLEAN NOT NULL DEFAULT FALSE;
