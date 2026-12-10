-- Sprint 8: intervenciones e impacto de la asistencia técnica (historia #32)

-- Criterio 4: volumen anual de producción que informa la empresa (unidades de la presentación principal)
ALTER TABLE producto ADD COLUMN volumen_anual INT NULL;

CREATE TABLE intervencion (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    empresa_id     BIGINT        NOT NULL,
    asesor_id      BIGINT        NOT NULL,
    titulo         VARCHAR(150)  NOT NULL,
    tipo           VARCHAR(20)   NOT NULL,   -- PROCESO, ENERGIA, COSTOS, CALIDAD u OTRO
    descripcion    VARCHAR(3000) NULL,
    fecha_inicio   DATE          NOT NULL,
    fecha_fin      DATE          NOT NULL,
    fecha_alta     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_intervencion_empresa FOREIGN KEY (empresa_id) REFERENCES empresa (id),
    CONSTRAINT fk_intervencion_asesor  FOREIGN KEY (asesor_id)  REFERENCES usuario (id),
    INDEX ix_intervencion_empresa (empresa_id),
    INDEX ix_intervencion_asesor (asesor_id)
) DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- Criterio 2: línea de base de cada producto involucrado (presentación principal) a la fecha de inicio
CREATE TABLE intervencion_producto (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    intervencion_id  BIGINT        NOT NULL,
    producto_id      BIGINT        NOT NULL,
    presentacion_id  BIGINT        NULL,
    costo_base       DECIMAL(14,2) NULL,
    merma_base       DECIMAL(5,2)  NULL,
    kwh_base         DECIMAL(12,3) NULL,
    margen_base      DECIMAL(6,2)  NULL,
    CONSTRAINT fk_intprod_intervencion FOREIGN KEY (intervencion_id) REFERENCES intervencion (id) ON DELETE CASCADE,
    CONSTRAINT fk_intprod_producto     FOREIGN KEY (producto_id)     REFERENCES producto (id),
    CONSTRAINT uq_intprod UNIQUE (intervencion_id, producto_id)
) DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
