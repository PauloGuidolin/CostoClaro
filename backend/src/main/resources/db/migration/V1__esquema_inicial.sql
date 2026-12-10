-- CostoClaro · Esquema inicial (Sprint 1): empresas, parámetros de costeo y usuarios

CREATE TABLE empresa (
    id                     BIGINT AUTO_INCREMENT PRIMARY KEY,
    razon_social           VARCHAR(150) NOT NULL,
    cuit                   VARCHAR(11)  NOT NULL,
    rubro                  VARCHAR(60)  NOT NULL,
    condicion_iva          VARCHAR(40)  NOT NULL DEFAULT 'RESPONSABLE_INSCRIPTO',
    domicilio              VARCHAR(200),
    localidad              VARCHAR(100) NOT NULL,
    participa_indicadores  BOOLEAN      NOT NULL DEFAULT FALSE,
    activa                 BOOLEAN      NOT NULL DEFAULT TRUE,
    fecha_alta             DATETIME(6)  NOT NULL,
    CONSTRAINT uk_empresa_cuit UNIQUE (cuit)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE parametros_costeo (
    id                       BIGINT AUTO_INCREMENT PRIMARY KEY,
    empresa_id               BIGINT        NOT NULL,
    precio_kwh               DECIMAL(14,4) NOT NULL DEFAULT 0,
    precio_m3_gas            DECIMAL(14,4) NOT NULL DEFAULT 0,
    iva_defecto              DECIMAL(5,2)  NOT NULL DEFAULT 21,
    margen_minimo            DECIMAL(5,2)  NOT NULL DEFAULT 20,
    horas_mo_mes             DECIMAL(10,2) NOT NULL DEFAULT 160,
    dias_desactualizado      INT           NOT NULL DEFAULT 60,
    criterio_prorrateo       VARCHAR(30)   NOT NULL DEFAULT 'HORAS_MO',
    CONSTRAINT uk_parametros_empresa UNIQUE (empresa_id),
    CONSTRAINT fk_parametros_empresa FOREIGN KEY (empresa_id) REFERENCES empresa (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE usuario (
    id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
    empresa_id         BIGINT,
    nombre             VARCHAR(120) NOT NULL,
    email              VARCHAR(150) NOT NULL,
    password_hash      VARCHAR(100) NOT NULL,
    telefono           VARCHAR(40),
    rol                VARCHAR(30)  NOT NULL,
    organismo          VARCHAR(120),
    activo             BOOLEAN      NOT NULL DEFAULT TRUE,
    intentos_fallidos  INT          NOT NULL DEFAULT 0,
    bloqueado_hasta    DATETIME(6),
    fecha_alta         DATETIME(6)  NOT NULL,
    CONSTRAINT uk_usuario_email UNIQUE (email),
    CONSTRAINT fk_usuario_empresa FOREIGN KEY (empresa_id) REFERENCES empresa (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX ix_usuario_empresa ON usuario (empresa_id);
