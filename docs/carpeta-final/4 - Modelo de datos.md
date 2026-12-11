# 4. Modelo de datos

Base de datos MySQL 8 con **29 tablas**, creadas por las migraciones Flyway V1 a V13 (`backend/src/main/resources/db/migration`). Este documento se generó desde el esquema real de la base (`information_schema`), así que coincide exactamente con lo instalado.

Reglas generales del modelo:

- **Multiempresa:** toda tabla con datos de negocio tiene `empresa_id`; el backend filtra siempre por la empresa de la sesión y nunca por un dato que mande el navegador.
- **Historial, no sobrescritura:** los precios de insumos, envases y productos se guardan como filas nuevas con fecha (`precio_insumo`, `precio_producto`).
- **Importes** en `DECIMAL` (nunca de punto flotante) y porcentajes guardados de 0 a 100.
- **Bajas lógicas:** insumos, productos, puestos, usuarios y categorías se desactivan (`activo`) en lugar de borrarse, para no perder la historia.

## Diagrama entidad-relación

Relaciones principales (GitHub dibuja el diagrama; las columnas completas están en las tablas de abajo).

```mermaid
erDiagram
    empresa ||--o{ parametros_costeo : "empresa_id"
    empresa |o--o{ usuario : "empresa_id"
    usuario ||--o{ token_usuario : "usuario_id"
    empresa ||--o{ auditoria : "empresa_id"
    usuario |o--o{ auditoria : "usuario_id"
    empresa ||--o{ insumo : "empresa_id"
    unidad_medida ||--o{ insumo : "unidad_id"
    insumo ||--o{ precio_insumo : "insumo_id"
    usuario |o--o{ precio_insumo : "usuario_id"
    empresa ||--o{ puesto : "empresa_id"
    empresa ||--o{ gasto_fijo : "empresa_id"
    empresa ||--o{ categoria_producto : "empresa_id"
    categoria_producto ||--o{ producto : "categoria_id"
    empresa ||--o{ producto : "empresa_id"
    producto_tipo |o--o{ producto : "producto_tipo_id"
    unidad_medida |o--o{ producto : "unidad_id"
    insumo |o--o{ ingrediente_receta : "insumo_id"
    producto ||--o{ ingrediente_receta : "producto_id"
    producto |o--o{ ingrediente_receta : "semielaborado_id"
    unidad_medida ||--o{ ingrediente_receta : "unidad_ingresada_id"
    producto ||--o{ mano_obra_receta : "producto_id"
    puesto ||--o{ mano_obra_receta : "puesto_id"
    producto ||--o{ presentacion : "producto_id"
    insumo ||--o{ envase_presentacion : "envase_id"
    presentacion ||--o{ envase_presentacion : "presentacion_id"
    presentacion ||--o{ precio_producto : "presentacion_id"
    usuario |o--o{ precio_producto : "usuario_id"
    empresa ||--o{ alerta : "empresa_id"
    insumo |o--o{ alerta : "insumo_id"
    producto |o--o{ alerta : "producto_id"
    empresa ||--o{ escenario : "empresa_id"
    usuario |o--o{ escenario : "usuario_id"
    empresa ||--o{ margen_mensual : "empresa_id"
    usuario ||--o{ acceso_asesor : "asesor_id"
    categoria_producto |o--o{ acceso_asesor : "categoria_id"
    empresa ||--o{ acceso_asesor : "empresa_id"
    usuario |o--o{ acceso_asesor : "otorgado_por"
    usuario ||--o{ observacion : "asesor_id"
    empresa ||--o{ observacion : "empresa_id"
    producto |o--o{ observacion : "producto_id"
    usuario |o--o{ solicitud_asistencia : "asesor_id"
    empresa ||--o{ solicitud_asistencia : "empresa_id"
    usuario ||--o{ solicitud_asistencia : "usuario_id"
    usuario ||--o{ intervencion : "asesor_id"
    empresa ||--o{ intervencion : "empresa_id"
    intervencion ||--o{ intervencion_producto : "intervencion_id"
    producto ||--o{ intervencion_producto : "producto_id"
```

## Empresas, usuarios y seguridad

Multiempresa: cada dato de negocio tiene `empresa_id`.

### `empresa`

Empresa cliente (razón social, CUIT, rubro, logo, participación sectorial, estado).

| Columna | Tipo | Nulo | Clave | Referencia |
|---|---|---|---|---|
| `id` | bigint | no | PK |  |
| `razon_social` | varchar(150) | no |  |  |
| `cuit` | varchar(11) | no | Única |  |
| `rubro` | varchar(60) | no |  |  |
| `condicion_iva` | varchar(40) | no |  |  |
| `domicilio` | varchar(200) | sí |  |  |
| `localidad` | varchar(100) | no |  |  |
| `participa_indicadores` | tinyint(1) | no |  |  |
| `activa` | tinyint(1) | no |  |  |
| `fecha_alta` | datetime(6) | no |  |  |
| `logo` | mediumblob | sí |  |  |
| `logo_tipo` | varchar(30) | sí |  |  |

### `parametros_costeo`

Parámetros de costeo de cada empresa: margen objetivo y mínimo, IVA, horas productivas, energía.

| Columna | Tipo | Nulo | Clave | Referencia |
|---|---|---|---|---|
| `id` | bigint | no | PK |  |
| `empresa_id` | bigint | no | FK | empresa |
| `precio_kwh` | decimal(14,4) | no |  |  |
| `precio_m3_gas` | decimal(14,4) | no |  |  |
| `iva_defecto` | decimal(5,2) | no |  |  |
| `margen_minimo` | decimal(5,2) | no |  |  |
| `horas_mo_mes` | decimal(10,2) | no |  |  |
| `dias_desactualizado` | int | no |  |  |
| `criterio_prorrateo` | varchar(30) | no |  |  |

### `usuario`

Usuarios de las empresas, asesores del INTI y administradores del sistema, con su rol.

| Columna | Tipo | Nulo | Clave | Referencia |
|---|---|---|---|---|
| `id` | bigint | no | PK |  |
| `empresa_id` | bigint | sí | FK | empresa |
| `nombre` | varchar(120) | no |  |  |
| `email` | varchar(150) | no | Única |  |
| `password_hash` | varchar(100) | no |  |  |
| `telefono` | varchar(40) | sí |  |  |
| `rol` | varchar(30) | no |  |  |
| `organismo` | varchar(120) | sí |  |  |
| `activo` | tinyint(1) | no |  |  |
| `intentos_fallidos` | int | no |  |  |
| `bloqueado_hasta` | datetime(6) | sí |  |  |
| `fecha_alta` | datetime(6) | no |  |  |
| `especialidad` | varchar(100) | sí |  |  |
| `resumen_alertas` | tinyint(1) | no |  |  |
| `version_sesion` | int | no |  |  |

### `rubro`

Rubros de las empresas (los administra el administrador del sistema).

| Columna | Tipo | Nulo | Clave | Referencia |
|---|---|---|---|---|
| `id` | bigint | no | PK |  |
| `nombre` | varchar(80) | no | Única |  |
| `activo` | tinyint(1) | no |  |  |
| `orden` | int | no |  |  |

### `token_usuario`

Enlaces de recuperación de contraseña e invitación (solo se guarda el hash SHA-256).

| Columna | Tipo | Nulo | Clave | Referencia |
|---|---|---|---|---|
| `id` | bigint | no | PK |  |
| `usuario_id` | bigint | no | FK | usuario |
| `token_hash` | char(64) | no | Única |  |
| `tipo` | varchar(20) | no |  |  |
| `vence` | datetime | no |  |  |
| `usado_en` | datetime | sí |  |  |
| `fecha_alta` | datetime | no |  |  |

### `token_revocado`

Sesiones cerradas cuyo token todavía no venció.

| Columna | Tipo | Nulo | Clave | Referencia |
|---|---|---|---|---|
| `jti` | char(36) | no | PK |  |
| `vence` | datetime | no | Índice |  |

### `auditoria`

Registro de cambios: usuario, fecha, valor anterior y nuevo.

| Columna | Tipo | Nulo | Clave | Referencia |
|---|---|---|---|---|
| `id` | bigint | no | PK |  |
| `empresa_id` | bigint | no | FK | empresa |
| `usuario_id` | bigint | sí | FK | usuario |
| `usuario_nombre` | varchar(120) | no |  |  |
| `entidad` | varchar(30) | no |  |  |
| `referencia` | varchar(150) | no |  |  |
| `accion` | varchar(30) | no |  |  |
| `valor_anterior` | varchar(2000) | sí |  |  |
| `valor_nuevo` | varchar(2000) | sí |  |  |
| `fecha` | datetime | no |  |  |

## Insumos, envases y costos indirectos

Los precios nunca se sobrescriben: cada cambio agrega una fila con fecha.

### `unidad_medida`

Unidades de medida con su magnitud y factor de conversión.

| Columna | Tipo | Nulo | Clave | Referencia |
|---|---|---|---|---|
| `id` | bigint | no | PK |  |
| `nombre` | varchar(60) | no |  |  |
| `simbolo` | varchar(10) | no | Única |  |
| `magnitud` | varchar(20) | no |  |  |
| `factor` | decimal(18,6) | no |  |  |

### `insumo`

Materias primas (INSUMO) y envases (ENVASE) con su precio vigente.

| Columna | Tipo | Nulo | Clave | Referencia |
|---|---|---|---|---|
| `id` | bigint | no | PK |  |
| `empresa_id` | bigint | no | FK | empresa |
| `tipo` | varchar(10) | no |  |  |
| `nombre` | varchar(120) | no |  |  |
| `categoria` | varchar(60) | sí |  |  |
| `tipo_envase` | varchar(20) | sí |  |  |
| `unidad_id` | bigint | no | FK | unidad_medida |
| `unidad_compra` | varchar(60) | sí |  |  |
| `cantidad_por_compra` | decimal(14,4) | no |  |  |
| `merma` | decimal(5,2) | no |  |  |
| `proveedor` | varchar(120) | sí |  |  |
| `precio_compra` | decimal(14,2) | no |  |  |
| `precio_unitario` | decimal(16,4) | no |  |  |
| `fecha_precio` | date | no |  |  |
| `activo` | tinyint(1) | no |  |  |
| `fecha_alta` | datetime(6) | no |  |  |

### `precio_insumo`

Historial de precios de cada insumo o envase.

| Columna | Tipo | Nulo | Clave | Referencia |
|---|---|---|---|---|
| `id` | bigint | no | PK |  |
| `insumo_id` | bigint | no | FK | insumo |
| `precio_compra` | decimal(14,2) | no |  |  |
| `precio_unitario` | decimal(16,4) | no |  |  |
| `fecha` | date | no |  |  |
| `usuario_id` | bigint | sí | FK | usuario |
| `fecha_registro` | datetime(6) | no |  |  |

### `puesto`

Puestos de mano de obra con su costo hora.

| Columna | Tipo | Nulo | Clave | Referencia |
|---|---|---|---|---|
| `id` | bigint | no | PK |  |
| `empresa_id` | bigint | no | FK | empresa |
| `nombre` | varchar(100) | no |  |  |
| `costo_directo` | tinyint(1) | no |  |  |
| `sueldo_bruto` | decimal(14,2) | sí |  |  |
| `cargas_sociales` | decimal(5,2) | sí |  |  |
| `horas_mensuales` | decimal(8,2) | sí |  |  |
| `costo_hora` | decimal(14,2) | no |  |  |
| `activo` | tinyint(1) | no |  |  |

### `gasto_fijo`

Gastos fijos mensuales por concepto y período.

| Columna | Tipo | Nulo | Clave | Referencia |
|---|---|---|---|---|
| `id` | bigint | no | PK |  |
| `empresa_id` | bigint | no | FK | empresa |
| `periodo` | char(7) | no |  |  |
| `concepto` | varchar(120) | no |  |  |
| `categoria` | varchar(30) | no |  |  |
| `monto` | decimal(14,2) | no |  |  |

### `categoria_producto`

Categorías para agrupar productos.

| Columna | Tipo | Nulo | Clave | Referencia |
|---|---|---|---|---|
| `id` | bigint | no | PK |  |
| `empresa_id` | bigint | no | FK | empresa |
| `nombre` | varchar(80) | no |  |  |
| `descripcion` | varchar(200) | sí |  |  |
| `activa` | tinyint(1) | no |  |  |

## Productos, fichas técnicas y precios

La ficha técnica de la propuesta (receta, proceso y presentaciones).

### `producto_tipo`

Tipos de producto comunes a todas las empresas, para comparar mermas.

| Columna | Tipo | Nulo | Clave | Referencia |
|---|---|---|---|---|
| `id` | bigint | no | PK |  |
| `nombre` | varchar(80) | no | Única |  |
| `rubro` | varchar(80) | sí |  |  |
| `activo` | tinyint(1) | no |  |  |
| `orden` | int | no |  |  |

### `producto`

Producto o semielaborado (paso 1 de la ficha técnica) con su costo calculado.

| Columna | Tipo | Nulo | Clave | Referencia |
|---|---|---|---|---|
| `id` | bigint | no | PK |  |
| `empresa_id` | bigint | no | FK | empresa |
| `categoria_id` | bigint | no | FK | categoria_producto |
| `nombre` | varchar(120) | no |  |  |
| `tipo` | varchar(15) | no |  |  |
| `codigo` | varchar(30) | sí |  |  |
| `rendimiento` | decimal(14,4) | no |  |  |
| `unidad_rendimiento` | varchar(60) | no |  |  |
| `unidad_id` | bigint | sí | FK | unidad_medida |
| `merma_proceso` | decimal(5,2) | no |  |  |
| `descripcion` | varchar(500) | sí |  |  |
| `kwh` | decimal(12,3) | no |  |  |
| `gas_m3` | decimal(12,3) | no |  |  |
| `margen` | decimal(5,2) | sí |  |  |
| `iva` | decimal(5,2) | sí |  |  |
| `estado` | varchar(10) | no |  |  |
| `costo_materia_prima` | decimal(16,2) | sí |  |  |
| `costo_mano_obra` | decimal(16,2) | sí |  |  |
| `costo_energia` | decimal(16,2) | sí |  |  |
| `costo_directo_lote` | decimal(16,2) | sí |  |  |
| `unidades_utiles` | int | sí |  |  |
| `costo_directo_unitario` | decimal(16,4) | sí |  |  |
| `costo_indirecto_unitario` | decimal(16,4) | sí |  |  |
| `costo_unitario` | decimal(16,4) | sí |  |  |
| `fecha_calculo` | datetime(6) | sí |  |  |
| `fecha_alta` | datetime(6) | no |  |  |
| `volumen_anual` | int | sí |  |  |
| `producto_tipo_id` | bigint | sí | FK | producto_tipo |

### `ingrediente_receta`

Ingredientes de la receta (paso 2): un insumo o un semielaborado con su cantidad.

| Columna | Tipo | Nulo | Clave | Referencia |
|---|---|---|---|---|
| `id` | bigint | no | PK |  |
| `producto_id` | bigint | no | FK | producto |
| `insumo_id` | bigint | sí | FK | insumo |
| `semielaborado_id` | bigint | sí | FK | producto |
| `cantidad` | decimal(16,6) | no |  |  |
| `cantidad_ingresada` | decimal(16,6) | no |  |  |
| `unidad_ingresada_id` | bigint | no | FK | unidad_medida |
| `orden` | int | no |  |  |

### `mano_obra_receta`

Tiempo de cada puesto por lote (paso 3).

| Columna | Tipo | Nulo | Clave | Referencia |
|---|---|---|---|---|
| `id` | bigint | no | PK |  |
| `producto_id` | bigint | no | FK | producto |
| `puesto_id` | bigint | no | FK | puesto |
| `horas` | decimal(10,2) | no |  |  |

### `presentacion`

Presentaciones de venta (paso 4): contenido neto, costo y precio de venta.

| Columna | Tipo | Nulo | Clave | Referencia |
|---|---|---|---|---|
| `id` | bigint | no | PK |  |
| `producto_id` | bigint | no | FK | producto |
| `nombre` | varchar(80) | no |  |  |
| `factor` | decimal(12,4) | no |  |  |
| `orden` | int | no |  |  |
| `costo_envase` | decimal(16,2) | sí |  |  |
| `costo_total` | decimal(16,2) | sí |  |  |
| `precio_sugerido` | decimal(16,2) | sí |  |  |
| `precio_venta` | decimal(16,2) | sí |  |  |
| `precio_mayorista` | decimal(16,2) | sí |  |  |
| `fecha_precio` | date | sí |  |  |
| `margen_precio` | decimal(5,2) | sí |  |  |
| `descuento_mayorista` | decimal(5,2) | sí |  |  |
| `redondeo` | varchar(10) | sí |  |  |

### `envase_presentacion`

Envases que lleva cada presentación.

| Columna | Tipo | Nulo | Clave | Referencia |
|---|---|---|---|---|
| `id` | bigint | no | PK |  |
| `presentacion_id` | bigint | no | FK | presentacion |
| `envase_id` | bigint | no | FK | insumo |
| `cantidad` | decimal(10,3) | no |  |  |

### `precio_producto`

Historial de precios de venta de cada presentación.

| Columna | Tipo | Nulo | Clave | Referencia |
|---|---|---|---|---|
| `id` | bigint | no | PK |  |
| `presentacion_id` | bigint | no | FK | presentacion |
| `costo_total` | decimal(16,2) | no |  |  |
| `margen` | decimal(5,2) | no |  |  |
| `descuento_mayorista` | decimal(5,2) | no |  |  |
| `redondeo` | varchar(10) | no |  |  |
| `precio_minorista` | decimal(16,2) | no |  |  |
| `precio_mayorista` | decimal(16,2) | no |  |  |
| `iva` | decimal(5,2) | no |  |  |
| `fecha` | date | no |  |  |
| `usuario_id` | bigint | sí | FK | usuario |
| `fecha_registro` | datetime(6) | no |  |  |

## Análisis

Alertas, escenarios del simulador y margen de cada mes para el panel.

### `alerta`

Alertas de margen, precio desactualizado y asesoramiento.

| Columna | Tipo | Nulo | Clave | Referencia |
|---|---|---|---|---|
| `id` | bigint | no | PK |  |
| `empresa_id` | bigint | no | FK | empresa |
| `tipo` | varchar(30) | no |  |  |
| `estado` | varchar(15) | no |  |  |
| `clave` | varchar(60) | no |  |  |
| `mensaje` | varchar(500) | no |  |  |
| `producto_id` | bigint | sí | FK | producto |
| `insumo_id` | bigint | sí | FK | insumo |
| `ruta` | varchar(150) | sí |  |  |
| `fecha` | datetime | no |  |  |
| `fecha_resolucion` | datetime | sí |  |  |

### `escenario`

Escenarios guardados del simulador (supuestos en JSON).

| Columna | Tipo | Nulo | Clave | Referencia |
|---|---|---|---|---|
| `id` | bigint | no | PK |  |
| `empresa_id` | bigint | no | FK | empresa |
| `nombre` | varchar(100) | no |  |  |
| `variables` | text | no |  |  |
| `usuario_id` | bigint | sí | FK | usuario |
| `fecha` | datetime | no |  |  |

### `margen_mensual`

Margen promedio de cada mes, para la variación del panel.

| Columna | Tipo | Nulo | Clave | Referencia |
|---|---|---|---|---|
| `id` | bigint | no | PK |  |
| `empresa_id` | bigint | no | FK | empresa |
| `periodo` | char(7) | no |  |  |
| `margen_promedio` | decimal(6,2) | no |  |  |

## Asesoramiento del INTI

Accesos de los asesores, observaciones, intervenciones e indicadores sectoriales.

### `acceso_asesor`

Accesos de lectura que una empresa da a un asesor, con alcance y vencimiento.

| Columna | Tipo | Nulo | Clave | Referencia |
|---|---|---|---|---|
| `id` | bigint | no | PK |  |
| `empresa_id` | bigint | no | FK | empresa |
| `asesor_id` | bigint | no | FK | usuario |
| `categoria_id` | bigint | sí | FK | categoria_producto |
| `vigencia` | date | no |  |  |
| `incluye_gastos` | tinyint(1) | no |  |  |
| `estado` | varchar(15) | no |  |  |
| `otorgado_por` | bigint | sí | FK | usuario |
| `fecha_alta` | datetime | no |  |  |
| `fecha_baja` | datetime | sí |  |  |

### `observacion`

Observaciones del asesor sobre la empresa o un producto.

| Columna | Tipo | Nulo | Clave | Referencia |
|---|---|---|---|---|
| `id` | bigint | no | PK |  |
| `empresa_id` | bigint | no | FK | empresa |
| `asesor_id` | bigint | no | FK | usuario |
| `producto_id` | bigint | sí | FK | producto |
| `tema` | varchar(20) | no |  |  |
| `texto` | varchar(2000) | no |  |  |
| `estado` | varchar(15) | no |  |  |
| `fecha` | datetime | no |  |  |
| `fecha_atencion` | datetime | sí |  |  |

### `solicitud_asistencia`

Pedidos de asistencia de la empresa al INTI.

| Columna | Tipo | Nulo | Clave | Referencia |
|---|---|---|---|---|
| `id` | bigint | no | PK |  |
| `empresa_id` | bigint | no | FK | empresa |
| `usuario_id` | bigint | no | FK | usuario |
| `tema` | varchar(150) | no |  |  |
| `mensaje` | varchar(2000) | no |  |  |
| `estado` | varchar(15) | no | Índice |  |
| `asesor_id` | bigint | sí | FK | usuario |
| `fecha` | datetime | no |  |  |
| `fecha_atencion` | datetime | sí |  |  |

### `intervencion`

Asistencias técnicas con su línea de base y período.

| Columna | Tipo | Nulo | Clave | Referencia |
|---|---|---|---|---|
| `id` | bigint | no | PK |  |
| `empresa_id` | bigint | no | FK | empresa |
| `asesor_id` | bigint | no | FK | usuario |
| `titulo` | varchar(150) | no |  |  |
| `tipo` | varchar(20) | no |  |  |
| `descripcion` | varchar(3000) | sí |  |  |
| `fecha_inicio` | date | no |  |  |
| `fecha_fin` | date | no |  |  |
| `fecha_alta` | datetime | no |  |  |

### `intervencion_producto`

Productos alcanzados por cada intervención.

| Columna | Tipo | Nulo | Clave | Referencia |
|---|---|---|---|---|
| `id` | bigint | no | PK |  |
| `intervencion_id` | bigint | no | FK | intervencion |
| `producto_id` | bigint | no | FK | producto |
| `presentacion_id` | bigint | sí |  |  |
| `costo_base` | decimal(14,2) | sí |  |  |
| `merma_base` | decimal(5,2) | sí |  |  |
| `kwh_base` | decimal(12,3) | sí |  |  |
| `margen_base` | decimal(6,2) | sí |  |  |

### `indicador_sectorial`

Indicadores sectoriales anónimos guardados por mes (JSON).

| Columna | Tipo | Nulo | Clave | Referencia |
|---|---|---|---|---|
| `id` | bigint | no | PK |  |
| `periodo` | char(7) | no | Índice |  |
| `rubro` | varchar(80) | no |  |  |
| `datos` | mediumtext | no |  |  |
| `fecha_calculo` | datetime | no |  |  |

## Migraciones

| Versión | Contenido |
|---|---|
| V1 | Empresas, parámetros de costeo y usuarios |
| V2 | Unidades de medida, insumos, envases e historial de precios |
| V3 | Mano de obra, gastos fijos y categorías |
| V4 | Productos y ficha técnica |
| V5 | Historial de precios de venta y logo de la empresa |
| V6 | Alertas, escenarios y margen mensual |
| V7 | Rubros y administración del sistema |
| V8 | Asesoramiento: accesos y observaciones |
| V9 | Intervenciones y volumen anual |
| V10 | Indicadores sectoriales, tipos de producto y solicitudes |
| V11 | Registro de cambios (auditoría) |
| V12 | Enlaces por email y resumen diario de alertas |
| V13 | Cierre de sesión en el servidor y versión de sesión |
