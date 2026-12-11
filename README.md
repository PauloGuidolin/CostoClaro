# CostoClaro

**Sistema web de costeo de productos alimenticios para pymes**, con asesoramiento técnico del INTI Mendoza.

Proyecto de Prácticas Profesionales · Tecnicatura Universitaria en Programación · UTN Facultad Regional Mendoza
Alumno: Paulo Guidolin · Tutora: Patricia Lucero (INTI Mendoza)

La propuesta completa (actores, módulos, historias de usuario, maquetas, modelo de datos y planificación) está en
[`docs/CostoClaro - Propuesta de Proyecto.pdf`](docs/).

## Tecnologías

| Capa | Tecnología |
|---|---|
| Frontend | React 19 + TypeScript + Vite + Material UI |
| Backend | Java 17+ · Spring Boot 3.4 · Spring Security (JWT) · Spring Data JPA |
| Base de datos | MySQL 8 · migraciones con Flyway |

## Estructura

```
costoclaro/
├── backend/    API REST (Spring Boot)
├── frontend/   Aplicación web (React)
├── docs/       Propuesta del proyecto y manual de usuario
└── docker-compose.yml   Instalación completa con Docker
```

## Cómo ejecutarlo (Windows)

### Requisitos
- Java 17 o superior (`java -version`)
- Maven 3.9+ (`mvn -v`)
- Node.js 20 o superior (`node -v`)
- MySQL 8 corriendo en el puerto 3306

### 1. Backend

```powershell
cd backend
copy application-local.yml.example application-local.yml
# Editá application-local.yml y poné tu usuario y contraseña de MySQL
mvn spring-boot:run
```

La base de datos `costoclaro` se crea sola y Flyway arma las tablas. Con el perfil `dev` (el predeterminado) se cargan
usuarios de prueba, todos con la contraseña **Demo1234**:

| Email | Rol |
|---|---|
| maria@demo.com | Administrador de empresa |
| jorge@demo.com | Encargado de producción |
| lucia@demo.com | Responsable comercial |
| asesor@demo.com | Asesor técnico (INTI) |
| admin@demo.com | Administrador del sistema |

Verificá que funcione en http://localhost:8080/api/salud

### 2. Frontend

En otra terminal:

```powershell
cd frontend
npm install
npm run dev
```

Abrí http://localhost:5173

### Tests

```powershell
cd backend
mvn test     # pruebas unitarias (motor de costeo, cálculo sectorial)
mvn verify   # además, pruebas de integración contra MySQL
```

Las pruebas de integración (`*IT.java`) usan una base aparte, `costoclaro_test`, que se borra y se vuelve a crear en cada
corrida: nunca tocan la base `costoclaro`. Cubren seguridad y permisos por rol, aislamiento entre empresas, el flujo
completo de costeo (cambio de precio → recálculo → margen → alertas → PDF/Excel/reportes) y rendimiento con 200 productos.

### Documentación de la API

Con el backend corriendo: http://localhost:8080/swagger-ui.html (Swagger / OpenAPI). Para probar endpoints protegidos,
ingresá con `POST /api/auth/login`, copiá el token y pegalo en **Authorize**.

## Instalación en un servidor (Docker)

Requiere [Docker](https://www.docker.com/) con Docker Compose. Levanta la base de datos, la API, la aplicación web y una
copia de seguridad diaria de la base (se guardan los últimos 30 días en `respaldos/`).

```powershell
copy .env.example .env
# Editá .env: contraseña de la base, clave JWT y email/contraseña del primer administrador del sistema
docker compose up -d --build
```

Abrí http://localhost (o el puerto de `PUERTO_WEB`). En producción no se cargan usuarios de prueba: ingresá con el
`ADMIN_EMAIL` del `.env` y registrá las empresas desde la portada. Con un dominio propio, definí `DOMINIO` y usá
`docker compose --profile https up -d --build` para tener HTTPS automático. Más detalles en el anexo del
[manual de usuario](docs/Manual%20de%20usuario.md).

## Manual de usuario

[`docs/Manual de usuario.md`](docs/Manual%20de%20usuario.md): guía por rol (administrador de empresa, encargado de
producción, responsable comercial, asesor del INTI y administrador del sistema) y preguntas frecuentes.


## Carpeta final

[`docs/carpeta-final/`](docs/carpeta-final/README.md): verificación de los criterios de aceptación de las 34 historias,
resultados de las pruebas, modelo de datos, capturas de todas las pantallas y guion de la defensa.

## Estado del desarrollo

| Sprint | Contenido | Estado |
|---|---|---|
| 0 | Estructura del proyecto, modelo de datos inicial | ✅ |
| 1 | Acceso (registro, login JWT, roles), Mi empresa, usuarios, perfil · motor de costeo con tests | ✅ |
| 2 | Unidades de medida, insumos, envases e historial de precios | ✅ |
| 3 | Actualización masiva, mano de obra, gastos fijos, categorías | ✅ |
| 4 | Ficha técnica (asistente de 4 pasos) y cálculo de costos | ✅ |
| 5 | Hoja de costos, formación de precio, lista de precios | ✅ |
| 6 | Panel, alertas, simulador | ✅ |
| 7 | Reportes y administración del sistema | ✅ |
| 8 | Asesoramiento INTI, intervenciones, indicadores sectoriales | ✅ |
| 9 | Pruebas de integración, Swagger, despliegue con Docker, manual de usuario | ✅ |

## Licencia

© 2026 Paulo Guidolin. Todos los derechos reservados. Ver [LICENSE](LICENSE).
