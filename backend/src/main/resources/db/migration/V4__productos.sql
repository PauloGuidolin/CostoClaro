-- CostoClaro · Sprint 4: productos (#16) y ficha técnica en 4 pasos (#17–#20)
-- Los campos "costo_*" y "precio_sugerido" son resultados del motor de costeo guardados para listar rápido;
-- se recalculan cuando cambia un insumo, envase, puesto, gasto fijo o parámetro de la empresa.

CREATE TABLE producto (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    empresa_id              BIGINT        NOT NULL,
    categoria_id            BIGINT        NOT NULL,
    nombre                  VARCHAR(120)  NOT NULL,
    tipo                    VARCHAR(15)   NOT NULL,              -- TERMINADO o SEMIELABORADO
    codigo                  VARCHAR(30),
    rendimiento             DECIMAL(14,4) NOT NULL,
    unidad_rendimiento      VARCHAR(60)   NOT NULL,              -- texto libre, ej. "frascos de 454 g"
    unidad_id               BIGINT,                              -- obligatoria en semielaborados (para usarlos como ingrediente)
    merma_proceso           DECIMAL(5,2)  NOT NULL DEFAULT 0,
    descripcion             VARCHAR(500),
    kwh                     DECIMAL(12,3) NOT NULL DEFAULT 0,
    gas_m3                  DECIMAL(12,3) NOT NULL DEFAULT 0,
    margen                  DECIMAL(5,2),
    iva                     DECIMAL(5,2),
    estado                  VARCHAR(10)   NOT NULL,              -- BORRADOR, ACTIVO o INACTIVO
    -- resultados del costeo
    costo_materia_prima     DECIMAL(16,2),
    costo_mano_obra         DECIMAL(16,2),
    costo_energia           DECIMAL(16,2),
    costo_directo_lote      DECIMAL(16,2),
    unidades_utiles         INT,
    costo_directo_unitario  DECIMAL(16,4),
    costo_indirecto_unitario DECIMAL(16,4),
    costo_unitario          DECIMAL(16,4),                       -- por unidad de rendimiento, sin envase
    fecha_calculo           DATETIME(6),
    fecha_alta              DATETIME(6)   NOT NULL,
    CONSTRAINT fk_producto_empresa FOREIGN KEY (empresa_id) REFERENCES empresa (id),
    CONSTRAINT fk_producto_categoria FOREIGN KEY (categoria_id) REFERENCES categoria_producto (id),
    CONSTRAINT fk_producto_unidad FOREIGN KEY (unidad_id) REFERENCES unidad_medida (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX ix_producto_empresa ON producto (empresa_id, estado);

-- Ingrediente: un insumo o un producto semielaborado (uno de los dos)
CREATE TABLE ingrediente_receta (
    id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
    producto_id        BIGINT        NOT NULL,
    insumo_id          BIGINT,
    semielaborado_id   BIGINT,
    cantidad           DECIMAL(16,6) NOT NULL,   -- en la unidad de uso del insumo / semielaborado
    cantidad_ingresada DECIMAL(16,6) NOT NULL,   -- tal como la cargó el usuario
    unidad_ingresada_id BIGINT       NOT NULL,
    orden              INT           NOT NULL DEFAULT 0,
    CONSTRAINT fk_ingr_producto FOREIGN KEY (producto_id) REFERENCES producto (id) ON DELETE CASCADE,
    CONSTRAINT fk_ingr_insumo FOREIGN KEY (insumo_id) REFERENCES insumo (id),
    CONSTRAINT fk_ingr_semi FOREIGN KEY (semielaborado_id) REFERENCES producto (id),
    CONSTRAINT fk_ingr_unidad FOREIGN KEY (unidad_ingresada_id) REFERENCES unidad_medida (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE mano_obra_receta (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    producto_id  BIGINT        NOT NULL,
    puesto_id    BIGINT        NOT NULL,
    horas        DECIMAL(10,2) NOT NULL,
    CONSTRAINT fk_mor_producto FOREIGN KEY (producto_id) REFERENCES producto (id) ON DELETE CASCADE,
    CONSTRAINT fk_mor_puesto FOREIGN KEY (puesto_id) REFERENCES puesto (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE presentacion (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    producto_id      BIGINT        NOT NULL,
    nombre           VARCHAR(80)   NOT NULL,
    factor           DECIMAL(12,4) NOT NULL DEFAULT 1,   -- unidades de rendimiento que contiene
    orden            INT           NOT NULL DEFAULT 0,
    -- resultados del costeo
    costo_envase     DECIMAL(16,2),
    costo_total      DECIMAL(16,2),
    precio_sugerido  DECIMAL(16,2),
    precio_venta     DECIMAL(16,2),                     -- precio sin IVA vigente (se fija al guardar la ficha)
    CONSTRAINT fk_present_producto FOREIGN KEY (producto_id) REFERENCES producto (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE envase_presentacion (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    presentacion_id  BIGINT        NOT NULL,
    envase_id        BIGINT        NOT NULL,
    cantidad         DECIMAL(10,3) NOT NULL,
    CONSTRAINT fk_envp_present FOREIGN KEY (presentacion_id) REFERENCES presentacion (id) ON DELETE CASCADE,
    CONSTRAINT fk_envp_envase FOREIGN KEY (envase_id) REFERENCES insumo (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
