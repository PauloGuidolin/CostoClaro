-- Sprint 8: indicadores sectoriales (historia #30) y comparativa con el rubro (historia #31)

-- Tipos de producto comunes a todo el sector (las categorías son de cada empresa y no sirven para comparar).
-- Los administra el administrador del sistema; cada empresa elige el tipo en la ficha técnica.
CREATE TABLE producto_tipo (
    id      BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre  VARCHAR(80) NOT NULL,
    rubro   VARCHAR(80) NULL,
    activo  BOOLEAN     NOT NULL DEFAULT TRUE,
    orden   INT         NOT NULL DEFAULT 0,
    CONSTRAINT uq_producto_tipo_nombre UNIQUE (nombre)
) DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

INSERT INTO producto_tipo (nombre, rubro, orden) VALUES
    ('Duraznos en almíbar', 'Conservas y dulces', 1),
    ('Tomate triturado', 'Conservas y dulces', 2),
    ('Tomate entero pelado', 'Conservas y dulces', 3),
    ('Mermelada', 'Conservas y dulces', 4),
    ('Dulce de membrillo o batata', 'Conservas y dulces', 5),
    ('Pulpa de fruta', 'Conservas y dulces', 6),
    ('Ciruela desecada', 'Deshidratados y desecados', 10),
    ('Pasas de uva', 'Deshidratados y desecados', 11),
    ('Tomate deshidratado', 'Deshidratados y desecados', 12),
    ('Aceitunas en conserva', 'Olivícola y aceites', 20),
    ('Aceite de oliva', 'Olivícola y aceites', 21),
    ('Vino', 'Vitivinícola', 30),
    ('Mosto concentrado', 'Vitivinícola', 31),
    ('Chacinados frescos', 'Frigorífico y chacinados', 40),
    ('Chacinados secos', 'Frigorífico y chacinados', 41),
    ('Pan', 'Panificados y repostería', 50),
    ('Galletitas', 'Panificados y repostería', 51),
    ('Tortas y repostería', 'Panificados y repostería', 52),
    ('Quesos', 'Lácteos', 60),
    ('Dulce de leche', 'Lácteos', 61),
    ('Yogur', 'Lácteos', 62),
    ('Jugos', 'Bebidas', 70),
    ('Bebidas sin alcohol', 'Bebidas', 71),
    ('Caramelos y gomitas', 'Golosinas y confitería', 80),
    ('Chocolates y bombones', 'Golosinas y confitería', 81),
    ('Alfajores', 'Golosinas y confitería', 82),
    ('Otro', NULL, 99);

ALTER TABLE producto ADD COLUMN producto_tipo_id BIGINT NULL,
    ADD CONSTRAINT fk_producto_tipo FOREIGN KEY (producto_tipo_id) REFERENCES producto_tipo (id);

-- Criterio 8 de la historia #30: los indicadores de cada mes y rubro se guardan para ver su evolución.
-- "datos" es el JSON del DTO de indicadores (solo agregados: nunca datos de una empresa).
CREATE TABLE indicador_sectorial (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    periodo        CHAR(7)     NOT NULL,   -- yyyy-mm
    rubro          VARCHAR(80) NOT NULL,
    datos          MEDIUMTEXT  NOT NULL,
    fecha_calculo  DATETIME    NOT NULL,
    CONSTRAINT uq_indicador_periodo_rubro UNIQUE (periodo, rubro)
) DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- Criterio 6 de la historia #31: pedidos de asistencia que la empresa le hace al INTI.
CREATE TABLE solicitud_asistencia (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    empresa_id      BIGINT        NOT NULL,
    usuario_id      BIGINT        NOT NULL,
    tema            VARCHAR(150)  NOT NULL,
    mensaje         VARCHAR(2000) NOT NULL,
    estado          VARCHAR(15)   NOT NULL DEFAULT 'PENDIENTE',   -- PENDIENTE o ATENDIDA
    asesor_id       BIGINT        NULL,
    fecha           DATETIME      NOT NULL,
    fecha_atencion  DATETIME      NULL,
    CONSTRAINT fk_solicitud_empresa FOREIGN KEY (empresa_id) REFERENCES empresa (id),
    CONSTRAINT fk_solicitud_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id),
    CONSTRAINT fk_solicitud_asesor  FOREIGN KEY (asesor_id)  REFERENCES usuario (id),
    INDEX ix_solicitud_estado (estado, fecha)
) DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
