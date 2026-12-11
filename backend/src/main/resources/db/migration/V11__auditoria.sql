-- Auditoría (historia #6 criterio 5 y requerimiento no funcional de auditoría): cambios de parámetros y recetas
-- con usuario, fecha, valor anterior y valor nuevo. El nombre del usuario se copia para que el registro
-- se siga leyendo aunque el usuario se dé de baja.
CREATE TABLE auditoria (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    empresa_id      BIGINT        NOT NULL,
    usuario_id      BIGINT        NULL,
    usuario_nombre  VARCHAR(120)  NOT NULL,
    entidad         VARCHAR(30)   NOT NULL,   -- PARAMETROS o RECETA
    referencia      VARCHAR(150)  NOT NULL,   -- campo o producto modificado
    accion          VARCHAR(30)   NOT NULL,
    valor_anterior  VARCHAR(2000) NULL,
    valor_nuevo     VARCHAR(2000) NULL,
    fecha           DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_auditoria_empresa FOREIGN KEY (empresa_id) REFERENCES empresa (id),
    CONSTRAINT fk_auditoria_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id),
    INDEX ix_auditoria_empresa_fecha (empresa_id, fecha)
) DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
