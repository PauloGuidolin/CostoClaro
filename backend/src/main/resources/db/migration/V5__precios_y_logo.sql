-- CostoClaro · Sprint 5: hoja de costos (#21), formación de precio (#22) y lista de precios (#23)

-- Logo de la empresa para los PDF y Excel exportados
ALTER TABLE empresa
    ADD COLUMN logo      MEDIUMBLOB  NULL,
    ADD COLUMN logo_tipo VARCHAR(30) NULL;

-- Precio vigente de cada presentación (copia del último registro de precio_producto)
ALTER TABLE presentacion
    ADD COLUMN precio_mayorista    DECIMAL(16,2) NULL,
    ADD COLUMN fecha_precio        DATE          NULL,
    ADD COLUMN margen_precio       DECIMAL(5,2)  NULL,
    ADD COLUMN descuento_mayorista DECIMAL(5,2)  NULL,
    ADD COLUMN redondeo            VARCHAR(10)   NULL;

-- Historial de precios de venta: nunca se sobrescribe, se agrega un registro por cada precio vigente
CREATE TABLE precio_producto (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    presentacion_id     BIGINT        NOT NULL,
    costo_total         DECIMAL(16,2) NOT NULL,
    margen              DECIMAL(5,2)  NOT NULL,
    descuento_mayorista DECIMAL(5,2)  NOT NULL DEFAULT 0,
    redondeo            VARCHAR(10)   NOT NULL,               -- SIN, DECENA o CENTENA
    precio_minorista    DECIMAL(16,2) NOT NULL,               -- sin IVA
    precio_mayorista    DECIMAL(16,2) NOT NULL,               -- sin IVA
    iva                 DECIMAL(5,2)  NOT NULL,
    fecha               DATE          NOT NULL,
    usuario_id          BIGINT        NULL,                   -- null si lo registró el sistema
    fecha_registro      DATETIME(6)   NOT NULL,
    CONSTRAINT fk_precio_prod_presentacion FOREIGN KEY (presentacion_id) REFERENCES presentacion (id) ON DELETE CASCADE,
    CONSTRAINT fk_precio_prod_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX ix_precio_producto ON precio_producto (presentacion_id, fecha);

-- Las presentaciones que ya tenían precio (Sprint 4) pasan al historial como primer registro
UPDATE presentacion pr JOIN producto p ON p.id = pr.producto_id
   SET pr.fecha_precio = DATE(COALESCE(p.fecha_calculo, p.fecha_alta)),
       pr.margen_precio = COALESCE(p.margen, 0),
       pr.descuento_mayorista = 0,
       pr.redondeo = 'SIN',
       pr.precio_mayorista = pr.precio_venta
 WHERE pr.precio_venta IS NOT NULL;

INSERT INTO precio_producto (presentacion_id, costo_total, margen, descuento_mayorista, redondeo, precio_minorista,
                             precio_mayorista, iva, fecha, usuario_id, fecha_registro)
SELECT pr.id, COALESCE(pr.costo_total, 0), pr.margen_precio, 0, 'SIN', pr.precio_venta, pr.precio_venta,
       COALESCE(p.iva, 21), pr.fecha_precio, NULL, NOW(6)
  FROM presentacion pr JOIN producto p ON p.id = pr.producto_id
 WHERE pr.precio_venta IS NOT NULL;
