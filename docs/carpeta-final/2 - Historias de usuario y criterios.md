# 2. Historias de usuario y criterios de aceptación

Verificación, criterio por criterio, de las 34 historias de usuario de la propuesta contra el sistema terminado. Cada criterio se revisó contra el código y la pantalla correspondiente; los que tienen pruebas automáticas se indican en la columna "Pruebas". El texto completo de cada criterio y su maqueta están en la propuesta (`docs/CostoClaro - Propuesta de Proyecto.pdf`, punto 7).

| Resultado | Criterios |
|---|---|
| ✅ Cumplido | 207 |
| 🟡 Cumplido con una diferencia respecto de la propuesta | 3 |
| ❌ No cumplido | 0 |
| **Total** | **210** |

Las diferencias se explican en la tabla de cada historia y se resumen al final del documento.

Referencias: las rutas de pantalla son las de la aplicación web; el código está en `backend/src/main/java/ar/com/costoclaro/<paquete>` salvo que se indique otra carpeta; las pruebas en `backend/src/test/java` (ver el documento *3 - Resultados de las pruebas*).

## Acceso y navegación

### #1 · Página de inicio — ✅ completa

- **Pantalla:** / (portada)
- **Código:** `frontend/src/pages/Inicio.tsx`

| # | Criterio | Estado | Observación |
|---|---|---|---|
| 1 | Acceso a la página | ✅ |  |
| 2 | Botón "Registrar mi empresa" | ✅ |  |
| 3 | Botón "Ingresar" | ✅ |  |
| 4 | Navegación interna | ✅ | Agregado en la auditoría final (Sprint 9). |
| 5 | Usuario con sesión activa | ✅ |  |
| 6 | Diseño responsive | ✅ |  |

### #2 · Registro de empresa — 🟡 1 diferencia(s)

- **Pantalla:** /registro
- **Código:** `auth/`
- **Pruebas:** SeguridadIT, CorreosIT, ValidadorCuitTest

| # | Criterio | Estado | Observación |
|---|---|---|---|
| 1 | Campos del formulario | ✅ |  |
| 2 | Validación de campos obligatorios | ✅ |  |
| 3 | Validación de CUIT | ✅ |  |
| 4 | CUIT o email ya registrados | ✅ |  |
| 5 | Contraseña segura | ✅ |  |
| 6 | Registro exitoso | 🟡 | Se crea la empresa, el usuario administrador y se envía el email de bienvenida. En lugar de un asistente aparte, se redirige a "Mi empresa" con un mensaje de bienvenida para revisar los parámetros, y el Panel muestra la guía de primeros pasos (historia #24, criterio 6). |

### #3 · Inicio de sesión y recuperación de contraseña — ✅ completa

- **Pantalla:** /ingresar, /recuperar, /restablecer
- **Código:** `auth/, usuario/EnlacesServicio`
- **Pruebas:** SeguridadIT, CorreosIT

| # | Criterio | Estado | Observación |
|---|---|---|---|
| 1 | Inicio de sesión exitoso | ✅ |  |
| 2 | Credenciales incorrectas | ✅ |  |
| 3 | Bloqueo por intentos fallidos | ✅ |  |
| 4 | Usuario inactivo | ✅ |  |
| 5 | Recordarme | ✅ |  |
| 6 | Solicitar recuperación | ✅ | El enlace se envía por email (Gmail SMTP); sin servidor configurado, se escribe en el log. |
| 7 | Crear nueva contraseña | ✅ |  |

### #4 · Navegación del sistema según rol — ✅ completa

- **Pantalla:** Menú lateral y barra superior (todas las páginas)
- **Código:** `seguridad/, frontend/src/components/Layout.tsx`
- **Pruebas:** SeguridadIT

| # | Criterio | Estado | Observación |
|---|---|---|---|
| 1 | Menú según rol | ✅ |  |
| 2 | Sección activa | ✅ |  |
| 3 | Barra superior | ✅ |  |
| 4 | Menú de usuario | ✅ |  |
| 5 | Cerrar sesión | ✅ | El token se guarda como revocado en el servidor (tabla token_revocado). |
| 6 | Acceso no autorizado | ✅ |  |
| 7 | Sesión vencida | ✅ |  |

### #5 · Mi perfil — 🟡 1 diferencia(s)

- **Pantalla:** /perfil
- **Código:** `usuario/`
- **Pruebas:** SeguridadIT

| # | Criterio | Estado | Observación |
|---|---|---|---|
| 1 | Visualización | 🟡 | Se muestran nombre, teléfono, email y rol. En lugar de una foto se muestra un avatar con la inicial del nombre: no se implementó la carga de foto de perfil. |
| 2 | Rol no editable | ✅ |  |
| 3 | Edición de datos | ✅ |  |
| 4 | Cambio de email | ✅ |  |
| 5 | Cambio de contraseña | ✅ | Cada token lleva la versión de sesión del usuario; al cambiar la contraseña la versión aumenta. |
| 6 | Contraseña actual incorrecta | ✅ |  |
| 7 | Cancelar | ✅ | Agregado en la auditoría final (Sprint 9). |

## Módulo de empresa

### #6 · Datos de la empresa y parámetros de costeo — ✅ completa

- **Pantalla:** /app/empresa
- **Código:** `empresa/, auditoria/`
- **Pruebas:** AuditoriaIT

| # | Criterio | Estado | Observación |
|---|---|---|---|
| 1 | Datos generales | ✅ |  |
| 2 | Parámetros de costeo | ✅ |  |
| 3 | Validación de valores | ✅ |  |
| 4 | Recálculo automático | ✅ |  |
| 5 | Registro de cambios | ✅ | Tabla auditoria; se ve en Mi empresa → Registro de cambios. |
| 6 | Acceso restringido | ✅ |  |
| 7 | Participación en indicadores sectoriales | ✅ |  |

### #7 · Gestión de usuarios de la empresa — ✅ completa

- **Pantalla:** /app/usuarios
- **Código:** `usuario/`
- **Pruebas:** CorreosIT, SeguridadIT

| # | Criterio | Estado | Observación |
|---|---|---|---|
| 1 | Listado | ✅ | Buscador y filtros agregados en la auditoría final (Sprint 9). |
| 2 | Alta de usuario | ✅ | La contraseña inicial es opcional: sin ella, el usuario recibe el email de invitación. |
| 3 | Roles disponibles | ✅ |  |
| 4 | Email duplicado | ✅ |  |
| 5 | Edición | ✅ |  |
| 6 | Baja lógica | ✅ |  |
| 7 | Último administrador | ✅ |  |

## Insumos y envases

### #8 · Página de insumos — ✅ completa

- **Pantalla:** /app/insumos
- **Código:** `insumo/`
- **Pruebas:** FlujoCosteoIT, AislamientoMultiempresaIT

| # | Criterio | Estado | Observación |
|---|---|---|---|
| 1 | Tabla de insumos | ✅ |  |
| 2 | Estado del precio | ✅ |  |
| 3 | Búsqueda y filtros | ✅ |  |
| 4 | Ordenamiento | ✅ |  |
| 5 | Acciones por fila | ✅ |  |
| 6 | Baja de insumo en uso | ✅ |  |
| 7 | Exportar | ✅ |  |

### #9 · Alta y edición de insumo — ✅ completa

- **Pantalla:** /app/insumos → Nuevo insumo
- **Código:** `insumo/`
- **Pruebas:** PrecioUnitarioTest, FlujoCosteoIT

| # | Criterio | Estado | Observación |
|---|---|---|---|
| 1 | Campos | ✅ |  |
| 2 | Conversión de unidades | ✅ |  |
| 3 | Validaciones | ✅ |  |
| 4 | Nombre duplicado | ✅ |  |
| 5 | Guardado | ✅ |  |
| 6 | Edición de precio | ✅ |  |

### #10 · Historial de precios de un insumo — ✅ completa

- **Pantalla:** /app/insumos → Ver historial
- **Código:** `insumo/`
- **Pruebas:** FlujoCosteoIT

| # | Criterio | Estado | Observación |
|---|---|---|---|
| 1 | Apertura | ✅ |  |
| 2 | Gráfico | ✅ |  |
| 3 | Tabla | ✅ |  |
| 4 | Variación | ✅ |  |
| 5 | Filtro de período | ✅ |  |
| 6 | Exportar | ✅ |  |

### #11 · Actualización masiva de precios — ✅ completa

- **Pantalla:** /app/insumos/actualizar
- **Código:** `insumo/`
- **Pruebas:** PrecioUnitarioTest

| # | Criterio | Estado | Observación |
|---|---|---|---|
| 1 | Selección de insumos | ✅ | También se aplica a envases. |
| 2 | Definición del ajuste | ✅ |  |
| 3 | Vista previa | ✅ |  |
| 4 | Impacto | ✅ |  |
| 5 | Confirmación | ✅ |  |
| 6 | Valores inválidos | ✅ |  |

### #12 · Envases y embalajes — 🟡 1 diferencia(s)

- **Pantalla:** /app/envases
- **Código:** `insumo/ (tipo ENVASE)`
- **Pruebas:** PrecioUnitarioTest

| # | Criterio | Estado | Observación |
|---|---|---|---|
| 1 | Listado | ✅ |  |
| 2 | Alta y edición | ✅ |  |
| 3 | Historial | ✅ |  |
| 4 | Uso en presentaciones | ✅ |  |
| 5 | Baja | 🟡 | La baja de un envase en uso se impide y se listan las presentaciones que lo usan (igual que con los insumos). No se ofrece reemplazarlo automáticamente: hay que cambiarlo en la ficha técnica y después darlo de baja. |

## Costos indirectos

### #13 · Puestos de mano de obra — ✅ completa

- **Pantalla:** /app/mano-de-obra
- **Código:** `manoobra/`
- **Pruebas:** CalculadoraCostosTest

| # | Criterio | Estado | Observación |
|---|---|---|---|
| 1 | Listado | ✅ |  |
| 2 | Cálculo del costo hora | ✅ |  |
| 3 | Carga directa | ✅ |  |
| 4 | Validaciones | ✅ |  |
| 5 | Recálculo | ✅ |  |
| 6 | Acceso | ✅ |  |

### #14 · Gastos fijos mensuales — ✅ completa

- **Pantalla:** /app/gastos
- **Código:** `gasto/`
- **Pruebas:** CalculadoraCostosTest

| # | Criterio | Estado | Observación |
|---|---|---|---|
| 1 | Listado por período | ✅ |  |
| 2 | Alta y edición | ✅ |  |
| 3 | Copiar mes anterior | ✅ |  |
| 4 | Tasa de indirectos | ✅ |  |
| 5 | Gráfico | ✅ |  |
| 6 | Recálculo | ✅ |  |

## Productos

### #15 · Categorías de productos — ✅ completa

- **Pantalla:** /app/categorias
- **Código:** `categoria/`

| # | Criterio | Estado | Observación |
|---|---|---|---|
| 1 | Listado | ✅ |  |
| 2 | Alta y edición | ✅ |  |
| 3 | Nombre único | ✅ |  |
| 4 | Desactivar | ✅ |  |
| 5 | Eliminar | ✅ |  |

### #16 · Página de productos — ✅ completa

- **Pantalla:** /app/productos
- **Código:** `producto/`
- **Pruebas:** RendimientoIT, AislamientoMultiempresaIT

| # | Criterio | Estado | Observación |
|---|---|---|---|
| 1 | Tabla de productos | ✅ |  |
| 2 | Estado del margen | ✅ |  |
| 3 | Semielaborados | ✅ |  |
| 4 | Filtros | ✅ |  |
| 5 | Ver hoja de costos | ✅ |  |
| 6 | Acciones | ✅ |  |
| 7 | Duplicar | ✅ |  |

### #17 · Ficha técnica · Paso 1: Datos generales — ✅ completa

- **Pantalla:** /app/productos/nuevo (paso 1)
- **Código:** `producto/`

| # | Criterio | Estado | Observación |
|---|---|---|---|
| 1 | Asistente por pasos | ✅ |  |
| 2 | Campos del paso 1 | ✅ |  |
| 3 | Validaciones | ✅ |  |
| 4 | Avanzar | ✅ |  |
| 5 | Cancelar | ✅ |  |

### #18 · Ficha técnica · Paso 2: Ingredientes — ✅ completa

- **Pantalla:** Ficha técnica, paso 2
- **Código:** `producto/, unidad/`
- **Pruebas:** ConversorUnidadesTest, AuditoriaIT

| # | Criterio | Estado | Observación |
|---|---|---|---|
| 1 | Agregar ingredientes | ✅ |  |
| 2 | Unidades | ✅ |  |
| 3 | Costo por ingrediente | ✅ |  |
| 4 | Total de materia prima | ✅ |  |
| 5 | Editar y quitar | ✅ |  |
| 6 | Semielaborados | ✅ |  |
| 7 | Validación | ✅ |  |

### #19 · Ficha técnica · Paso 3: Proceso — ✅ completa

- **Pantalla:** Ficha técnica, paso 3
- **Código:** `producto/CosteoServicio`
- **Pruebas:** CalculadoraCostosTest

| # | Criterio | Estado | Observación |
|---|---|---|---|
| 1 | Mano de obra | ✅ |  |
| 2 | Energía | ✅ |  |
| 3 | Energía opcional | ✅ |  |
| 4 | Resumen del lote | ✅ |  |
| 5 | Validación | ✅ |  |

### #20 · Ficha técnica · Paso 4: Presentaciones — ✅ completa

- **Pantalla:** Ficha técnica, paso 4
- **Código:** `producto/CosteoServicio, costeo/CalculadoraCostos`
- **Pruebas:** CalculadoraCostosTest

| # | Criterio | Estado | Observación |
|---|---|---|---|
| 1 | Presentaciones | ✅ |  |
| 2 | Envases | ✅ |  |
| 3 | Margen e IVA | ✅ |  |
| 4 | Resumen de costos | ✅ |  |
| 5 | Guardar | ✅ |  |
| 6 | Semielaborados | ✅ |  |

## Costeo y precios

### #21 · Hoja de costos del producto — ✅ completa

- **Pantalla:** /app/productos/:id
- **Código:** `producto/HojaCostosPdf`
- **Pruebas:** FlujoCosteoIT

| # | Criterio | Estado | Observación |
|---|---|---|---|
| 1 | Indicadores | ✅ |  |
| 2 | Gráfico de composición | ✅ |  |
| 3 | Desglose | ✅ |  |
| 4 | Detalle de ingredientes | ✅ |  |
| 5 | Presentaciones | ✅ |  |
| 6 | Descargar PDF | ✅ |  |
| 7 | Datos desactualizados | ✅ |  |

### #22 · Formación de precio — ✅ completa

- **Pantalla:** /app/productos/:id/precio
- **Código:** `producto/PrecioServicio`
- **Pruebas:** CalculadoraCostosTest

| # | Criterio | Estado | Observación |
|---|---|---|---|
| 1 | Margen | ✅ |  |
| 2 | Cálculo del precio | ✅ |  |
| 3 | Precio mayorista | ✅ |  |
| 4 | Redondeo | ✅ |  |
| 5 | Aviso de margen | ✅ |  |
| 6 | Precio vigente | ✅ |  |

### #23 · Lista de precios — ✅ completa

- **Pantalla:** /app/precios
- **Código:** `producto/PrecioServicio`
- **Pruebas:** FlujoCosteoIT

| # | Criterio | Estado | Observación |
|---|---|---|---|
| 1 | Listado | ✅ |  |
| 2 | Tipo de lista | ✅ |  |
| 3 | Filtros | ✅ |  |
| 4 | Exportar | ✅ |  |
| 5 | Precios con alerta | ✅ |  |

## Análisis

### #24 · Panel principal — ✅ completa

- **Pantalla:** /app/panel
- **Código:** `panel/`
- **Pruebas:** FlujoCosteoIT, RendimientoIT

| # | Criterio | Estado | Observación |
|---|---|---|---|
| 1 | Indicadores | ✅ |  |
| 2 | Margen por producto | ✅ |  |
| 3 | Mayores aumentos | ✅ |  |
| 4 | Alertas recientes | ✅ |  |
| 5 | Navegación desde indicadores | ✅ |  |
| 6 | Empresa sin datos | ✅ |  |

### #25 · Simulador de escenarios — ✅ completa

- **Pantalla:** /app/simulador
- **Código:** `simulador/`

| # | Criterio | Estado | Observación |
|---|---|---|---|
| 1 | Variables | ✅ |  |
| 2 | Tipo de cambio | ✅ |  |
| 3 | Resultado | ✅ |  |
| 4 | Precio necesario | ✅ |  |
| 5 | Sin cambios reales | ✅ |  |
| 6 | Guardar escenario | ✅ |  |

### #26 · Alertas — ✅ completa

- **Pantalla:** /app/alertas y campana de la barra superior
- **Código:** `alerta/`
- **Pruebas:** FlujoCosteoIT, CorreosIT

| # | Criterio | Estado | Observación |
|---|---|---|---|
| 1 | Generación por margen | ✅ |  |
| 2 | Generación por precio desactualizado | ✅ | Proceso diario a las 6 y al iniciar la aplicación. |
| 3 | Observaciones del asesor | ✅ |  |
| 4 | Indicador en barra superior | ✅ |  |
| 5 | Estados | ✅ |  |
| 6 | Acción directa | ✅ |  |
| 7 | Aviso por email | ✅ | Todos los días a las 7:30, solo si hay alertas nuevas. |

### #27 · Reportes — ✅ completa

- **Pantalla:** /app/reportes
- **Código:** `reporte/`
- **Pruebas:** ReporteServicioTest, FlujoCosteoIT

| # | Criterio | Estado | Observación |
|---|---|---|---|
| 1 | Reportes disponibles | ✅ |  |
| 2 | Filtros | ✅ |  |
| 3 | Vista previa | ✅ |  |
| 4 | Punto de equilibrio | ✅ |  |
| 5 | Exportación | ✅ |  |

## Asesoramiento

### #28 · Compartir acceso con un asesor del INTI — ✅ completa

- **Pantalla:** /app/asesoramiento
- **Código:** `asesoramiento/`
- **Pruebas:** CorreosIT

| # | Criterio | Estado | Observación |
|---|---|---|---|
| 1 | Invitación | ✅ |  |
| 2 | Acceso de solo lectura | ✅ |  |
| 3 | Notificación | ✅ |  |
| 4 | Revocar | ✅ |  |
| 5 | Vencimiento | ✅ |  |
| 6 | Observaciones | ✅ |  |

### #29 · Panel del asesor técnico y observaciones — ✅ completa

- **Pantalla:** /asesor/empresas, /asesor/observaciones
- **Código:** `asesoramiento/`

| # | Criterio | Estado | Observación |
|---|---|---|---|
| 1 | Mis empresas | ✅ |  |
| 2 | Consulta de empresa | ✅ |  |
| 3 | Nueva observación | ✅ |  |
| 4 | Notificación a la empresa | ✅ |  |
| 5 | Estado de las observaciones | ✅ |  |
| 6 | Acceso vencido | ✅ |  |

## Indicadores sectoriales e impacto

### #30 · Indicadores sectoriales — ✅ completa

- **Pantalla:** /asesor/indicadores
- **Código:** `sectorial/`
- **Pruebas:** CalculoSectorialTest

| # | Criterio | Estado | Observación |
|---|---|---|---|
| 1 | Origen de los datos | ✅ |  |
| 2 | Anonimato | ✅ |  |
| 3 | Indicadores generales | ✅ |  |
| 4 | Energía por kg | ✅ |  |
| 5 | Composición del costo | ✅ |  |
| 6 | Oportunidades de mejora | ✅ |  |
| 7 | Exportación | ✅ |  |
| 8 | Cálculo periódico | ✅ | Se guarda el último día de cada mes en indicador_sectorial; el mes en curso se calcula al vuelo. |

### #31 · Comparativa de la empresa con su rubro — ✅ completa

- **Pantalla:** /app/comparativa
- **Código:** `sectorial/`
- **Pruebas:** CalculoSectorialTest

| # | Criterio | Estado | Observación |
|---|---|---|---|
| 1 | Requisito de participación | ✅ |  |
| 2 | Tabla comparativa | ✅ |  |
| 3 | Indicadores | ✅ |  |
| 4 | Interpretación | ✅ |  |
| 5 | Privacidad | ✅ |  |
| 6 | Solicitar asistencia | ✅ |  |

### #32 · Intervenciones e impacto de la asistencia técnica — ✅ completa

- **Pantalla:** /asesor/intervenciones, /app/intervenciones
- **Código:** `intervencion/`

| # | Criterio | Estado | Observación |
|---|---|---|---|
| 1 | Registro de intervención | ✅ |  |
| 2 | Línea de base | ✅ |  |
| 3 | Medición de impacto | ✅ |  |
| 4 | Ahorro estimado | ✅ |  |
| 5 | Gráfico | ✅ |  |
| 6 | Visibilidad para la empresa | ✅ |  |
| 7 | Informe de impacto | ✅ |  |

## Administración del sistema

### #33 · Gestión de empresas y asesores — ✅ completa

- **Pantalla:** /admin/empresas, /admin/asesores, /admin/rubros
- **Código:** `admin/`
- **Pruebas:** SeguridadIT, CorreosIT

| # | Criterio | Estado | Observación |
|---|---|---|---|
| 1 | Listado de empresas | ✅ |  |
| 2 | Suspender y reactivar | ✅ |  |
| 3 | Sin acceso a datos de costos | ✅ |  |
| 4 | Alta de asesores | ✅ | La contraseña inicial es opcional: sin ella, el asesor recibe el email de invitación. |
| 5 | Baja de asesores | ✅ |  |
| 6 | Rubros | ✅ |  |

### #34 · Unidades de medida — ✅ completa

- **Pantalla:** /admin/unidades
- **Código:** `unidad/`
- **Pruebas:** ConversorUnidadesTest

| # | Criterio | Estado | Observación |
|---|---|---|---|
| 1 | Listado | ✅ |  |
| 2 | Alta y edición | ✅ |  |
| 3 | Conversión | ✅ |  |
| 4 | Magnitudes distintas | ✅ |  |
| 5 | Unidades en uso | ✅ |  |

## Resumen de diferencias con la propuesta

| Historia | Criterio | Diferencia |
|---|---|---|
| #2 Registro de empresa | 6. Registro exitoso | Se crea la empresa, el usuario administrador y se envía el email de bienvenida. En lugar de un asistente aparte, se redirige a "Mi empresa" con un mensaje de bienvenida para revisar los parámetros, y el Panel muestra la guía de primeros pasos (historia #24, criterio 6). |
| #5 Mi perfil | 1. Visualización | Se muestran nombre, teléfono, email y rol. En lugar de una foto se muestra un avatar con la inicial del nombre: no se implementó la carga de foto de perfil. |
| #12 Envases y embalajes | 5. Baja | La baja de un envase en uso se impide y se listan las presentaciones que lo usan (igual que con los insumos). No se ofrece reemplazarlo automáticamente: hay que cambiarlo en la ficha técnica y después darlo de baja. |

## Agregados que no estaban en la propuesta

- Envases comprados por pack (por ejemplo, 50 tapas a $ 7.000): el sistema calcula el precio por unidad.
- Catálogo de "tipos de producto" que administra el administrador del sistema, para comparar mermas entre empresas.
- Solicitudes de asistencia al INTI con su bandeja para los asesores (complementa la historia #31, criterio 6).
- Registro de cambios también para las recetas (la propuesta lo pedía en los requerimientos no funcionales).
- Instalación con Docker Compose, copia de seguridad diaria con 30 días de retención y HTTPS opcional.
- Documentación de la API con Swagger (`/swagger-ui.html`).
