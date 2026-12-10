-- Sprint 8: asesoramiento del INTI (historias #28 y #29)

-- Historia #28: acceso de solo lectura que una empresa le da a un asesor
CREATE TABLE acceso_asesor (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    empresa_id        BIGINT      NOT NULL,
    asesor_id         BIGINT      NOT NULL,
    categoria_id      BIGINT      NULL,          -- NULL = todos los productos
    vigencia          DATE        NOT NULL,      -- último día con acceso
    incluye_gastos    BOOLEAN     NOT NULL DEFAULT TRUE,
    estado            VARCHAR(15) NOT NULL DEFAULT 'ACTIVO',  -- ACTIVO, REVOCADO o VENCIDO
    otorgado_por      BIGINT      NULL,
    fecha_alta        DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_baja        DATETIME    NULL,
    CONSTRAINT fk_acceso_empresa   FOREIGN KEY (empresa_id)   REFERENCES empresa (id),
    CONSTRAINT fk_acceso_asesor    FOREIGN KEY (asesor_id)    REFERENCES usuario (id),
    CONSTRAINT fk_acceso_categoria FOREIGN KEY (categoria_id) REFERENCES categoria_producto (id),
    CONSTRAINT fk_acceso_otorgante FOREIGN KEY (otorgado_por) REFERENCES usuario (id),
    INDEX ix_acceso_asesor_estado (asesor_id, estado),
    INDEX ix_acceso_empresa_estado (empresa_id, estado)
) DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- Historia #29: observaciones del asesor a la empresa
CREATE TABLE observacion (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    empresa_id       BIGINT       NOT NULL,
    asesor_id        BIGINT       NOT NULL,
    producto_id      BIGINT       NULL,          -- NULL = observación general
    tema             VARCHAR(20)  NOT NULL,
    texto            VARCHAR(2000) NOT NULL,
    estado           VARCHAR(15)  NOT NULL DEFAULT 'ABIERTA',  -- ABIERTA o ATENDIDA
    fecha            DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_atencion   DATETIME     NULL,
    CONSTRAINT fk_observacion_empresa  FOREIGN KEY (empresa_id)  REFERENCES empresa (id),
    CONSTRAINT fk_observacion_asesor   FOREIGN KEY (asesor_id)   REFERENCES usuario (id),
    CONSTRAINT fk_observacion_producto FOREIGN KEY (producto_id) REFERENCES producto (id),
    INDEX ix_observacion_empresa (empresa_id, fecha)
) DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
