# CostoClaro · Manual de usuario

CostoClaro calcula cuánto cuesta elaborar cada producto de una pyme alimenticia, sugiere el precio de venta y avisa
cuando un aumento se come el margen. Además, los asesores del INTI Mendoza pueden acompañar a las empresas que les
comparten sus costos.

Este manual está organizado por tipo de usuario. Cada uno ve en el menú de la izquierda solo las secciones que le
corresponden. En el celular, el menú se abre con el botón ☰ arriba a la izquierda.

| Rol | Qué hace |
|---|---|
| Administrador de empresa | Todo lo de su empresa: datos, parámetros, usuarios, costos, precios, reportes y asesoramiento |
| Encargado de producción | Insumos, envases, mano de obra, recetas (fichas técnicas) |
| Responsable comercial | Precios, simulador, reportes y comparativa (no modifica recetas ni insumos) |
| Asesor técnico (INTI) | Ve las empresas que le compartieron sus costos, deja observaciones, registra intervenciones y consulta los indicadores del sector |
| Administrador del sistema | Empresas, asesores y catálogos generales (no ve los costos de ninguna empresa) |

---

## 1. Primeros pasos

### 1.1 Registrar la empresa
1. En la portada, tocá **Registrar empresa**.
2. Completá razón social, CUIT (se verifica el dígito), rubro, localidad, tu nombre, email y una contraseña
   (mínimo 8 caracteres, con al menos una letra y un número). Aceptá los términos.
3. Al terminar ingresás directamente como **administrador de la empresa** y te llega un email de bienvenida.

### 1.2 Ingresar
- Email y contraseña. Con **Recordarme** la sesión dura 7 días; si no, 8 horas.
- Después de 5 intentos fallidos la cuenta se bloquea 15 minutos.
- Si la sesión vence, el sistema te pide ingresar nuevamente y te devuelve a la pantalla donde estabas.
- **Cerrar sesión** (menú del usuario) invalida la sesión en el servidor: aunque alguien haya copiado el acceso, deja de
  funcionar.
- **¿Olvidaste tu contraseña?**: escribí tu email y te llega un enlace para crear una contraseña nueva. El enlace sirve
  una sola vez y vence a los 30 minutos. Por seguridad, el mensaje en pantalla es el mismo aunque el email no esté
  registrado. Al guardar la contraseña nueva la cuenta también se desbloquea.

### 1.3 Orden recomendado para cargar los datos
El **Panel** muestra una guía de primeros pasos. El orden que conviene seguir es:

1. **Mi empresa → Parámetros de costeo**: precio del kWh y del m³ de gas, horas mensuales de mano de obra, margen
   mínimo, IVA y cada cuántos días un precio se considera desactualizado.
2. **Insumos** y **Envases** con sus precios.
3. **Mano de obra** (puestos) y **Gastos fijos** del mes.
4. **Categorías** de productos.
5. **Productos**: la ficha técnica de cada uno.
6. **Lista de precios** / **Formación de precio**.

---

## 2. Administrador de empresa

### 2.1 Mi empresa
- **Datos de la empresa**: razón social, CUIT, rubro, condición frente al IVA, domicilio y localidad.
- **Logo**: aparece en el membrete de todos los PDF (hoja de costos, lista de precios, reportes).
- **Parámetros de costeo**: cuando cambiás uno, todos los productos se recalculan solos.
- **Participar de los indicadores sectoriales del INTI (datos anónimos)**: habilita la sección *Comparativa* (ver 2.11).
- **Registro de cambios** (al pie de la página): quién cambió cada parámetro de costeo o los ingredientes de una receta,
  cuándo, y los valores anterior y nuevo. Se puede filtrar por *Parámetros* o *Recetas*. Los registros no se pueden
  modificar ni borrar.

### 2.2 Usuarios
Alta de usuarios con su rol (encargado de producción, responsable comercial u otro administrador). La contraseña
inicial es opcional: si la dejás vacía, el usuario recibe un **email de invitación** para crear su propia contraseña
(el enlace vence a los 7 días); si la completás, le llega un aviso de que tiene cuenta y la contraseña se la pasás vos.
Cada uno puede cambiarla después desde **Mi perfil** (menú del usuario, arriba a la derecha); al cambiarla se cierran
sus sesiones abiertas en otros dispositivos. Un usuario dado de baja ya no puede ingresar. La lista tiene buscador por
nombre o email y filtros por rol y estado.

### 2.3 Insumos
- **Nuevo insumo**: nombre, categoría, unidad de medida, cómo lo comprás (por ejemplo "Bolsa (50 kg)"), precio de
  compra, cantidad por compra, merma (%) y proveedor. El sistema calcula el **precio por unidad**.
- **Editar el precio** no pisa el anterior: queda en el **historial de precios** (ícono de reloj), que también se
  exporta a Excel.
- Un insumo con el precio viejo se marca como **desactualizado**.
- **Actualización masiva**: elegí varios insumos y aplicá un porcentaje de aumento. Antes de confirmar se ve cuántos
  productos se afectan y cuántos quedarían debajo del margen mínimo.
- No se puede dar de baja un insumo que se usa en una receta.

### 2.4 Envases
Igual que los insumos. En **¿Cómo lo comprás?** elegí:
- **Por pack**: precio del pack y unidades por pack (por ejemplo, pack de 50 potes a $ 5.000 → $ 100 por unidad).
- **Por unidad**: precio de cada envase.

### 2.5 Mano de obra
Cada puesto lleva sueldo bruto mensual, cargas sociales (%) y horas mensuales; el sistema calcula el **costo hora**.
También se puede ingresar el costo hora directamente.

### 2.6 Gastos fijos
Alquiler, servicios, sueldos administrativos, etc., cargados por mes. Se reparten entre los productos según el
criterio de prorrateo elegido en *Mi empresa*.

### 2.7 Productos y ficha técnica
**Nuevo producto** abre la ficha técnica en 4 pasos. A la derecha se ve el costo calculado en el momento.

1. **Datos generales**: nombre, categoría, tipo (producto terminado o semielaborado), rendimiento por lote (por ejemplo
   210 frascos de 454 g), merma del proceso y, opcionalmente, el **tipo de producto del sector** (sirve para la
   comparativa).
2. **Ingredientes**: insumos o semielaborados con su cantidad por lote. Las unidades se convierten solas (g ↔ kg, etc.).
3. **Proceso**: horas de cada puesto, consumo de energía (kWh) y gas (m³) del lote.
4. **Presentaciones**: cada forma de venta (por ejemplo, frasco de 454 g o caja x 12) con sus envases.

Un **semielaborado** (por ejemplo, pulpa de durazno) se usa como ingrediente de otros productos.

Desde la lista de productos podés **duplicar** una ficha, darla de baja o abrir su **hoja de costos**:
composición del costo, desglose por lote y por unidad, insumos con precio desactualizado y **Descargar PDF**.

> Cuando cambia el precio de un insumo, un puesto, un gasto fijo o un parámetro, **todos los productos se recalculan
> solos**. El precio de venta no cambia: lo que baja es el margen real, y se genera una alerta si queda debajo del mínimo.

### 2.8 Formación de precio y lista de precios
- En la hoja de costos, **Formación de precio**: elegí el margen, el descuento mayorista y el redondeo. Se ve el precio
  sugerido con y sin IVA. Al **fijar el precio** queda guardado en su historial.
- **Lista de precios**: todos los productos con su costo, precio y margen real. Se exporta a **Excel** o **PDF** con el
  logo de la empresa.

### 2.9 Panel y alertas
- **Panel**: productos activos, productos bajo el margen mínimo, insumos desactualizados, margen por producto y los
  mayores aumentos de los últimos 30 días. Cada indicador lleva a la lista filtrada.
- **Alertas** (campana arriba a la derecha): margen bajo el mínimo, precios desactualizados y novedades del
  asesoramiento. Se resuelven solas cuando el problema se corrige.
- **Resumen por email**: en **Mi perfil → Avisos por email** el administrador puede activar un resumen diario. Todas las
  mañanas recibe las alertas nuevas del último día; si no hay ninguna, no le llega nada.

### 2.10 Simulador y reportes
- **Simulador**: "¿qué pasa si el azúcar sube 20 % y la luz 15 %?". Muestra el costo y el margen de cada producto con
  esos supuestos, sin cambiar nada. Los escenarios se guardan y se exportan a Excel.
- **Reportes**: costos por producto, ranking de rentabilidad, evolución de costos, punto de equilibrio, variación de
  precios de insumos y gastos fijos. Cada uno con vista previa, **PDF** y **Excel**.

### 2.11 Comparativa con tu rubro
Requiere activar la participación en *Mi empresa*. Muestra tu valor, el promedio del rubro y el rango típico de:
merma por tipo de producto, energía por kg, peso del envase, peso de la mano de obra y margen promedio.

- Nunca se ven datos de otras empresas: solo promedios. Además, un indicador aparece recién cuando hay **al menos 5
  empresas** en el grupo. Antes de eso se muestra "Datos insuficientes para preservar el anonimato".
- Donde estás peor que el promedio, se estima cuánto bajaría tu costo si llegaras al promedio.
- **Solicitar asistencia al INTI**: envía un pedido a los asesores con el tema ya completado. Su estado se ve en la
  misma pantalla.

### 2.12 Asesoramiento e intervenciones
- **Asesoramiento**: compartí tus costos con un asesor del INTI. Elegís el asesor, a qué tiene acceso (toda la empresa
  o algunos productos) y hasta qué fecha; el asesor recibe un email con el aviso. Podés revocar el acceso cuando quieras. Las observaciones que deja el asesor
  llegan como alertas; cuando las resolvés, marcalas como **atendidas**.
- **Intervenciones**: las asistencias técnicas que registró el asesor y su **impacto**, es decir, cuánto bajó el costo
  de los productos desde la línea de base. Para estimar el ahorro anual, cargá el **volumen anual** en la hoja de costos
  del producto.

---

## 3. Encargado de producción
Ve y edita insumos, envases, mano de obra, categorías y productos (fichas técnicas). Consulta la lista de precios y
las alertas, pero no fija precios, no ve reportes ni el simulador y no administra la empresa. Ver secciones 2.3 a 2.7.

## 4. Responsable comercial
Consulta insumos, productos y hojas de costos. Fija precios (2.8) y usa el simulador, los reportes y la comparativa
(2.10 y 2.11). No modifica recetas ni insumos.

---

## 5. Asesor técnico del INTI
- **Mis empresas**: las empresas que te compartieron sus costos, con productos bajo el margen mínimo y la fecha hasta
  la que tenés acceso. Al entrar a una ves sus productos y hojas de costos (solo lectura).
- **Observaciones**: recomendaciones a la empresa sobre un producto o en general. La empresa las ve como alerta y las marca
  como atendidas cuando las resuelve.
- **Intervenciones**: registrá una asistencia (título, tipo, productos involucrados, fecha de inicio y fin). El sistema
  guarda la **línea de base** de costos y muestra el impacto: variación del costo, ahorro estimado y evolución mensual.
  Se exporta a PDF.
- **Indicadores sectoriales**: elegí rubro y mes. Muestra empresas participantes, productos analizados, merma promedio,
  peso de la energía, energía por kg por rubro, composición promedio del costo y procesos con mayor dispersión de merma
  (oportunidad Alta / Media / Baja). Se exporta a PDF y Excel. Con menos de 5 empresas no se muestran datos. Los
  indicadores de cada mes se guardan solos el último día del mes.
- **Solicitudes**: pedidos de asistencia de las empresas, con datos de contacto. Marcalos como atendidos.

---

## 6. Administrador del sistema
- **Empresas**: resumen de cada empresa (CUIT, rubro, localidad, usuarios y fecha de alta) sin ver sus costos. **Suspender** corta
  el acceso de todos sus usuarios en el momento; **Reactivar** lo devuelve.
- **Asesores**: alta de asesores del INTI con organismo y especialidad. Si no le ponés contraseña inicial, el asesor
  recibe un email para crear la suya. Al dar de baja un asesor se
  revocan sus accesos a las empresas.
- **Rubros**: los que se ofrecen al registrar una empresa.
- **Tipos de producto**: catálogo común (por ejemplo "Duraznos en almíbar") que usan la comparativa y los indicadores
  sectoriales.
- **Unidades de medida**: unidades y sus equivalencias (g, kg, ml, l, unidad, etc.).

---

## 7. Preguntas frecuentes
**¿Por qué cambió el margen de un producto si no toqué el precio?**
Porque subió algún costo (un insumo, la luz, un sueldo). Revisá la alerta: dice qué cambio lo causó.

**El costo de un producto aparece vacío.**
Falta un dato en su ficha técnica, por ejemplo un ingrediente sin precio o un insumo dado de baja. La hoja de costos
indica qué falta.

**¿Otra empresa puede ver mis costos?**
No. Cada empresa ve solo sus datos. Un asesor ve solo lo que vos le compartís y hasta la fecha que elegiste. Los
indicadores del sector son anónimos y nunca se muestran con menos de 5 empresas.

**Me bloqueé por intentos fallidos.**
Esperá 15 minutos y volvé a intentar, o usá **¿Olvidaste tu contraseña?** en la pantalla de ingreso: al crear una
contraseña nueva la cuenta se desbloquea en el momento.

**No me llegan los emails.**
Revisá la carpeta de correo no deseado. Si tampoco están ahí, puede que el servidor no tenga configurado el envío de
emails: avisale a quien administra la instalación (ver el anexo).

---

## Anexo: instalación con Docker (para quien administra el servidor)

1. Instalar Docker Desktop (Windows/Mac) o Docker Engine (Linux).
2. En la carpeta del proyecto, copiar `.env.example` como `.env` y completar: contraseña de la base, clave JWT (32
   caracteres o más), email y contraseña del primer administrador del sistema.
3. Para que se envíen los emails (recuperación de contraseña, invitaciones y resumen de alertas), completar en `.env`
   `URL_PUBLICA` (la dirección con la que se entra a la aplicación) y los datos `SMTP_…` del servidor de correo. Con
   Gmail: `SMTP_HOST=smtp.gmail.com`, `SMTP_PUERTO=587`, la cuenta en `SMTP_USUARIO` y una *contraseña de aplicación*
   (Cuenta de Google → Seguridad → Contraseñas de aplicaciones) en `SMTP_PASSWORD`. Sin estos datos el sistema funciona
   igual, pero los emails solo se escriben en el log del backend.
4. Ejecutar `docker compose up -d --build`.
5. Abrir `http://localhost` (o la dirección del servidor). La documentación de la API está en `/swagger-ui.html`.
6. Copias de seguridad: se guardan todos los días en la carpeta `respaldos/` y se conservan 30 días. Para restaurar
   una copia:
   `gunzip -c respaldos/costoclaro-AAAA-MM-DD.sql.gz | docker compose exec -T db mysql -uroot -p<clave> costoclaro`.
7. Con un dominio propio y HTTPS: completar `DOMINIO` en `.env`, poner `PUERTO_WEB=8081` y ejecutar
   `docker compose --profile https up -d --build`. El certificado se obtiene y se renueva solo.
