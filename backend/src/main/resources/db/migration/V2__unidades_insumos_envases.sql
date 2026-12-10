-- CostoClaro · Sprint 2: unidades de medida (#34), insumos (#8, #9), historial de precios (#10) y envases (#12)

CREATE TABLE unidad_medida (
    id        BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre    VARCHAR(60)   NOT NULL,
    simbolo   VARCHAR(10)   NOT NULL,
    magnitud  VARCHAR(20)   NOT NULL,          -- MASA, VOLUMEN o CANTIDAD
    factor    DECIMAL(18,6) NOT NULL,          -- cuántas unidades base equivale 1 de esta unidad
    CONSTRAINT uk_unidad_simbolo UNIQUE (simbolo)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Unidades base: kg (masa), l (volumen) y u (cantidad)
INSERT INTO unidad_medida (nombre, simbolo, magnitud, factor) VALUES
    ('Kilogramo', 'kg',  'MASA',     1),
    ('Gramo',     'g',   'MASA',     0.001),
    ('Tonelada',  't',   'MASA',     1000),
    ('Litro',     'l',   'VOLUMEN',  1),
    ('Mililitro', 'ml',  'VOLUMEN',  0.001),
    ('Unidad',    'u',   'CANTIDAD', 1),
    ('Docena',    'doc', 'CANTIDAD', 12);

-- Insumos y envases comparten tabla (tipo INSUMO / ENVASE).
-- precio_compra, precio_unitario y fecha_precio son una copia del registro vigente de precio_insumo,
-- para listar rápido; el historial nunca se sobrescribe.
CREATE TABLE insumo (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    empresa_id          BIGINT        NOT NULL,
    tipo                VARCHAR(10)   NOT NULL,
    nombre              VARCHAR(120)  NOT NULL,
    categoria           VARCHAR(60),
    tipo_envase         VARCHAR(20),
    unidad_id           BIGINT        NOT NULL,   -- unidad de uso (en la que se cargan las recetas)
    unidad_compra       VARCHAR(60),              -- descripción libre, ej. "Cajón (20 kg)"
    cantidad_por_compra DECIMAL(14,4) NOT NULL DEFAULT 1,
    merma               DECIMAL(5,2)  NOT NULL DEFAULT 0,
    proveedor           VARCHAR(120),
    precio_compra       DECIMAL(14,2) NOT NULL,
    precio_unitario     DECIMAL(16,4) NOT NULL,
    fecha_precio        DATE          NOT NULL,
    activo              BOOLEAN       NOT NULL DEFAULT TRUE,
    fecha_alta          DATETIME(6)   NOT NULL,
    CONSTRAINT fk_insumo_empresa FOREIGN KEY (empresa_id) REFERENCES empresa (id),
    CONSTRAINT fk_insumo_unidad FOREIGN KEY (unidad_id) REFERENCES unidad_medida (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX ix_insumo_empresa_tipo ON insumo (empresa_id, tipo, activo);

CREATE TABLE precio_insumo (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    insumo_id       BIGINT        NOT NULL,
    precio_compra   DECIMAL(14,2) NOT NULL,
    precio_unitario DECIMAL(16,4) NOT NULL,
    fecha           DATE          NOT NULL,
    usuario_id      BIGINT,
    fecha_registro  DATETIME(6)   NOT NULL,
    CONSTRAINT fk_precio_insumo FOREIGN KEY (insumo_id) REFERENCES insumo (id),
    CONSTRAINT fk_precio_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX ix_precio_insumo_fecha ON precio_insumo (insumo_id, fecha);
