-- Sprint 7: administración del sistema (historia #33)

-- Criterio 6: rubros administrables (antes eran una lista fija en el código)
CREATE TABLE rubro (
    id      BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre  VARCHAR(80) NOT NULL,
    activo  BOOLEAN     NOT NULL DEFAULT TRUE,
    orden   INT         NOT NULL DEFAULT 0,
    CONSTRAINT uq_rubro_nombre UNIQUE (nombre)
) DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

INSERT INTO rubro (nombre, orden) VALUES
    ('Conservas y dulces', 1),
    ('Deshidratados y desecados', 2),
    ('Olivícola y aceites', 3),
    ('Vitivinícola', 4),
    ('Frigorífico y chacinados', 5),
    ('Panificados y repostería', 6),
    ('Lácteos', 7),
    ('Bebidas', 8),
    ('Golosinas y confitería', 9),
    ('Otro rubro alimenticio', 10);

-- Rubros que ya usan empresas existentes y no estaban en la lista
INSERT INTO rubro (nombre, orden)
SELECT DISTINCT e.rubro, 50 FROM empresa e WHERE e.rubro NOT IN (SELECT nombre FROM rubro);

-- Criterio 4: especialidad del asesor técnico
ALTER TABLE usuario ADD COLUMN especialidad VARCHAR(100) NULL;
