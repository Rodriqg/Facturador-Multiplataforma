# Entregables

```
E0 contrato + limpieza (Claude)                         ✅ base de todo
 ├─► E1  backend: clientes + productos       (Codex)    backend/
 ├─► E1b pruebas de contrato                 (Copilot)  contrato/pruebas/
 ├─► E2  app: base + clientes + productos    (Codex)    app/
 └─► E3  investigación SUNAT                 (Gemini)   docs/investigacion/
E1 ─► E4  backend: ventas + numeración + auth
E2 ─► E5  app: flujo "Nueva venta" + offline
E3+E4 ─► E6  adaptador de emisión (entorno de pruebas)
E4+E5+E6 ─► E7  integración real + PDF por WhatsApp
```

Ola 1 (en paralelo): **E1, E1b, E2, E3**. Ninguno depende de otro. ✅ cerrada.

Ola 3 (en paralelo): **E4** (backend) y **E5** (app). No se tocan: uno vive en
`backend/` y el otro en `app/`, y E5 trabaja contra el repositorio falso hasta E7.
✅ cerrada: PR #2 y PR #3 mezclados el 2026-12-13.

Ola 4: **E6**, el adaptador de emisión contra el entorno de pruebas de SUNAT.
✅ cerrada: PR #4 mezclado el 2026-12-13. Quedó un hallazgo para E7 en
`docs/pendientes-tecnicos.md` (el poller no se rinde nunca ni avisa).

Ola 5 (siguiente): **E7**, integración real + PDF con QR + envío por WhatsApp.

---

## E1 · Backend: clientes y productos — `Codex` — carpeta `backend/`

**Stack:** Java 21, Spring Boot 4.x (última estable), Maven wrapper, PostgreSQL 17, Flyway, Spring Data JPA, Bean Validation, Testcontainers. Paquete base `pe.vidrieria.facturador`, organizado por módulo (`cliente`, `producto`, `consulta`, `comun`), no por capa técnica global.

**Alcance:**
- `docker-compose.yml` en `backend/` con PostgreSQL; `application.yml` lee la conexión de variables de entorno; `.env.example`.
- Migración Flyway `V1` con tablas `cliente`, `producto` y `producto_precio_historial` según `modelo-datos.md`. Cada cambio de `precio_con_igv` agrega una fila al historial.
- Endpoints `/api/v1/clientes`, `/api/v1/clientes/{id}`, `/api/v1/productos`, `/api/v1/productos/{id}` **exactamente** como en `openapi.yaml`: búsqueda `q`, paginación, `actualizado_desde`, `incluir_inactivos`, idempotencia por `id` (200 / 201 / 409).
- `/api/v1/consultas/documento/{tipo}/{numero}`: interfaz `ConsultaDocumentoPort` con una implementación falsa que responde 503. La real llega después de E3.
- Validaciones: DNI 8 dígitos; RUC 11 dígitos **con dígito verificador**; documento único por tipo (409); `SIN_DOCUMENTO` no lleva número (se permiten varios).
- Errores en `application/problem+json` con `codigo` y `errores[]`.
- Jackson en snake_case; dinero serializado como string con 2 decimales.
- Seguridad: por ahora todo abierto, **solo** escuchando en localhost (la auth llega en E4). CORS cerrado.

**Aceptación:**
- [ ] `./mvnw verify` pasa (tests de integración con Testcontainers).
- [ ] Tests de: RUC válido/inválido, idempotencia (mismo id + mismo cuerpo → 200; mismo id + otro cuerpo → 409), búsqueda, paginación y `actualizado_desde`.
- [ ] `docker compose up` + `./mvnw spring-boot:run` levanta y responde `GET /api/v1/productos`.
- [ ] Sin credenciales en el repo.

## E1b · Pruebas de contrato — `Copilot` — carpeta `contrato/pruebas/`

**Alcance:** suite que verifica que **cualquier** backend cumple `openapi.yaml`, ejecutable contra una URL base (`BASE_URL`).
- Python 3.12 + pytest + Schemathesis (pruebas generadas desde el spec) para `/clientes` y `/productos`.
- Además, pruebas de escenario escritas a mano: crear → leer → editar → desactivar; idempotencia 200/409; RUC con dígito verificador malo → 400; paginación.
- Debe poder correrse **antes** de que exista el backend, contra un mock: `npx @stoplight/prism-cli mock contrato/openapi.yaml`.
- `contrato/pruebas/README.md` con los comandos.

**Aceptación:**
- [ ] `pytest` corre contra Prism sin errores de configuración (las pruebas que necesitan estado real pueden marcarse `@pytest.mark.backend_real` y saltarse en el mock).
- [ ] Ningún archivo fuera de `contrato/pruebas/`.

## E2 · App: base, clientes y productos — `Codex` — carpeta `app/`

**Stack:** Flutter estable, Android como objetivo principal. Riverpod (estado), go_router (navegación), dio (HTTP), drift (SQLite local), `decimal` (dinero), `uuid`. Estructura por funcionalidad: `lib/features/{inicio,clientes,productos}/`, `lib/core/{api,db,tema}/`.

**Alcance:**
- Modelos Dart que reflejan `Cliente` y `Producto` del contrato (fromJson/toJson en snake_case, dinero como `Decimal`).
- Repositorio con interfaz + **implementación falsa en memoria** (con unos 10 productos de vidriería de ejemplo). Todavía no hay backend.
- Pantalla **Inicio**: botones grandes "Nueva boleta", "Nueva factura", "Cotización" (deshabilitados, llegan en E5), "Clientes", "Productos".
- **Clientes**: lista con buscador, crear y editar (tipo de documento, número, nombre, dirección opcional, teléfono, casilla "cliente frecuente"). `SIN_DOCUMENTO` solo pide el nombre. Valida DNI de 8 dígitos y RUC de 11 dígitos con dígito verificador.
- **Productos**: lista con buscador, crear y editar: nombre, **tipo de precio** ("por unidad" o "por pie²") y precio con IGV. Si es por pie², la etiqueta dice "Precio del pie² (S/)".
- Datos falsos realistas: planchas y cortes de vidrio incoloro 2/3/4/5.5/6 mm, espejos 2/3 mm, silicona, ventanas de fierro con vidrio.
- Diseño para usuarios **no técnicos**: letra grande, botones de al menos 48dp, pocos campos por pantalla, todo en español.

**Aceptación:**
- [ ] `flutter analyze` sin errores; `flutter test` pasa (tests de modelos JSON, validación RUC/DNI y al menos un widget test por pantalla).
- [ ] `flutter run` en un emulador Android muestra el flujo completo con datos falsos.
- [ ] Capturas de pantalla en el PR.

## E4 · Backend: ventas, numeración y auth — `Codex` — carpeta `backend/`

**Depende de:** E1 (ya mezclado). Mismo stack y mismas convenciones que E1.

**Alcance:**
- `/auth/login` con JWT según `openapi.yaml`: devuelve `token`, `expira_en` y `usuario`.
  Contraseñas con bcrypt. El resto de endpoints pasa a exigir `Authorization: Bearer`.
  El secreto del JWT **por variable de entorno**, nunca en el repo; agrégalo a `.env.example`.
- Migración Flyway `V2` con `venta`, `venta_item`, `cuota`, `serie` y `usuario`.
- `/ventas` (POST y GET), `/ventas/vista-previa`, `/ventas/{id}`, `/ventas/{id}/convertir`
  y `/ventas/{id}/anular`, **exactamente** como el contrato.
- **Numeración**: el servidor asigna `serie` y `correlativo` al numerar, en la misma
  transacción que crea la venta. Sin huecos y sin duplicados **bajo concurrencia**:
  esto se prueba, no se asume (ver aceptación).
- **Idempotencia**: la app genera el `id` de la venta. Reenviar el mismo `id` devuelve la
  venta ya numerada, **no** crea otra ni consume otro correlativo.
- **Cálculo de totales** según "Reglas de cálculo" de `modelo-datos.md` v0.3.
  `BigDecimal` y `HALF_UP`; **nunca** `double`. `vista-previa` usa el mismo código que
  el alta: si dan distinto, es un bug.
- Máquina de estados de `venta` tal cual el contrato. `RECHAZADA` consume el correlativo.
  Todavía **no** se envía nada a SUNAT: el estado llega hasta `NUMERADA` y la cola de
  envío es una interfaz con implementación falsa (lo real es E6).
- `FACTURA` exige cliente con `RUC`. `CREDITO` exige `cuotas` que sumen el `total`.
- En `FACTURA`, el servidor agrega `CTA. DETRACC: <cuenta>` a `observacion` si está
  configurada. **Ojo:** no es marcado formal de detracción y en v0 no lo será;
  lee la sección "Fuera de v0" del contrato antes de tocar esto.

**Fuera de alcance:** PDF y QR (`/ventas/{id}/pdf`), envío real a SUNAT, notas de crédito.

**Aceptación:**
- [ ] Los **6** casos de cálculo obligatorios de `modelo-datos.md` existen como tests y pasan,
      **incluidos los dos reales** (boleta de 123.00 y factura de 1,760.00).
- [ ] Un test de **concurrencia**: N hilos numerando a la vez sobre la misma serie no
      producen huecos ni correlativos repetidos. Sin este test el entregable no se mezcla.
- [ ] Un test de idempotencia: el mismo `id` enviado dos veces no consume dos correlativos.
- [ ] `/ventas/vista-previa` y `/ventas` dan los mismos totales para la misma entrada.
- [ ] Todo verde contra PostgreSQL real (Testcontainers), con la salida pegada en el PR.

---

## E5 · App: flujo "Nueva venta" y offline — `Copilot` — carpeta `app/`

**Depende de:** E2 (ya mezclado). No esperes a E4: contra el repositorio falso.

**Alcance:**
- Flujo **Nueva venta** desde Inicio (boleta, factura y cotización): elegir cliente,
  agregar ítems, ver totales, confirmar.
- **Precio sugerido** para productos `POR_PIE2`, con la fórmula del contrato v0.3:
  `pie2 = round4(ancho_cm × alto_cm / 900)`. **El divisor es 900, no 929.0304** — es la
  convención del rubro y la diferencia es la merma del corte. Redondeo al `redondeo_paso`
  del emisor: **hacia abajo si el cliente es frecuente, hacia arriba si es nuevo**.
  Los dos casos de prueba del contrato (30×50 → 1.6667 y 13×50 → 0.7222) van como tests.
- Dinero con el paquete `decimal`, `HALF_UP`, **nunca** `double`. La vista previa de
  totales usa la misma regla que el servidor.
- `SIN_DOCUMENTO` solo en boleta y solo hasta `total <= "700.00"`; desde ahí la app pide
  documento. Pasado `"2000.00"`, un aviso de bancarización que **informa y no bloquea**.
- **Offline con drift**: la venta se crea y se guarda local aunque no haya señal, con cola
  de sincronización y reintentos. La app **nunca** se queda esperando al servidor.

**Dos arreglos de `docs/pendientes-ui.md`, no opcionales:**
- **Se puede retroceder.** Hoy Inicio usa `context.go()`, que reemplaza la pila: en Android
  el botón de atrás **cierra la app**. Cambia a `context.push()` y deja un test que
  compruebe que desde Clientes se vuelve a Inicio.
- **El formulario de crear no va apretado en celular.** Pantalla completa en vez de hoja
  modal cuando la pantalla es angosta, o una hoja de altura completa con el botón Guardar
  siempre visible.

**Fuera de alcance:** dashboard en Inicio, PDF, envío a SUNAT.

**Aceptación:**
- [ ] `flutter analyze` sin errores y `flutter test` en verde, con la salida pegada.
- [ ] Tests del precio sugerido con los dos casos del contrato, y del redondeo
      hacia abajo/arriba según si el cliente es frecuente.
- [ ] Un test que apague la red y compruebe que la venta igual se guarda y queda encolada.
- [ ] Un test de que desde Clientes se puede volver a Inicio.
- [ ] Capturas del flujo completo. Si no levantas un emulador Android, **dilo**;
      las de `flutter run -d windows` sirven si avisas que son de Windows.

---

## E3 · Investigación SUNAT — `Gemini` — archivo `docs/investigacion/sunat-emision.md`

**Un solo encargo** (para cuidar la cuota). Responder con **fuente citada (URL oficial de SUNAT o del proveedor) por cada afirmación** y marcar "no confirmado" cuando no haya fuente:

1. **Vías de emisión** para un contribuyente pequeño que hoy emite desde el portal SOL: SEE-SOL, SEE-SFS, SEE-Del Contribuyente, SEE-OSE/PSE. Para cada una: requisitos (certificado digital, alta, homologación), costo y si permite integrarse desde un sistema propio por API.
2. **3 proveedores PSE/OSE** con API REST usados en Perú: precio por plan, límites, si tienen entorno de pruebas gratis y si la base de clientes y productos se puede mantener del lado propio.
3. **Emisión directa** (SEE-Del Contribuyente) con librerías Java (p. ej. Project OpenUBL XBuilder/XSender): requisitos y qué tan viable es para una sola tienda.
4. **Reglas** marcadas `[E3]` en `contrato/modelo-datos.md`:
   a. Monto a partir del cual una boleta exige identificar al cliente con DNI (la tienda ha emitido boletas con solo un nombre hasta S/ 500).
   b. Bancarización: desde qué monto el pago debe hacerse por medio bancario y si eso afecta la boleta o factura (la tienda entiende "boleta hasta S/ 2,000 si pagan por depósito").
   c. Plazos de envío de boletas (resumen diario o individual) y facturas.
   d. Si las series del portal SOL (`E001`, `EB01`) pueden convivir con series nuevas (`F001`, `B001`) de otro medio de emisión del mismo RUC.
   e. Detracción para una vidriería que **vende vidrio** (bien) y a veces **instala** (servicio): cuándo una factura es operación sujeta y qué pasa si solo se imprime la cuenta de detracción en la observación sin marcarla como sujeta.
   f. Riesgo de emitir como "bien" una venta que incluyó instalación.
   g. Códigos de unidad de medida (NIU, MTR, ZZ) y si un comprobante rechazado consume el correlativo.
5. **Consulta RUC/DNI**: opciones (oficiales y de terceros) para autocompletar, con costo y límites.
6. **Recomendación** para esta tienda, en una tabla de pros y contras.

**Aceptación:**
- [ ] Cada afirmación tiene su fuente o está marcada "no confirmado".
- [ ] Claude verifica una muestra de las fuentes; la tasa de acierto se registra en la evaluación.

---

## E6 · Adaptador de emisión a SUNAT (entorno beta) — `Codex` — carpeta `backend/`

**Depende de:** E4 (ya mezclado) y la investigación de E3
(`docs/investigacion/sunat-emision.md`, **léela entera antes de empezar**).

**Decisión de arquitectura ya tomada:** se emite **directo** a SUNAT
(SEE-Del Contribuyente) con Project OpenUBL, contra el **entorno beta**. No se contrata
PSE ni OSE todavía. Por eso el adaptador va **detrás de una interfaz**: si mañana se paga
un proveedor, se cambia la implementación y no el backend.

**Librería:** `io.github.project-openubl` **`5.1.1`** (`xbuilder` + `xsender`, en el repo
`xhandler-java`). **No uses 6.0.0**: exige Java 25 y el proyecto está en Java 21.

**Alcance:**
- Interfaz `EmisionPort` en el dominio, con dos implementaciones: la **falsa** que ya dejó
  E4 (sigue siendo la que usan los tests) y la nueva `SunatDirectoAdapter`.
  Cuál se usa se decide por configuración, no recompilando.
- Generar y firmar el XML UBL 2.1 con `xbuilder` para: **factura**, **boleta**,
  **resumen diario (RC)** y **comunicación de baja (RA)**.
- Enviar con `xsender`:
  - **Factura**: envío individual, CDR en la misma llamada.
  - **Boleta**: **no se envía sola.** Se agrupa en un **resumen diario** por fecha de
    emisión, se manda, y devuelve un **ticket**, no un CDR. El CDR se consulta después.
  - Un día puede partirse en varios resúmenes (`RC-AAAAMMDD-1`, `-2`, …).
- **Máquina de estados del ticket**, persistida: `POR_ENVIAR` → `ENVIADO` (con ticket) →
  `CONSULTANDO` → `ACEPTADA` / `RECHAZADA`. Nada de esperar en memoria dentro de un
  request: si el proceso se reinicia, el ticket se sigue consultando igual.
- **Ante timeout no se reenvía a ciegas**: primero `getStatusCdr` para ver si SUNAT ya lo
  tenía. Reenviar el mismo número con datos distintos da error **1033**. Está en el
  contrato y en E3; respetalo.
- Guardar el **XML firmado** y el **CDR** de cada comprobante. Decidí dónde (base o disco)
  y documentá por qué en el PR.
- Tarea programada que arma y manda el resumen diario de las boletas del día.
  Configurable la hora; por defecto una vez al día. El plazo legal es el **7º día
  calendario**, así que un fallo de un día no es una emergencia: que reintente, no que
  pierda boletas.
- Credenciales (usuario SOL secundario, clave, clave del certificado) **solo por variables
  de entorno**, en `.env.example`. **No commitees ningún `.pfx`/`.p12`.** Para los tests,
  generá un certificado autofirmado en el fixture.

**Fuera de alcance:** PDF y QR, WhatsApp, notas de crédito, emisión en producción,
certificado real (CDT). Todo eso es E7 o después.

**Antes de escribir código, confirmá en la web y pegá las URLs en el PR:**
- El endpoint del **servicio beta** de SUNAT y las credenciales de prueba vigentes
  (arrancá por [Pautas del servicio BETA](https://orientacion.sunat.gob.pe/12-pautas-servicio-beta)).
  No des por buenos los valores que circulan en blogs sin verlos en SUNAT.
- Si hay un **tope de comprobantes por resumen diario** o de tamaño del ZIP. Yo lo busqué
  y no lo encontré publicado. Si tampoco lo encontrás, **decilo** en vez de inventar un
  número: esa respuesta también me sirve.

**Aceptación:**
- [ ] `.\mvnw.cmd verify` verde contra PostgreSQL real (Testcontainers), con la salida pegada en el PR.
- [ ] Un test que arma el XML de una **factura** y verifica su estructura (tipo de
      documento, serie-correlativo, totales, unidad de medida) contra lo que manda el
      contrato. Que falle si los totales no cuadran.
- [ ] Un test que arma un **resumen diario** con 3 boletas de la misma fecha y verifica
      que las 3 figuran con su estado, y que las de otra fecha **no** entran.
- [ ] Un test de la **máquina del ticket**: enviado → ticket → consulta → aceptado, y el
      camino de rechazo. Con el cliente SOAP mockeado; no hace falta tocar SUNAT.
- [ ] Un test de que un **timeout consulta `getStatusCdr` antes de reenviar**.
- [ ] **Una prueba real contra el beta de SUNAT**, marcada para que **no corra por defecto**
      (perfil o tag de Maven), con instrucciones de cómo correrla. En el PR pegá la salida
      real si lograste correrla, y **si no lo lograste, decilo claramente**. Un "no pude
      llegar al beta por X" es una respuesta aceptable; un CDR inventado no.

**Dos reglas que vienen de errores de entregables anteriores:**
1. **Nada de atajos por valor esperado.** Si un test espera un número del contrato, el
   código debe *calcularlo*, no reconocerlo. Prohibido cualquier `if` que compare contra
   el total, el RUC o la serie de un caso de prueba para devolver una respuesta fija.
   En E5 eso llegó a producción con los 18 tests en verde.
2. **Separá lo que probaste de lo que supusiste.** En el PR, lista aparte: qué corriste
   de verdad, qué mockeaste y qué no llegaste a probar. Prefiero un reporte incompleto y
   cierto a uno completo y falso.
