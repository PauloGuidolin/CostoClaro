# CLAUDE.md — Contexto del proyecto CostoClaro

Instrucciones para Claude Code al trabajar en este repositorio. Leé esto antes de programar.

## Qué es
CostoClaro es la Práctica Profesional final de Paulo Guidolin (Tecnicatura Universitaria en Programación, UTN FRM).
Sistema web **multiempresa** de costeo de productos alimenticios para pymes de Mendoza, con un módulo para asesores
técnicos del **INTI Mendoza** (tutora: Patricia Lucero, bromatóloga del INTI).
El proyecto es de Paulo (propiedad del autor; ver LICENSE). El repo es público pero con todos los derechos reservados.

La especificación completa está en `docs/CostoClaro - Propuesta de Proyecto.pdf`: 34 historias de usuario con
criterios de aceptación y maquetas. **Cada funcionalidad nueva debe respetar esos criterios.**

## Idioma y estilo
- Todo en **español rioplatense**: nombres de clases, métodos, variables, mensajes al usuario, comentarios y commits
  (ej. `EmpresaServicio`, `calcularCosto`, "Tu sesión expiró. Ingresá nuevamente.").
- El usuario no es experto: explicá en pocas palabras qué hiciste y cómo probarlo.

## Stack
- `backend/`: Java 17 (target), Spring Boot 3.4.5, Spring Security + JWT (jjwt 0.12), Spring Data JPA, Flyway, MySQL 8.
  Sin Lombok (getters/setters explícitos; DTOs como `record` agrupados en clases `XxxDtos`).
- `frontend/`: React 19 + TypeScript + Vite + Material UI (v9; usar `slotProps`, no APIs deprecadas; sin Grid legacy,
  layouts con `Box` + CSS grid). React Router 7. Cliente HTTP propio en `src/api/cliente.ts`.

## Convenciones del backend
- Paquetes por módulo: `ar.com.costoclaro.<modulo>` con `Entidad`, `EntidadRepositorio`, `EntidadServicio`,
  `EntidadControlador`, `EntidadDtos`.
- **Aislamiento multiempresa obligatorio**: toda consulta de datos de negocio se filtra por `SesionActual.empresaId()`.
  Nunca confiar en un `empresaId` que venga del cliente.
- Permisos con `@PreAuthorize("hasRole('...')")` según la tabla de accesos (punto 5 de la propuesta).
  Roles: `ADMIN_EMPRESA`, `ENCARGADO_PRODUCCION`, `RESPONSABLE_COMERCIAL`, `ASESOR`, `ADMIN_SISTEMA`.
- Errores de negocio con `ApiException` (los convierte `ManejadorErrores` en JSON `{estado, mensaje, campos}`).
- Importes con `BigDecimal` (nunca double). Porcentajes guardados como 0–100.
- Esquema de base de datos **solo con migraciones Flyway** (`src/main/resources/db/migration/V{n}__descripcion.sql`).
  `ddl-auto: none`. Nunca editar una migración ya aplicada: crear una nueva.
- Servicios con `@Transactional`; mapear a DTO dentro de la transacción (`open-in-view` está desactivado).
- Historial de precios: nunca sobrescribir un precio, insertar un registro nuevo con fecha.

## Motor de costeo
`costeo/CalculadoraCostos.java` implementa las fórmulas del punto 2.2 de la propuesta y está cubierto por
`CalculadoraCostosTest` con el ejemplo de la Mermelada de durazno 454 g (costo unitario $ 1.427,51; precio $ 2.196,17
con margen 35 %). Si cambiás el motor, esos tests tienen que seguir pasando.

## Cómo correr
- Backend: `cd backend && mvn spring-boot:run` (perfil `dev` carga usuarios demo, contraseña `Demo1234`).
  Credenciales de MySQL en `backend/application-local.yml` (no versionado; copiar del `.example`).
- Tests: `cd backend && mvn test` (unitarios) · `mvn verify` (además integración; necesita MySQL, usa `costoclaro_test`).
- Docker: `copy .env.example .env`, completar claves, `docker compose up -d --build` → http://localhost (o `PUERTO_WEB`).
  En Windows hace falta Docker Desktop con WSL 2 y la "Plataforma de máquina virtual" activada.
- API: http://localhost:8080/swagger-ui.html
- Frontend: `cd frontend && npm install && npm run dev` → http://localhost:5173 (proxy `/api` → 8080).
- Antes de commitear: `mvn test` en backend y `npm run build` en frontend deben pasar.
- Repositorio: https://github.com/PauloGuidolin/CostoClaro (rama `main`). La facultad pide historial: **un commit por cada
  etapa terminada** (historia, pantalla o corrección), con mensaje en español que diga qué se hizo, y push a `origin`.
  Los Sprints 0–7 se subieron juntos el 09/12/2026 (un commit por sprint); desde el Sprint 8 se commitea paso a paso.
  **Los commits van solo a nombre de Paulo: no agregar `Co-Authored-By` ni otras líneas de firma de Claude** (pedido del autor).

## Plan de sprints (punto 11 de la propuesta)
- ✅ Sprint 0–1: estructura, auth JWT (registro, login con bloqueo por intentos, roles), Mi empresa + parámetros,
  usuarios de la empresa, perfil, motor de costeo con tests.
- ✅ Sprint 2: unidades de medida (#34, `unidad/`), insumos (#8, #9), historial de precios (#10) y envases (#12)
  (`insumo/`, tabla `insumo` con tipo INSUMO/ENVASE + `precio_insumo`). Exportación Excel con Apache POI
  (`comun/ExportadorExcel`). Sus TODO (recálculo de productos al cambiar un precio y bloqueo
  de la baja de insumos/envases usados en recetas) se resolvieron en el Sprint 4.
- ✅ Sprint 3: actualización masiva (#11, en `insumo/`), mano de obra (#13, `manoobra/`), gastos fijos (#14, `gasto/`),
  categorías (#15, `categoria/`). `CalculadoraCostos` suma `costoHora` y `tasaIndirectos`. `ApiException.campos(...)`
  devuelve errores por campo. Sus TODO (impacto en productos de la actualización masiva,
  recálculos al cambiar puestos/gastos, cantidad de productos por categoría y bloqueos de baja en uso) se resolvieron en el Sprint 4.
- ✅ Sprint 4: productos (#16) y ficha técnica en 4 pasos (#17–#20) en `producto/` (migración V4: `producto`,
  `ingrediente_receta`, `mano_obra_receta`, `presentacion`, `envase_presentacion`). `CosteoServicio` es el único que
  calcula costos (vista previa `POST /api/productos/costear` y `recalcularEmpresa`, que se dispara al cambiar precios,
  puestos, gastos fijos y parámetros). Los recálculos automáticos nunca cambian el precio de venta, así baja el margen real. Bajas bloqueadas si el insumo/envase/puesto/semielaborado está en uso.
  Hoja de costos inicial en `/app/productos/:id` (se completa en el Sprint 5).
- ✅ Sprint 5: hoja de costos (#21) con composición, desglose por lote/unidad e insumos desactualizados; formación de
  precio (#22, `producto/PrecioServicio`, `/api/precios/productos/{id}`) con margen, descuento mayorista y redondeo hacia
  arriba (`CalculadoraCostos.Redondeo`); historial en `precio_producto` (migración V5); lista de precios (#23,
  `/api/precios/lista`) con Excel y PDF. PDF con OpenPDF (`comun/DocumentoPdf`) y membrete de la empresa
  (`comun/Membrete`, logo en `empresa.logo`, se sube desde Mi empresa). Desde ahora el precio de venta solo lo cambia
  "Formación de precio": la ficha técnica registra un precio inicial (el sugerido) cuando la presentación no tiene uno.
- ✅ Sprint 6 (migración V6): alertas (#26, `alerta/`) de margen y de precio desactualizado; se generan y se resuelven solas
  tras cada `CosteoServicio.recalcularEmpresa(empresaId, causa)`, al fijar un precio y en `ProcesoDiario` (todos los días
  a las 6 y al iniciar; `@EnableScheduling`). Campana con contador en la barra superior. Panel (#24, `panel/`) con
  indicadores que llevan a páginas filtradas (`?estado=BAJO_MINIMO`, `?estado=DESACTUALIZADO`, `?buscar=`), margen por
  producto, mayores aumentos de 30 días y guía de primeros pasos; la variación del margen usa `margen_mensual`.
  Simulador (#25, `simulador/`) sobre el mismo motor con `CosteoServicio.Supuestos` y `simular(...)` (no guarda nada),
  escenarios guardados como JSON y exportación a Excel. Pendiente: el resumen diario por email de alertas (criterio 7)
  y las alertas de asesoramiento (el tipo `ASESORAMIENTO` ya existe; se generan en el Sprint 8).
- ✅ Sprint 7 (migración V7): reportes (#27, `reporte/`): los 6 reportes (costos, rentabilidad, evolución de costos,
  punto de equilibrio con mezcla de ventas, variación de precios de insumos y gastos fijos) comparten el DTO genérico
  `ReporteDtos.Reporte` (indicadores + gráfico + columnas tipadas + filas + notas), así la vista previa, el PDF y el Excel se
  arman igual. La evolución reconstruye cada mes con `CosteoServicio.simular` y los precios históricos (no guarda nada).
  Administración del sistema (#33, `admin/`, `/api/admin/**`, solo `ADMIN_SISTEMA`): resumen, empresas (sin costos) con
  suspender/reactivar, asesores (con `usuario.especialidad` y contraseña inicial) y rubros en la tabla `rubro`
  (reemplaza la lista fija de `Catalogos`). `JwtFiltro` verifica en cada pedido que el usuario siga activo y su empresa no
  esté suspendida, así la suspensión corta la sesión en el momento. Las unidades de medida (#34) ya estaban desde el Sprint 2.
- ✅ Sprint 8 (migraciones V8–V10): asesoramiento del INTI (#28, #29, `asesoramiento/`: accesos de asesores por empresa,
  observaciones y alertas `ASESORAMIENTO`; al dar de baja un asesor se revocan sus accesos), intervenciones e impacto
  (#32, `intervencion/`, línea de base vs. costos actuales con `ReporteServicio.costosEnFecha`, `producto.volumen_anual`),
  indicadores sectoriales (#30) y comparativa (#31) en `sectorial/`: `CalculoSectorial` es puro (cubierto por
  `CalculoSectorialTest`), cada empresa pesa lo mismo y nada se muestra con menos de 5 empresas (`MINIMO`); el mes en
  curso se calcula al vuelo y `ProcesoDiario` guarda el mes en `indicador_sectorial` (JSON) el último día. Las mermas se
  comparan por `producto_tipo` (catálogo que administra `ADMIN_SISTEMA`; la empresa lo elige en la ficha técnica).
  Solicitudes de asistencia al INTI (`solicitud_asistencia`). Además: envases con precio por pack
  (`InsumoServicio.precioEnvase`), diseño responsive (menú desplegable en móvil) y el logout vuelve a la portada.
- ✅ Sprint 9: pruebas de integración (`src/test/java/.../integracion/*IT.java`, base `PruebaIntegracion`, corren con
  `mvn verify` vía failsafe contra la base `costoclaro_test`, que Flyway limpia en cada corrida): seguridad y roles,
  aislamiento multiempresa, flujo de costeo completo y rendimiento (200 productos: recálculo < 3 s). El recálculo usa
  `FlushModeType.COMMIT` dentro del bucle de `CosteoServicio.recalcularEmpresa` (antes tardaba 3,1 s por auto-flush; ahora
  ~0,8 s): no quitarlo. Swagger con springdoc (`/swagger-ui.html`, `comun/ConfiguracionOpenApi`). `AdministradorInicial`
  crea el primer `ADMIN_SISTEMA` desde `ADMIN_EMAIL`/`ADMIN_PASSWORD` si no hay ninguno (en `prod` no hay datos demo).
  Despliegue con Docker Compose (`docker-compose.yml`: db, backend, frontend con nginx, respaldo diario 30 días en
  `respaldos/`, y HTTPS opcional con Caddy en el perfil `https`); variables en `.env` (copiar de `.env.example`, no se
  versiona). Manual de usuario en `docs/Manual de usuario.md`.

Ya no quedan secciones `Proximamente`: `PENDIENTES` en `src/App.tsx` está vacío (se puede reutilizar si se agrega una
sección planificada; al implementarla, marcar `disponible: true` en `src/components/Layout.tsx`).

## Después del Sprint 9 (migraciones V11–V13)
- Auditoría (`auditoria/`, tabla `auditoria`): `AuditoriaServicio.registrar(...)`/`registrarCambios(...)` guarda usuario,
  fecha, valor anterior y nuevo. Hoy se registran los parámetros de costeo (`EmpresaServicio`) y los ingredientes de las
  recetas (`ProductoServicio.guardarIngredientes`). Se ve en Mi empresa → Registro de cambios (solo `ADMIN_EMPRESA`).
- Emails (`comun/CorreoServicio`, spring-boot-starter-mail): se envían después del commit y en segundo plano. Sin
  `SPRING_MAIL_HOST` no se envían: el contenido (con los enlaces) va al log, así se prueba en desarrollo. Los enlaces usan
  `costoclaro.url-publica` (`URL_PUBLICA`). En Docker: variables `SMTP_*` del `.env`.
  - `usuario/EnlacesServicio` + tabla `token_usuario` (solo el hash SHA-256): recuperación de contraseña (#3, 30 min,
    `/api/auth/recuperar|enlace|restablecer`, páginas `/recuperar` y `/restablecer?token=`) e invitación (7 días) cuando se
    crea un usuario (#7) o asesor (#33) sin contraseña inicial.
  - Bienvenida al registrarse (#2), aviso al asesor al compartirle un acceso (#28) y resumen diario de alertas (#26,
    `alerta/ResumenAlertas`, 7:30, `usuario.resumen_alertas`, se activa en Mi perfil).
  - En las pruebas, `CorreosIT` espía `CorreoServicio` con `@MockitoSpyBean` para ver qué se habría enviado.
- Sesiones (V13): `POST /api/auth/salir` guarda el `jti` del token en `token_revocado` (#4, criterio 5; se limpian en
  `ProcesoDiario`). Cada token lleva `sv` = `usuario.version_sesion`; cambiar o restablecer la contraseña la incrementa y
  corta las demás sesiones (#5, criterio 5). `PUT /api/perfil/password` devuelve `{token}` nuevo para la sesión actual.
- Carpeta final en `docs/carpeta-final/` (matriz de los 210 criterios, resultados de pruebas, modelo de datos generado
  desde `information_schema`, 38 capturas y guion de la defensa). Diferencias aceptadas con la propuesta: foto de perfil
  (#5.1), asistente tras el registro (#2.6) y reemplazo de envase en uso (#12.5).

## Pendientes conocidos
- Auditoría de otros cambios (mano de obra de la receta, presentaciones): hoy solo parámetros e ingredientes.
