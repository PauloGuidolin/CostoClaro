-- CostoClaro · Sprint 3: puestos de mano de obra (#13), gastos fijos (#14) y categorías de productos (#15)

CREATE TABLE puesto (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    empresa_id       BIGINT        NOT NULL,
    nombre           VARCHAR(100)  NOT NULL,
    costo_directo    BOOLEAN       NOT NULL DEFAULT FALSE,  -- TRUE = se cargó solo el costo hora
    sueldo_bruto     DECIMAL(14,2),
    cargas_sociales  DECIMAL(5,2),
    horas_mensuales  DECIMAL(8,2),
    costo_hora       DECIMAL(14,2) NOT NULL,
    activo           BOOLEAN       NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_puesto_empresa FOREIGN KEY (empresa_id) REFERENCES empresa (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX ix_puesto_empresa ON puesto (empresa_id, activo);

CREATE TABLE gasto_fijo (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    empresa_id  BIGINT        NOT NULL,
    periodo     CHAR(7)       NOT NULL,   -- formato AAAA-MM
    concepto    VARCHAR(120)  NOT NULL,
    categoria   VARCHAR(30)   NOT NULL,
    monto       DECIMAL(14,2) NOT NULL,
    CONSTRAINT fk_gasto_empresa FOREIGN KEY (empresa_id) REFERENCES empresa (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX ix_gasto_empresa_periodo ON gasto_fijo (empresa_id, periodo);

CREATE TABLE categoria_producto (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    empresa_id   BIGINT        NOT NULL,
    nombre       VARCHAR(80)   NOT NULL,
    descripcion  VARCHAR(200),
    activa       BOOLEAN       NOT NULL DEFAULT TRUE,
    CONSTRAINT uk_categoria_empresa_nombre UNIQUE (empresa_id, nombre),
    CONSTRAINT fk_categoria_empresa FOREIGN KEY (empresa_id) REFERENCES empresa (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
