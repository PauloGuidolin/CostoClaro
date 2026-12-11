# 6. Guion de la defensa

Guion para presentar CostoClaro en unos **20 minutos de demostración** y 10 de preguntas. Usa los datos de ejemplo del
perfil `dev`, que se cargan solos en una base nueva: no hace falta preparar nada a mano y no se tocan datos reales.

## Antes de la defensa

1. Levantar el sistema con una **base nueva solo para la demo** (así siempre arranca igual):

   ```powershell
   cd backend
   $env:DB_NAME = "costoclaro_demo"; mvn spring-boot:run
   ```

   En otra terminal:

   ```powershell
   cd frontend
   npm run dev
   ```

   Abrir http://localhost:5173. Si la demo se repite, borrar antes la base `costoclaro_demo` para empezar de cero.
2. Usuarios de ejemplo (contraseña `Demo1234` para todos):

   | Usuario | Rol | Para mostrar |
   |---|---|---|
   | maria@demo.com | Administradora de "Conservas del Valle S.R.L." | Casi toda la demo |
   | jorge@demo.com | Encargado de producción | Permisos por rol |
   | lucia@demo.com | Responsable comercial | Permisos por rol |
   | asesor@demo.com | Asesor técnico del INTI (Ing. Pablo Ruiz) | Módulo INTI |
   | admin@demo.com | Administrador del sistema | Administración |

3. Tener abiertas en pestañas: la aplicación, Swagger (http://localhost:8080/swagger-ui.html) y la carpeta
   `backend/target/failsafe-reports` con los resultados de `mvn verify` (correrlo el día anterior).
4. Probar el proyector con la pantalla de la hoja de costos (es la más cargada).

## 1. El problema (2 min, sin computadora)

- Las pymes alimenticias de Mendoza suelen fijar precios "a ojo" o copiando a la competencia. Con inflación, el costo
  cambia todos los meses y el margen se come sin que nadie lo note.
- El INTI Mendoza las asiste, pero cada asesor arma planillas distintas y no puede medir el impacto de su trabajo.
- **CostoClaro**: sistema web multiempresa que calcula el costo real de cada producto a partir de la ficha técnica, lo
  mantiene al día con cada aumento y le da al INTI una vista de lectura, observaciones e indicadores del sector.

## 2. Recorrido como empresa (10 min) — `maria@demo.com`

| Paso | Pantalla | Qué hacer | Qué decir |
|---|---|---|---|
| 1 | Portada | Mostrar las secciones y tocar **Ingresar** | Página pública; cualquier pyme se registra sola (con validación de CUIT). |
| 2 | Panel | Señalar los 4 indicadores y el gráfico de margen | "Dulce de durazno 500 g" está **bajo el margen mínimo** (12 % contra 20 %). Cada indicador lleva a la lista filtrada. |
| 3 | Productos → Mermelada de durazno 454 g | Abrir la **hoja de costos** | Costo unitario **$ 1.427,02**, precio $ 2.200, margen real 35,1 %. Composición: materia prima, mano de obra, energía, envase e indirectos. Avisa que la pectina tiene el precio desactualizado. |
| 4 | Editar ficha técnica | Recorrer los 4 pasos sin guardar | Receta con merma por ingrediente, mano de obra por puesto, energía y presentaciones. El costo se calcula en vivo. Es el motor del punto 2.2 de la propuesta. |
| 5 | Insumos → Azúcar común tipo A | **Editar** y subir el precio un 30 % → Guardar | **Momento clave:** el precio nuevo se agrega al historial (no pisa el anterior) y el sistema recalcula todos los productos en el momento. |
| 6 | Volver a la hoja de la mermelada | Mostrar que subió el costo | El costo subió y el **precio de venta no cambió solo**: bajó el margen real. Decidir el precio es de la empresa. |
| 7 | Alertas (campana) | Abrir la campana | Si un producto quedó bajo el mínimo, aparece una alerta. También hay resumen diario por email. |
| 8 | Formación de precio | Mover el margen a 35 %, ver precio sugerido, redondeo y mayorista → Guardar | El precio queda en el historial con fecha y usuario. |
| 9 | Lista de precios | **Descargar PDF** | Lista para mandar a clientes, con el logo y los datos de la empresa. |
| 10 | Simulador | Agregar "Insumo: Azúcar +20 %" | Muestra cómo quedaría cada margen **sin guardar nada**. Los escenarios se pueden guardar y exportar. |
| 11 | Reportes | Abrir **Punto de equilibrio** y **Evolución de costos** | 6 reportes con vista previa, PDF y Excel. La evolución reconstruye cada mes con los precios históricos. |
| 12 | Mi empresa | Bajar al **Registro de cambios** | Auditoría: quién cambió qué, con valor anterior y nuevo. |

**Permisos (1 min):** cerrar sesión e ingresar como `jorge@demo.com`. El encargado de producción no ve Gastos fijos,
Simulador ni Usuarios, y si escribe la dirección a mano ve "No tenés permiso". Lo controla también el backend.

## 3. Módulo INTI (5 min)

| Paso | Usuario | Qué hacer | Qué decir |
|---|---|---|---|
| 1 | maria | **Asesoramiento** → compartir con Ing. Pablo Ruiz, todos los productos, 90 días | La empresa decide qué comparte y hasta cuándo. Puede revocarlo cuando quiera. El asesor recibe un email. |
| 2 | asesor | **Mis empresas** → Conservas del Valle | Ve los costos en **modo lectura**: no puede cambiar nada. |
| 3 | asesor | Dejar una **observación** sobre la mermelada (tema "Proceso y mermas") | A la empresa le llega una alerta. |
| 4 | asesor | **Intervenciones** → Nueva: "Reducción de merma en el pelado", producto mermelada | Guarda la línea de base. Después compara costo, merma, energía y margen, y estima el ahorro anual. |
| 5 | asesor | **Indicadores sectoriales** | Datos anónimos por rubro. Con menos de 5 empresas no se muestra nada, para que no se pueda identificar a ninguna (en la demo hay una sola empresa: se ve ese aviso). |
| 6 | admin | **Empresas** → suspender una empresa | El administrador no ve costos. Al suspender, la sesión de esa empresa se corta en el momento. |

## 4. Cómo está hecho (3 min)

- **Arquitectura:** frontend React + TypeScript + Material UI; backend Java 17 + Spring Boot con API REST y JWT;
  MySQL 8 con 29 tablas creadas por migraciones Flyway. Swagger documenta los endpoints (mostrar la pestaña).
- **Multiempresa:** el backend filtra cada consulta por la empresa del token, nunca por un dato del navegador. Una
  prueba automática verifica que otra empresa no puede ver ni tocar nada.
- **Pruebas:** 35 unitarias (el motor reproduce el ejemplo de la propuesta) y 18 de integración contra MySQL. Todas
  pasan. El recálculo de 200 productos tarda **628 ms** (la propuesta pide menos de 3 s).
- **Instalación:** Docker Compose con base de datos, backend, frontend, copia de seguridad diaria y HTTPS opcional.
- **Cumplimiento:** de los 210 criterios de aceptación, 207 cumplidos y 3 con una diferencia explicada (documento 2).

## 5. Preguntas probables

| Pregunta | Respuesta corta |
|---|---|
| ¿Por qué el precio no se actualiza solo cuando sube un insumo? | Porque el precio es una decisión comercial. El sistema avisa (alerta y margen en rojo) y sugiere el precio nuevo; la empresa decide. |
| ¿Cómo se calcula el costo? | Materia prima con su merma + mano de obra (tiempo × costo hora) + energía, por lote, dividido por las unidades útiles; más envase y gastos indirectos (tasa por hora de mano de obra). Es la fórmula del punto 2.2. |
| ¿Qué pasa si dos empresas usan el mismo insumo? | Cada empresa tiene sus propios insumos y precios; nada se comparte. |
| ¿Cómo se protege la información? | Contraseñas con BCrypt, sesiones JWT que vencen, bloqueo tras 5 intentos, permisos por rol en cada endpoint, cierre de sesión que invalida el token y aislamiento por empresa. |
| ¿Por qué no se pierden los precios viejos? | Cada cambio agrega un registro con fecha y usuario. Eso permite el historial, la evolución de costos y la línea de base de las intervenciones. |
| ¿Cómo garantizan el anonimato de los indicadores? | Se muestran solo con 5 empresas o más, cada empresa pesa lo mismo y solo participan las que lo aceptan en Mi empresa. |
| ¿Qué quedó afuera? | La foto de perfil (se usa la inicial), el asistente aparte después del registro (se usa Mi empresa + guía del panel) y el reemplazo automático de un envase al darlo de baja. |
| ¿Qué harías después? | Publicarlo en un servidor para que lo usen pymes reales, la auditoría de más cambios y un período de prueba gratis. |
