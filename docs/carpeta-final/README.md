# Carpeta final · CostoClaro

**Práctica Profesional** · Tecnicatura Universitaria en Programación · UTN Facultad Regional Mendoza
**Autor:** Paulo Guidolin · **Tutora:** Patricia Lucero (bromatóloga, INTI Mendoza) · **Fecha:** diciembre de 2026

CostoClaro es un sistema web multiempresa de costeo de productos alimenticios para pymes de Mendoza. Tiene además un
módulo para los asesores técnicos del INTI Mendoza. Esta carpeta reúne lo que pide el punto 11.1 de la propuesta
("Carpeta final de la práctica profesional con historias de usuario, maquetas, modelo de datos y resultados de las
pruebas").

## Contenido

| N.º | Documento | Qué tiene |
|---|---|---|
| 1 | [Propuesta de proyecto](../CostoClaro%20-%20Propuesta%20de%20Proyecto.pdf) | Especificación original: alcance, 34 historias de usuario con criterios de aceptación y **maquetas**, fórmulas de costeo, tabla de accesos y plan de sprints. |
| 2 | [Historias de usuario y criterios](2%20-%20Historias%20de%20usuario%20y%20criterios.md) | Verificación de los 210 criterios de aceptación contra el sistema terminado, con la pantalla, el código y las pruebas de cada historia. |
| 3 | [Resultados de las pruebas](3%20-%20Resultados%20de%20las%20pruebas.md) | 35 pruebas unitarias y 18 de integración (todas pasan), rendimiento, prueba de instalación con Docker y de emails. |
| 4 | [Modelo de datos](4%20-%20Modelo%20de%20datos.md) | Diagrama entidad-relación y las 29 tablas con sus columnas, generado desde la base real. |
| 5 | [Capturas de pantalla](5%20-%20Capturas%20de%20pantalla.md) | Las 38 pantallas del sistema terminado (comparables con las maquetas de la propuesta). |
| 6 | [Guion de la defensa](6%20-%20Guion%20de%20la%20defensa.md) | Demostración paso a paso con los datos de ejemplo y preguntas probables. |
| — | [Manual de usuario](../Manual%20de%20usuario.md) | Uso del sistema para cada rol, instalación con Docker y preguntas frecuentes. |

## Resumen del resultado

| Entregable de la propuesta (punto 11.1) | Estado |
|---|---|
| Código fuente en un repositorio Git | ✅ https://github.com/PauloGuidolin/CostoClaro (un commit por etapa) |
| Documentación de la API (Swagger) | ✅ `/swagger-ui.html` |
| Manual de usuario | ✅ `docs/Manual de usuario.md` |
| Carpeta final | ✅ esta carpeta |
| Sistema desplegado y accesible para la evaluación | Listo para instalar con Docker Compose (`docker-compose.yml`, HTTPS opcional); falta publicarlo en un servidor |

- **Historias de usuario:** las 34 implementadas; 207 de 210 criterios cumplidos tal cual y 3 con una diferencia
  explicada.
- **Pruebas:** 53 automáticas, todas pasan. Recálculo de 200 productos en 628 ms (se pedía menos de 3 s).
- **Tecnología:** React 19 + TypeScript + Material UI · Java 17 + Spring Boot 3.4 + Spring Security (JWT) · MySQL 8 con
  migraciones Flyway · Docker Compose.

## Plan de sprints cumplido

| Sprint | Contenido |
|---|---|
| 0–1 | Estructura, registro e ingreso con JWT, roles, Mi empresa, usuarios, perfil, motor de costeo |
| 2 | Unidades de medida, insumos, historial de precios, envases, exportación a Excel |
| 3 | Actualización masiva, mano de obra, gastos fijos, categorías |
| 4 | Productos y ficha técnica en 4 pasos, recálculo automático |
| 5 | Hoja de costos, formación de precio, lista de precios (PDF y Excel) |
| 6 | Alertas, panel principal, simulador de escenarios |
| 7 | Reportes y administración del sistema |
| 8 | Asesoramiento del INTI, intervenciones, indicadores sectoriales y comparativa |
| 9 | Pruebas de integración y de rendimiento, Swagger, Docker, manual de usuario |
| Cierre | Registro de cambios, emails (recuperación, invitaciones, resumen de alertas), cierre de sesión en el servidor y revisión de criterios |
