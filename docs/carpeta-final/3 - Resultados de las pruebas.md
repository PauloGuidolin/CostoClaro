# 3. Resultados de las pruebas

Informe de las pruebas de CostoClaro al cierre del proyecto. Los resultados de este documento son los de la **corrida
del 11/12/2026** (commit `d116e23`); se pueden repetir con los comandos del apartado 6.

## 1. Resumen

| Tipo de prueba | Cantidad | Resultado |
|---|---|---|
| Pruebas unitarias (JUnit 5, `mvn test`) | 35 | ✅ 35 pasan · 0 fallan |
| Pruebas de integración (Spring Boot + MySQL, `mvn verify`) | 18 | ✅ 18 pasan · 0 fallan |
| Compilación del frontend (`npm run build`, TypeScript estricto) | 1 | ✅ sin errores |
| Prueba de instalación con Docker Compose | 1 | ✅ OK |
| Prueba de envío real de emails (Gmail SMTP) | 1 | ✅ OK |
| Pruebas manuales en el navegador | 5 flujos | ✅ OK |
| **Requerimiento de rendimiento** (recálculo de 200 productos < 3 s) | 1 | ✅ **628 ms** |

Entorno: Windows 11, Java 21 (el proyecto compila con target Java 17), Maven 3.9.12, MySQL 8.0.45, Node 24.13.

## 2. Pruebas unitarias

Prueban la lógica de cálculo sin base de datos. La más importante es `CalculadoraCostosTest`, que reproduce el ejemplo
del punto 2.2 de la propuesta (Mermelada de durazno 454 g) y verifica el resultado exacto.

| Clase | Qué prueba | Pruebas | Resultado |
|---|---|---|---|
| `CalculadoraCostosTest` | Motor de costeo: costo unitario del ejemplo de la propuesta ($ 1.427,51), precio sugerido con margen 35 % ($ 2.196,17) y con IVA, costo hora de un puesto, tasa de indirectos, margen real, precio mayorista, redondeo hacia arriba, margen de 100 % y horas en cero rechazados | 9 | ✅ |
| `PrecioUnitarioTest` | Precio por unidad de uso de insumos (cajón de 20 kg a $ 18.000 → $ 900/kg) y envases por pack (50 a $ 7.000 → $ 140), ajuste porcentual y monto fijo, redondeo a 4 decimales | 6 | ✅ |
| `ConversorUnidadesTest` | Conversión gramos ↔ kilos, toneladas ↔ gramos, docenas ↔ unidades; impide convertir entre magnitudes distintas | 4 | ✅ |
| `CalculoSectorialTest` | Indicadores sectoriales: con menos de 5 empresas no se muestra nada, cada empresa pesa lo mismo, percentiles, posición de la empresa, ahorro estimado al llegar al promedio | 8 | ✅ |
| `ReporteServicioTest` | Período por defecto (6 meses), períodos inválidos, variación porcentual, mezcla de ventas del punto de equilibrio, nombre del mes | 5 | ✅ |
| `ValidadorCuitTest` | Dígito verificador del CUIT, con y sin guiones, longitud incorrecta | 3 | ✅ |
| **Total** | | **35** | **✅ 35/35** |

## 3. Pruebas de integración

Levantan la aplicación completa (Spring Boot) contra una base MySQL de prueba (`costoclaro_test`), que Flyway borra y
vuelve a crear en cada corrida con las 13 migraciones y los datos demo. Hacen pedidos HTTP reales a la API, con
usuarios de cada rol.

| Clase | Prueba | Qué verifica | Tiempo | Resultado |
|---|---|---|---|---|
| `SeguridadIT` | `sinTokenPideIngresarNuevamente` | Sin sesión, la API responde 401 con "Tu sesión expiró. Ingresá nuevamente." | 0,00 s | ✅ |
| | `tokenInvalidoEsRechazado` | Un token inventado no da acceso | 0,00 s | ✅ |
| | `rutasPublicas` | Salud, rubros y la documentación de la API son públicas | 1,03 s | ✅ |
| | `contrasenaIncorrectaNoDaToken` | Contraseña incorrecta → 401 y ningún token | 0,06 s | ✅ |
| | `cincoIntentosFallidosBloqueanLaCuenta` | Historia #3: 5 intentos fallidos bloquean la cuenta, aun con la contraseña correcta | 0,36 s | ✅ |
| | `cadaRolSoloVeLoSuyo` | Tabla de accesos (punto 5): encargado, comercial, asesor, administrador del sistema y de empresa reciben 200 o 403 según corresponde | 0,41 s | ✅ |
| | `cerrarSesionInvalidaElToken` | Historia #4: el token de una sesión cerrada deja de valer; las otras sesiones siguen | 0,19 s | ✅ |
| | `cambiarContrasenaCierraLasDemasSesiones` | Historia #5: al cambiar la contraseña se cierran las demás sesiones y la actual sigue con un token nuevo | 0,35 s | ✅ |
| `AislamientoMultiempresaIT` | `otraEmpresaNoVeNiTocaLosDatosDeConservasDelValle` | Una empresa nueva no ve ni puede abrir, descargar ni borrar productos, insumos, historiales ni precios de otra empresa | 0,75 s | ✅ |
| `FlujoCosteoIT` | `aumentoDeInsumoRecalculaElCostoSinTocarElPrecio` | Subir el azúcar un 50 % recalcula el costo de la mermelada, no cambia el precio de venta, baja el margen real, guarda el historial, y la hoja de costos, la lista de precios (PDF y Excel), los 6 reportes (y sus PDF), las alertas y el panel responden | 1,86 s | ✅ |
| | `validacionesDevuelvenErroresPorCampo` | Los errores de validación llegan marcados en cada campo del formulario | 0,07 s | ✅ |
| `AuditoriaIT` | `cambioDeParametrosQuedaRegistradoConValorAnteriorYNuevo` | Cambiar el margen mínimo de 20 % a 27,5 % queda en el registro de cambios | 0,13 s | ✅ |
| | `cambioDeRecetaQuedaRegistradoYSoloLoVeElAdministrador` | El cambio de receta queda registrado con usuario; otros roles reciben 403 | 0,40 s | ✅ |
| `CorreosIT` | `recuperacionDeContrasenaConEnlaceDeUnSoloUso` | Historia #3: se envía el enlace, sirve una sola vez y desbloquea la cuenta | 0,41 s | ✅ |
| | `usuarioNuevoSinContrasenaRecibeInvitacion` | Historia #7: el usuario nuevo recibe la invitación y crea su contraseña | 0,40 s | ✅ |
| | `asesorNuevoRecibeInvitacionYAvisoAlCompartirAcceso` | Historias #28 y #33: invitación al asesor y aviso cuando una empresa le comparte sus costos | 0,37 s | ✅ |
| | `resumenDiarioDeAlertasSoloParaQuienLoActivo` | Historia #26, criterio 7: el resumen diario llega solo a quien lo activó | 0,17 s | ✅ |
| `RendimientoIT` | `recalculoDe200ProductosEnMenosDe3Segundos` | Requerimiento no funcional de rendimiento (ver apartado 4) | 11,27 s* | ✅ |
| **Total** | | | | **✅ 18/18** |

\* El tiempo de la prueba incluye la carga de los 200 productos; el recálculo en sí tarda 628 ms.

## 4. Rendimiento

La propuesta pide que el recálculo de costos de una empresa con 200 productos tarde menos de 3 segundos. `RendimientoIT`
crea una empresa con 200 productos con receta, mano de obra y presentación, cambia un precio y mide:

| Operación (empresa con 200 productos) | Tiempo medido | Límite |
|---|---|---|
| Recálculo completo de costos | **628 ms** | 3.000 ms ✅ |
| Listado de productos (`/api/productos`) | 43 ms | — |
| Panel de control (`/api/panel`) | 49 ms | — |
| Lista de precios (`/api/precios/lista`) | 43 ms | — |
| Reporte de costos (`/api/reportes/COSTOS`) | 798 ms | — |
| Listado de insumos (`/api/insumos`) | 5 ms | — |

Durante el Sprint 9 esta prueba detectó que el recálculo tardaba 3,1 s: Hibernate sincronizaba la base antes de cada
consulta del bucle. Se resolvió con `FlushModeType.COMMIT` en `CosteoServicio.recalcularEmpresa` y bajó a menos de 1 s.

## 5. Otras pruebas realizadas

| Prueba | Cómo se hizo | Resultado |
|---|---|---|
| **Instalación con Docker** | `docker compose up -d --build` en una PC con Windows 11 (proyecto de prueba en el puerto 8088). Se probó: salud, portada, rutas de la aplicación, Swagger, ingreso del administrador, registro de una empresa, empresa, unidades, insumos, productos, panel, alertas, lista de precios y su PDF. Después se hizo una copia de seguridad manual y se verificó que tuviera las tablas y los datos. | ✅ Todo respondió bien. Se corrigió que la primera copia de seguridad se tomaba antes de crear las tablas (ahora espera 5 minutos). |
| **Envío real de emails** | Con la cuenta de Gmail de CostoClaro (contraseña de aplicación) se registró una empresa de prueba. | ✅ El email de bienvenida llegó. Se corrigió un error ("Not in multipart mode") que solo aparecía con un servidor real. |
| **Recuperación de contraseña en el navegador** | "¿Olvidaste tu contraseña?" → mensaje genérico → enlace del email → nueva contraseña → ingreso con el aviso de éxito. | ✅ |
| **Registro de cambios en el navegador** | Mi empresa: margen mínimo de 20 % a 25 % → aparece en Registro de cambios con usuario, fecha, valor anterior y nuevo. | ✅ |
| **Diseño responsive** | Pantallas principales a 375 px (celular), 768 px (tableta) y escritorio con la herramienta de tamaño del navegador. | ✅ Menú desplegable en el celular, tablas con desplazamiento horizontal. |
| **Revisión de criterios de aceptación** | Cada uno de los 210 criterios de las 34 historias se revisó contra el código y la pantalla (documento 2). | ✅ 207 cumplidos, 3 con una diferencia explicada. Los 4 huecos encontrados en la revisión (navegación de la portada, filtros de usuarios, Cancelar en Mi perfil, cierre de sesiones) se corrigieron y se agregaron 2 pruebas automáticas. |

## 6. Cómo repetir las pruebas

Requisitos: Java 17 o superior, Maven y MySQL 8 con el usuario configurado en `backend/application-local.yml`. Las
pruebas de integración usan su propia base `costoclaro_test` (no tocan los datos reales).

```powershell
cd backend
mvn verify
```

Los resultados quedan en `backend/target/surefire-reports` (unitarias) y `backend/target/failsafe-reports`
(integración). Para el frontend:

```powershell
cd frontend
npm run build
```
