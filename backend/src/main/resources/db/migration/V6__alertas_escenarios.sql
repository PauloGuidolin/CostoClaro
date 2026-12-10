-- Sprint 6: alertas (historia #26), escenarios del simulador (#25) y margen promedio mensual para el panel (#24)

CREATE TABLE alerta (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    empresa_id       BIGINT       NOT NULL,
    tipo             VARCHAR(30)  NOT NULL,              -- MARGEN, PRECIO_DESACTUALIZADO, ASESORAMIENTO
    estado           VARCHAR(15)  NOT NULL DEFAULT 'NUEVA', -- NUEVA, LEIDA, RESUELTA
    clave            VARCHAR(60)  NOT NULL,              -- evita duplicados: una alerta abierta por causa (ej. MARGEN:12)
    mensaje          VARCHAR(500) NOT NULL,
    producto_id      BIGINT       NULL,
    insumo_id        BIGINT       NULL,
    ruta             VARCHAR(150) NULL,                  -- pantalla a la que lleva la alerta (criterio 6)
    fecha            DATETIME     NOT NULL,
    fecha_resolucion DATETIME     NULL,
    CONSTRAINT fk_alerta_empresa FOREIGN KEY (empresa_id) REFERENCES empresa (id),
    CONSTRAINT fk_alerta_producto FOREIGN KEY (producto_id) REFERENCES producto (id) ON DELETE CASCADE,
    CONSTRAINT fk_alerta_insumo FOREIGN KEY (insumo_id) REFERENCES insumo (id) ON DELETE CASCADE,
    INDEX ix_alerta_empresa_estado (empresa_id, estado),
    INDEX ix_alerta_clave (empresa_id, clave)
);

CREATE TABLE escenario (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    empresa_id  BIGINT       NOT NULL,
    nombre      VARCHAR(100) NOT NULL,
    variables   TEXT         NOT NULL,  -- JSON con las variables simuladas
    usuario_id  BIGINT       NULL,
    fecha       DATETIME     NOT NULL,
    CONSTRAINT fk_escenario_empresa FOREIGN KEY (empresa_id) REFERENCES empresa (id),
    CONSTRAINT fk_escenario_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id),
    CONSTRAINT uq_escenario_nombre UNIQUE (empresa_id, nombre)
);

CREATE TABLE margen_mensual (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    empresa_id       BIGINT       NOT NULL,
    periodo          CHAR(7)      NOT NULL,  -- yyyy-MM
    margen_promedio  DECIMAL(6,2) NOT NULL,
    CONSTRAINT fk_margen_mensual_empresa FOREIGN KEY (empresa_id) REFERENCES empresa (id),
    CONSTRAINT uq_margen_mensual UNIQUE (empresa_id, periodo)
);
