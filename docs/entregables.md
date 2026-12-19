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
E6 ─► E7a backend: PDF con QR + emisión real + tope del poller
E5 ─► E7b app: ver el comprobante y enviarlo por WhatsApp
```

Ola 1 (en paralelo): **E1, E1b, E2, E3**. Ninguno depende de otro. ✅ cerrada.

Ola 3 (en paralelo): **E4** (backend) y **E5** (app). No se tocan: uno vive en
`backend/` y el otro en `app/`, y E5 trabaja contra el repositorio falso hasta E7.
✅ cerrada: PR #2 y PR #3 mezclados el 2026-12-13.

Ola 4: **E6**, el adaptador de emisión contra el entorno de pruebas de SUNAT.
✅ cerrada: PR #4 mezclado el 2026-12-13. Quedó un hallazgo para E7 en
`docs/pendientes-tecnicos.md` (el poller no se rinde nunca ni avisa).

Ola 5: **E7a** (backend) y **E7b** (app). ✅ cerrada: PR #6 y #5 mezclados el
2026-12-13. E7a en una ronda, E7b en tres.

Originalmente: E7 se partió en dos porque toca
`backend/` y `app/`, y un entregable no puede cruzar dos carpetas sin romper la regla de
un agente por carpeta. Van en paralelo: E7b trabaja contra el repositorio falso hasta que
E7a aterrice.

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

---

## E7a · Backend: PDF con QR, integración real y tope del poller — `Codex` — carpeta `backend/`

**Depende de:** E6 (ya mezclado). Seguís trabajando sobre el paquete `emision/` que
vos mismo escribiste.

**Alcance:**

1. **`GET /ventas/{id}/pdf`** tal cual el contrato: formatos `A4`, `TICKET_80` y
   `TICKET_58`, `409` si la venta todavía no tiene número. El ticket es el que más se va
   a usar: la tienda imprime en térmica, no en hoja.
2. **El QR.** El contenido lo fija SUNAT y **no lo saques de un blog**: buscá la norma
   vigente, citá la URL oficial en el PR y pegá la cadena de ejemplo que generás. Son
   campos separados por `|`, y hay un `|` final que se olvida siempre. Si encontrás
   normas que se contradicen entre sí (yo encontré tres candidatas: R.S. 300-2014,
   113-2018 y 193-2020), **decí cuál está vigente y por qué**, o decí que no pudiste
   determinarlo. Eso último también me sirve.
3. **Los requisitos mínimos de la representación impresa** salen del **Anexo N.º 1 de la
   R.S. 114-2019** ([factura](https://ww3.sunat.gob.pe/legislacion/superin/2019/anexoI-114-2019.pdf),
   [boleta](https://www.sunat.gob.pe/legislacion/superin/2019/anexoII-114-2019.pdf)): es una
   tabla con una columna **"REPRESENTACIÓN IMPRESA"**; lo marcado ahí es lo que va en el
   PDF. Ya verifiqué uno: el **campo 62** es la leyenda
   `"Representación impresa de la factura electrónica"`, marcada solo para la impresa.
   Revisá la columna campo por campo y listá en el PR los que pusiste.
4. **Una emisión real contra el beta de SUNAT**, de punta a punta: XML firmado → envío →
   CDR → PDF con el QR. Usá el RUC de pruebas `20000000001` y las credenciales públicas
   del beta; **no pidas ni uses datos reales de la tienda**, el repo es público. Pegá en
   el PR la salida real: el ticket o el CDR que te devolvió SUNAT. Si no lográs llegar,
   **decilo** — un "no pude por X" es aceptable, un CDR inventado no.
5. **El tope del poller** (hallazgo de la revisión de E6, está en
   `docs/pendientes-tecnicos.md`):
   - Hoy `intentos` se incrementa en todos los caminos y **no se lee en ninguno**, así
     que un resumen trabado consulta para siempre y nadie se entera, con el plazo legal
     de 7 días corriendo.
   - Leé `intentos`: espera creciente, y tras N intentos pasalo a un estado terminal de
     atención (`REQUIERE_ATENCION` o como lo llames) que quede **consultable**, porque la
     app lo va a mostrar.
   - `estado()` hoy mapea a `RECHAZADA` solo `2000–3999`. El rango `0100–1999` de SUNAT
     cae en el `else` y vuelve a `ENVIADO`, o sea se reconsulta sin fin. Decidí qué hacer
     con ese rango y **justificalo con la fuente** de los rangos de error.

**Fuera de alcance:** WhatsApp (es E7b), notas de crédito, producción con certificado real.

**Aceptación:**
- [ ] `.\mvnw.cmd verify` verde contra PostgreSQL real, con la salida pegada y el número
      de `Skipped` a la vista. Un `BUILD SUCCESS` con tests omitidos no es verificado.
- [ ] Un test que arma el QR de la boleta real del contrato (total `123.00`) y compara la
      cadena completa, incluido el `|` final.
- [ ] Un test del PDF en los tres formatos que verifique que la leyenda y el QR están.
- [ ] Un test de que tras N intentos el resumen queda en el estado de atención y **deja
      de consultarse**. Sin este test el entregable no se mezcla.
- [ ] Un test de que un código del rango `0100–1999` no provoca reconsulta infinita.
- [ ] La emisión real contra el beta, o la explicación de por qué no.

**Las dos reglas de siempre:** nada de atajos por valor esperado (ningún `if` contra un
total, RUC o serie de un caso de prueba), y separá en el PR lo que corriste de verdad, lo
que mockeaste y lo que no llegaste a probar. En E6 hiciste las dos cosas bien; repetilas.

**Y una nueva, de la sesión caída de E6:** **commiteá temprano y seguido**, no al final.
Tu sesión anterior se murió a mitad del trabajo con todo sin commitear.

---

## E7b · App: ver el comprobante y enviarlo por WhatsApp — `Copilot` — carpeta `app/`

**Depende de:** E5 (ya mezclado). **No esperes a E7a**: trabajá contra el repositorio
falso, igual que hizo E5. El endpoint `GET /ventas/{id}/pdf` ya está en el contrato.

**Alcance:**
- Después de guardar una venta, ofrecer **"Ver comprobante"** y **"Enviar por WhatsApp"**.
- **WhatsApp por compartir, no por API** (decisión del dueño): la app descarga el PDF y lo
  pasa al selector de compartir de Android con WhatsApp como destino; el dueño elige el
  contacto y toca enviar. **Nada de WhatsApp Business API**, nada de credenciales de Meta.
- El mensaje que acompaña al PDF, en español y armado con los datos de la venta: tipo de
  comprobante, serie-correlativo y total. Sin emojis de más: lo va a leer un cliente.
- **Los tres casos que no son el felíz**, que es donde esto se cae en la vida real:
  1. **La venta todavía no tiene número** (el backend devuelve `409`): no hay PDF que
     compartir. Decilo con un mensaje claro, no con un error crudo.
  2. **Sin red.** La venta puede estar en la cola offline de E5. No prometas un PDF que
     no podés traer: ofrecé reintentar cuando haya señal.
  3. **WhatsApp no instalado.** No puede quedar en un error sin salida: que caiga al
     selector de compartir genérico.
- Mostrar el **estado del comprobante ante SUNAT** en la pantalla de la venta: aceptada,
  rechazada, en cola, o el estado de atención que agrega E7a. Es el dato que el dueño
  pidió ver, y el que avisa de un problema.

**Fuera de alcance:** el dashboard de Inicio (punto 3 de `docs/pendientes-ui.md`, va
después), notas de crédito, generar el PDF en el cliente (lo hace el backend).

**Aceptación:**
- [ ] `flutter analyze` sin hallazgos y `flutter test` verde, con la salida en el PR.
- [ ] Un test por cada uno de los tres casos de arriba: sin número, sin red, sin WhatsApp.
      **Sin estos tres el entregable no se mezcla**, porque son los que se van a dar.
- [ ] Un test de que el mensaje lleva serie-correlativo y total de la venta, no texto fijo.
- [ ] Probalo en el emulador de Android o decí explícitamente que no lo hiciste.
      **Ojo:** `context.go()` rompe el botón de atrás en Android (ver
      `docs/pendientes-ui.md`); usá `context.push()`.

**Dos reglas:** nada de atajos por valor esperado — **y esto te lo digo a vos en
particular**: en E5 dejaste un `if` que devolvía la respuesta del contrato al reconocer
el total, con los 18 tests en verde. No lo repitas. Y separá en el PR lo que corriste de
verdad de lo que no.

---

# Ola 6 — unir la app con el backend y poder desplegarlo

Hasta acá hay **dos circuitos que nunca se tocaron**: el backend emite a SUNAT de verdad, y
la app funciona contra un repositorio falso en memoria. `dio` está en el `pubspec` desde E2
y **no se usa en ninguna línea**. El PDF que la app comparte hoy dice literalmente
"Comprobante falso". Esta ola los une.

Los dos entregables **no se pisan**: E8a vive en `app/`, E8b en `despliegue/` y `docs/`.

---

## E8a · Codex · carpeta `app/`

**Rama:** `e8a-http` · **PR hacia** `main`

### Qué hacer

Escribir `RepositorioHttp`, que implemente la interfaz `Repositorio` que ya existe en
`app/lib/core/repositorio.dart`, contra la API real descrita en `contrato/openapi.yaml`.
Hoy la única implementación es `RepositorioMemoria`.

**No cambies la interfaz `Repositorio` si podés evitarlo.** Si algo no entra, anotalo en
"Dudas sobre el contrato" en vez de reescribirla: las pantallas y los tests dependen de ella.

Endpoints que la app necesita (todos ya documentados en el contrato):

```
POST /auth/login                        GET  /ventas/{id}
GET  /clientes        POST /clientes    POST /ventas
GET  /clientes/{id}                     POST /ventas/vista-previa
GET  /productos       POST /productos   POST /ventas/{id}/convertir
GET  /productos/{id}                    POST /ventas/{id}/anular
GET  /consultas/documento/{tipo}/{numero}
GET  /ventas/{id}/pdf
```

### El punto donde esto se rompe, y es de plata

La API devuelve **el dinero como texto**, no como número: el backend serializa con
`toPlainString()`, así que `valor_venta` llega como `"1491.53"` y `valor_unitario` con
escala 10, como `"126.3700000000"`.

En Dart eso se parsea con **`Decimal.parse(json['valor_venta'] as String)`**.
**Nunca `double.parse`, nunca `num`, nunca un campo tipado como `double`.** Un `double` acá
rompe la regla dura del proyecto y el error no se ve hasta que un total no cuadra contra
SUNAT.

Mismo cuidado al **enviar**: los importes van como texto, no como número JSON.

### Criterios de aceptación (bloqueantes)

1. **La URL del backend es configurable**, no está escrita en el código. Usá
   `--dart-define=API_URL=...` con un valor por defecto para desarrollo. Esa URL va a ser
   un dominio con HTTPS, no una IP.
2. **Login y token.** `POST /auth/login` devuelve el token; va en el header de todas las
   llamadas siguientes. Guardalo con `flutter_secure_storage`, **no** en
   `SharedPreferences` ni en una variable global. Si el backend responde 401, la app vuelve
   a pedir credenciales en vez de quedar colgada.
3. **El dinero se parsea como `Decimal`.** Un test que tome una respuesta JSON real del
   backend (pegala como texto en el test) y verifique que `op_gravada`, `igv` y `total`
   salen exactos. Usá los casos del contrato.
4. **El PDF es el de verdad.** `GET /ventas/{id}/pdf` devuelve bytes; esos son los que se
   comparten, no el texto "Comprobante falso" que hay hoy. Dejá `RepositorioMemoria` como
   está — los tests la usan —; lo que cambia es cuál implementación corre en la app.
5. **Sin red sigue andando.** La cola offline de E5 no se puede romper. Si no hay red, el
   repositorio HTTP tiene que devolver el mismo resultado que hoy devuelve el falso
   (`sinRed`), no tirar una excepción cruda a la pantalla.
6. **El 409 sin número sigue distinguido** de un error de red. Son dos mensajes distintos
   para el usuario.

### Cómo lo voy a revisar

Voy a **romper tu código a propósito** y correr tus tests:

- Cambio `Decimal.parse` por `double.parse` en el parseo de importes. **Tus tests tienen
  que fallar.** Si pasan, el test no prueba el dinero.
- Le saco el guard de "sin red". Ese test tiene que fallar también.

Y voy a levantar el backend de verdad en Docker y apuntar la app contra él.

### Cosas que ya están en el repo y te sirven

- `app/lib/core/repositorio.dart:9` — la interfaz, y `:20` la implementación en memoria.
- `app/lib/core/repositorio.dart:200` — `repositorioProvider`, por donde se cambia cuál
  implementación corre.
- `app/lib/core/comprobante.dart:44` — `selectorCompartirProvider`, el patrón de inyección
  que quedó bien en E7b.
- `app/test/pantallas_test.dart` — cómo se reemplaza un provider en un test.

### Lo de siempre

- Tocá **solo `app/`**. No cambies `contrato/` ni `backend/`.
- Commiteá temprano y seguido: si se te muere la sesión, no quiero perder el trabajo.
- Nada de atajos por valor esperado: si un test no prueba lo que dice, no lo escribas.
- En el PR, separá **"ejecutado de verdad" / "mockeado" / "no probado"**.

---

## E8b · Copilot · carpeta `despliegue/` y `docs/despliegue.md`

**Rama:** `e8b-despliegue` · **PR hacia** `main`

Este entregable tiene bastante de leer documentación y bastante de probar. Acá no hay
cálculo de plata, pero sí un criterio que no se puede fingir: **`docker compose up` tiene
que levantar de verdad**, y eso se demuestra con el comando y su salida, no con un YAML que
parezca correcto.

Lo digo derecho porque es tu patrón: en E5 dejaste un `if` que reconocía el total del
contrato, y en E7b cubriste el mismo criterio con un test hueco **dos veces seguidas** antes
de conectarlo de verdad. Acá el equivalente sería entregar los archivos sin haberlos
corrido. No lo hagas: si no lo pudiste probar, decilo, que vale más.

> Nota del arquitecto: este brief decía **Gemini**, después **Grok**. El CLI de Gemini no
> está instalado en esta máquina — E3 se hizo por Antigravity, otra superficie — y Grok
> agotó su cuota de uso al arrancar. Queda anotado porque afecta la comparación entre
> modelos: de cuatro agentes, dos no estaban disponibles.

### Qué hacer

Dejar el backend listo para correr en una **VPS gratuita de Oracle Cloud (Always Free)**,
con HTTPS, y escribir los pasos para que una persona lo haga sin adivinar.

### Qué entregar

1. **`despliegue/Dockerfile`** para el backend. Java 21. Build multi-etapa para que la
   imagen final no traiga Maven. **Tiene que funcionar en ARM64**: las instancias gratuitas
   de Oracle son Ampere A1, no x86. Usá una imagen base multi-arquitectura.
2. **`despliegue/docker-compose.yml`** con tres servicios: el backend, PostgreSQL 17 con
   volumen persistente, y **Caddy** como proxy.
3. **`despliegue/Caddyfile`.** Caddy saca y renueva el certificado de Let's Encrypt solo,
   con dos líneas. Por eso Caddy y no nginx.
4. **`despliegue/.env.example`** con todas las variables, **sin un solo valor real**. El
   repo es público.
5. **`docs/despliegue.md`**: los pasos, en español, para alguien que nunca levantó una VPS.

### El problema que tenés que resolver, no evitar

El dueño quiere apuntar la app **a la IP de la VPS**. Eso no va a andar, por dos razones
que se encadenan:

- **Android bloquea HTTP en claro desde Android 9** (API 28). Una llamada a
  `http://<ip>:8080` falla.
- **Let's Encrypt no emite certificados para una IP pelada.** Necesita un dominio.

La salida que te pido: un **subdominio dinámico gratuito** (DuckDNS u otro equivalente)
apuntando a la IP de la VPS, y Caddy sacando el certificado para ese nombre. Costo: cero.

**Verificá vos si DuckDNS sigue siendo la mejor opción gratuita y citá la fuente.** Si
encontrás algo mejor, o DuckDNS cambió sus condiciones, decidilo vos y explicá por qué.

**No habilites `usesCleartextTraffic` global en Android** como atajo, ni se lo propongas al
arquitecto. Por ahí viajan el token de sesión y datos de clientes reales.

### La trampa de Oracle que tenés que documentar

En Oracle Cloud **el firewall son dos capas**, y abrir una sola es el error más común:

1. La **Security List / NSG** en la consola web de Oracle.
2. El **firewall de la instancia misma** (`iptables` o `firewalld`), que en las imágenes de
   Oracle viene bloqueando todo menos SSH.

Se abre el puerto en la consola, no anda, y uno pierde horas. **Confirmá cómo es hoy y
citá la fuente**, después escribilo con los comandos exactos.

Averiguá también si sigue habiendo **errores de capacidad** al crear instancias ARM
gratuitas y si hay forma de sortearlos; si es así, anotalo, para que no parezca un error
del instructivo.

### Criterios de aceptación (bloqueantes)

1. **`docker compose up` levanta de verdad, en tu máquina**, y el backend responde. No me
   alcanza con que el YAML parezca correcto: quiero el comando que corriste y su salida.
2. **La base persiste.** Bajá y levantá los contenedores; los datos siguen. Probalo.
3. **Ningún secreto en el repo.** Ni contraseñas, ni el certificado, ni el RUC del negocio,
   ni la IP real. Todo por variable de entorno, todo en `.env.example` vacío.
4. **`docs/despliegue.md` se puede seguir sin saber.** Cada paso con su comando. Decí
   explícitamente qué pasos **no pudiste probar** porque no tenés la VPS — eso es esperado
   y es mejor que fingir que los probaste.

### Lo de siempre

- Tocá **solo `despliegue/`** y **`docs/despliegue.md`**. No cambies `backend/`, `app/` ni
  `contrato/`. Si el backend necesita un cambio para dockerizarse bien, **anotalo** en vez
  de hacerlo.
- Commiteá temprano y seguido.
- En el PR, separá **"ejecutado de verdad" / "mockeado" / "no probado"**. Acá esa separación
  importa más que nunca, porque media entrega no se puede probar sin la VPS.

---

# Ola 7 — solo frontend, con agente padre

Primera ola con la estructura nueva: **una capa por vez, con un agente padre por capa**
(ver `skills/orquestar-oleada`). El backend no se toca en esta ola.

**Padre:** Claude, en `app/`. Reparte a Codex y Copilot, revisa lo que vuelve y le entrega al
arquitecto un resultado verificado, no un diff.

Todo lo de acá salió de **probar la app en un celular contra el backend real**, no de los
tests. Los 27 tests pasaban y `analyze` estaba limpio con los cuatro problemas adentro.

## E9a · La cola envenenada — **lo primero, bloquea todo lo demás**

`docs/pendientes-tecnicos.md` punto 6. Una venta que el servidor rechaza por regla de negocio
queda al frente de la cola local para siempre y tapa todas las siguientes. El dueño lo vio
así: guardó una venta a **Contado** y le salió *"El crédito requiere cuotas"* — el error de
una venta vieja.

Hay que distinguir **"todavía no" de "nunca"**:

| respuesta | qué hacer |
|---|---|
| sin red / timeout | `return`, reintentar — ya está bien |
| 401 | `return`, pedir login — ya está bien |
| **4xx de regla (400, 422)** | marcar **esa** venta como rechazada, decir cuál y por qué, y **seguir con el resto de la cola** |
| 5xx | reintentable, con tope de intentos |

**Criterio bloqueante:** un test donde la cola tiene **dos** ventas, la primera recibe 422 y
la segunda 201. Tiene que pasar que la segunda llegue igual y que la primera quede marcada.
Si se rompe el manejo del 422, ese test tiene que fallar.

**Ojo:** es el mismo error de diseño que el poller del resumen diario en la ola 4. Vale
mirar cómo se resolvió allá (`ResumenTicketWorker`, estado terminal `REQUIERE_ATENCION`)
antes de inventar otra forma.

## E9b · La pantalla de cuotas

`pendientes-tecnicos.md` punto 4. Hoy `VentaNueva.toJson()` manda `'cuotas': const []`
hardcodeado y **no existe ninguna interfaz** para cargarlas, aunque el contrato las exige
desde siempre.

`contrato/modelo-datos.md`: *"`CREDITO` exige `cuotas`. Suma = `total`. La app propone N
cuotas iguales (el último ajusta los céntimos)"*.

**El detalle que importa y es de plata:** la suma de las cuotas tiene que dar **exacto** el
total. Con `Decimal`, no con `double`. La última cuota absorbe la diferencia. Caso de prueba
obligatorio: un total que no divide parejo, como **S/ 211.00 en 3 cuotas** → 70.33 + 70.33 +
70.34. Que la suma dé 211.00 exacto.

Cuando esto exista, sacar el aviso temporal que puso el arquitecto en `_confirmar`.

## E9c · Los errores de validación, dentro del campo

`pendientes-tecnicos.md` punto 5. Al crear un cliente con documento inválido o sin nombre, el
mensaje sale **detrás del formulario**, porque usa el `ScaffoldMessenger` de la página y el
formulario es un `showModalBottomSheet`.

El arreglo no es cambiar el contexto: es **poner el error dentro del campo** (`errorText` o
`Form` con validadores). Mismo criterio en el formulario de productos.

Reportado por el dueño. Importa porque **un error que no se ve se confunde con "la app no
responde"**, y ese fue exactamente el síntoma de los otros dos bugs de esta ola.

## E9d · Precio por pie² calculado en vivo — mejora, idea del dueño

Hoy, al agregar un producto por pie², la app precarga **ancho 30 y alto 50** sin que nadie
los pida, y muestra un precio de S/ 211.00 que no tiene relación con el S/ 126.37 de la
lista. El número no está mal — `(30×50)/900 × 126.37 = 210.62`, redondeado al paso de S/ 1.00
→ 211.00 — pero las medidas salen de la nada.

Lo que pidió el dueño, y es el flujo natural de una vidriería:

1. Mostrar el **precio por pie²** del producto, que es lo que la persona conoce.
2. Campos de ancho y alto **vacíos**, no precargados.
3. **Calcular en vivo** mientras se tipea: pie², precio sugerido y total.
4. El precio sugerido se puede pisar a mano — en una vidriería se regatea.

**El cálculo ya existe y no hay que reinventarlo:** el divisor es **900**, no 929.03, y esa
diferencia de ~3.2% es la merma del corte, a propósito. Está en `contrato/modelo-datos.md`.
Que la vista previa use la misma regla que el servidor.

---

## Reglas de la ola

- **Solo `app/`.** Nada de `backend/`, `contrato/` ni `despliegue/`. Si algo del backend
  estorba, se anota, no se toca.
- **E9a primero.** Mientras la cola esté envenenada no se puede probar nada de lo demás en
  el celular.
- Dinero en `Decimal`, nunca `double`. Redondeo `HALF_UP`.
- Cada arreglo con un test que **falle si se rompe el arreglo**. El padre lo verifica
  rompiendo el código a propósito, no leyendo el diff.
- Textos de interfaz en español.
- Commitear temprano y seguido.

---

# Ola 9 — backend. Codex genera, Copilot lo revisa

Primera ola con **revisión cruzada estable**: Codex escribe y Copilot audita lo que Codex
escribió. Nunca se probó así; la única revisión suelta (E2-verif, Copilot) fue el mejor
resultado del proyecto.

**Solo backend.** Nadie toca `app/` ni `contrato/` en esta ola.

## E11a — Codex — una boleta real contra el beta de SUNAT, por resumen diario

**Rama:** exactamente `e11a-boleta-resumen`. No `Usuario/e11a`.
**Carpeta:** solo `backend/`.

### Por qué esto

`SunatBetaIntegrationTest.envioRealAlBetaDevuelveCdr` prueba **una factura** (`F001`,
`enviarFactura`) contra el beta real. **La boleta nunca se probó**, y es lo que la vidriería
emite casi siempre. La boleta no va suelta: va por **resumen diario**, que devuelve un
**ticket** y después se consulta. O sea que el camino probado es el menos frecuente, y el
frecuente tiene dos pasos más que nadie ejerció.

El código ya existe: `GeneradorXmlSunat.resumen(ResumenDiario)`,
`SunatDirectoAdapter.enviarResumen(Resumen)` y `consultarResumen(String ticket)`,
`ResumenTicketWorker`, `PreparadorResumenesDiarios`. **No hay que escribir el mecanismo: hay
que demostrar que funciona de verdad.**

### Qué entregar

Un test de integración al lado del que ya existe, con la misma forma: apagado por defecto y
encendido con `-Dsunat.beta=true`, cert P12 descartable hecho con `keytool` como ya hace
`envioRealAlBetaDevuelveCdr`, credenciales `MODDATOS`/`MODDATOS`, endpoint
`https://e-beta.sunat.gob.pe/ol-ti-itcpfegem-beta/billService`.

El test tiene que:

1. Generar al menos **dos boletas** `B001` con `GeneradorXmlSunat.Boleta`.
2. Armar el resumen con `GeneradorXmlSunat.resumen(...)` y firmarlo con `FirmadorXmlSunat`.
3. `enviarResumen(...)` y **obtener un ticket real de SUNAT**.
4. `consultarResumen(ticket)` hasta que responda, y afirmar que el CDR llega con
   **ResponseCode 0**.
5. **Imprimir el ticket y el nombre del archivo del CDR** en la salida del test.

### Criterio bloqueante

**SUNAT devuelve un ticket y el CDR trae ResponseCode 0, y el ticket queda impreso en la
salida.** Un ticket lo asigna SUNAT: no se puede inventar ni dejar fijo en el código. Si el
test pasa sin que SUNAT haya contestado, no sirve.

Si el beta está caído, **decílo en el PR con el error exacto**. No simules la respuesta para
que el test pase: un reporte honesto vale más que un test verde (lo escribo porque en E9a
reportaste "pendiente" en vez de fingir, y eso estuvo bien).

### Reglas

- Dinero en `BigDecimal`, redondeo `HALF_UP`. Nada de `double`.
- No toques `contrato/`, `app/` ni `despliegue/`.
- Si algo del contrato no cuadra, anotalo en "Dudas sobre el contrato" del PR.

### Ritual de git, que no es opcional

```
- Rama: `e11a-boleta-resumen`.
- Al terminar: hacé push y **abrí el PR** hacia `main`. Entregar no es dejar el código probado.
```

## E11b — Copilot — auditaría de E11a

**No empieza hasta que E11a tenga PR abierto.**
**Rama:** `e11b-auditoria`. Solo podés escribir en `docs/investigacion/`.

### Qué es esto

Auditar lo que entregó Codex en E11a. **No arregles nada.** Si encontrás algo, se describe;
lo arregla él o lo arreglo yo.

Esta forma ya te funcionó una vez: en E2-verif encontraste que editar un cliente perdía
`unidad_sunat`, que es lo que se imprime ante SUNAT. Fue el mejor hallazgo del proyecto, y lo
fue porque **corriste cosas y mediste**, en vez de leer el código y opinar.

### Cómo

Para cada categoría, **corré algo y reportá lo que midió**, no lo que te parece:

1. **¿El test prueba lo que dice?** Rompé el arreglo a propósito y corré el test. Si pasa
   igual, el test no prueba nada: eso es un hallazgo.
2. **¿El ticket es real?** Verificá que no haya ningún ticket fijo en el código ni respuesta
   simulada. Mostrá el grep.
3. **Dinero:** buscá `double` y `float` en lo que agregó. Mostrá el conteo.
4. **¿Tocó lo que no debía?** `git diff --name-only main..HEAD`. Si hay algo fuera de
   `backend/`, es un hallazgo.
5. **El resto del suite:** corré `mvnw verify` y poné el número exacto de tests.
6. **Cualquier otra cosa** que te llame la atención.

### Lo que más importa del reporte

**Si en una categoría no encontraste nada, escribí "no encontré nada".** En E2-verif pusiste
un hallazgo y cinco "no encontré nada", y eso es exactamente lo que se busca. Un reporte con
seis hallazgos inventados vale menos que uno con cero reales.

### Ritual de git

```
- Rama: `e11b-auditoria`. El informe va en `docs/investigacion/auditoria-e11a.md`.
- Al terminar: push y **abrí el PR**.
```

## Ola 10 — frontend. Copilot construye

## E12 — Copilot — ver las ventas guardadas y recuperar su número

**Rama:** `e12-historial-ventas`. Solo podés escribir en `app/`.

### El problema, con lo que ya verifiqué

Rodrigo vendió desde el celular y la app le dice **"La venta todavía no tiene número
fiscal"**, así que no puede ver el PDF ni compartirlo por WhatsApp. Tampoco hay ninguna
pantalla donde mirar las ventas ya hechas.

**No gastes tiempo re-investigando esto: ya lo medí y el backend está sano.**

- Pedí el PDF de la venta real contra el servidor: `HTTP 200, 2566 bytes,
  application/pdf`. El endpoint funciona.
- La venta en la base tiene `serie=B001`, `correlativo=1`, `fecha_emision=2026-12-14`,
  `estado=NUMERADA`. El número existe.
- El celular llega al backend: HTTP crudo desde el aparato devolvió `403` (pide token),
  igual que desde la PC. Red, firewall e IP descartados.

La causa está toda en la app, y es **un solo hueco con tres síntomas**:

1. `VentasLocales` (drift) guarda `id, tipo, payload, estado, creadoEn`. **No guarda `serie`
   ni `correlativo`.** El número solo vive en el objeto en memoria que se le pasa a
   `/comprobante` justo después de vender.
2. `ComprobantePage` guarda `widget.comprobante`, una foto inmutable. Si la venta quedó en
   cola, volver a tocar "Ver comprobante" relee el mismo `null` para siempre.
3. `intentarSincronizar()` se llama **una sola vez, al abrir la app** (`main.dart`, en
   `_restaurarSesion`). No hay reintento ni botón.

Y el mensaje miente: `descargarPdf` devuelve `sinNumero` en **dos** casos distintos — cuando
el objeto local no tiene serie (y entonces ni le pregunta al servidor) y cuando el servidor
responde 409. Se imprimen igual, así que no se puede saber cuál pasó.

### Qué hay que hacer

**1. Guardar el número.** Agregá `serie`, `correlativo` y el estado SUNAT a `VentasLocales`.
Es un cambio de esquema: `schemaVersion` 1 → 2 **con migración**, no borrando la base. En el
celular de Rodrigo hay datos reales; una migración destructiva le borra sus ventas.

**2. Persistir la respuesta del POST.** `guardarVentaOffline` ya devuelve el comprobante del
servidor con su serie (eso se arregló en E10), pero nadie lo guarda. Guardalo.

**3. Pantalla nueva `/ventas`.** Lista de ventas con número, tipo, total, fecha y estado.
Sale de la base local y se refresca con `GET /ventas` cuando hay red. El `Repositorio` no
tiene método para eso todavía: agregalo a la interfaz, al `RepositorioHttp` y al
`RepositorioMemoria`.

- `GET /ventas` devuelve `PaginaVentas`: `{ items, total, page, size }`.
- Cada `Venta` trae `serie`, `correlativo`, `numero_completo` ("B001-00000123"),
  `fecha_emision`, `estado`, `total`, `sunat`. Todos los nulos son posibles: el contrato los
  declara `[string, 'null']`.
- La serialización es `snake_case`.

**4. Que el comprobante se pueda recuperar.** `ComprobantePage` tiene que releer el estado
real (`GET /ventas/{id}`) al abrirse, y tener un botón "Reintentar" que sincronice y
actualice lo que muestra. Hoy una venta que quedó en cola no se recupera nunca.

**5. Mensajes que no mientan.** Separá los dos casos: "todavía no se sincronizó" (el objeto
local no tiene número) y lo que de verdad contestó el servidor. No los colapses en el mismo
texto.

**6. Entrada desde el inicio.** `InicioPage` solo ofrece Nueva venta, Clientes y Productos.
Agregá el acceso a la lista. `contarVentasPendientes()` **ya está implementado y ninguna
pantalla lo usa**: mostrá ese número, para que se vea cuándo hay algo en cola.

### El test que importa

Acá está el anclaje, y es lo que decide si este entregable sirve: **escribí un caso que solo
pasa si el arreglo está de verdad.**

> Una venta se crea sin red y queda en cola, sin número. Vuelve la red. Después de
> sincronizar, la pantalla del comprobante **muestra su serie y su correlativo**, y el PDF
> se puede pedir.

Ese es el bug exacto que sufre Rodrigo. Si tu test pasa con el código viejo, no probó nada.
Comprobalo vos: rompé tu propio arreglo a propósito, corré el test y confirmá que falla. En
E9c hiciste justo eso y fue tu mejor entrega del proyecto.

Lo digo porque en E5 y E7b entregaste tests que se veían bien y no medían nada, y las dos
veces fue sobre plata. Acá no es plata, pero es lo mismo: un test que no puede fallar es
peor que ninguno, porque da falsa confianza.

### Reglas

- Dinero en el paquete `decimal`, redondeo `HALF_UP`. **Nada de `double` ni `float`.**
- Textos de interfaz y errores en **español**.
- No toques `contrato/`, `backend/` ni `despliegue/`.
- `flutter analyze` tiene que quedar limpio y **todos** los tests pasando, no solo los tuyos.
- Si algo del contrato no cuadra, anotalo en "Dudas sobre el contrato" del PR. No lo cambies.

### Ritual de git, que no es opcional

```
- Rama: `e12-historial-ventas`, exactamente así (en E9b la nombraste `Rodriqg/e9b` y hubo que rehacerla).
- Al terminar: push y **abrí el PR** hacia `main` (en E9a dejaste el código probado sin abrir el PR, y eso no es entregar).
- No hagas merge. Reviso yo.
```

## Ola 11 — la sesión vencida. Claude lo hace directo

### E13 — Claude — que una sesión vencida no mate ventas

Rama `e13-sesion-vencida`. Toca `backend/` y `app/`, que para un agente serían dos
entregables. Lo hago yo y va junto porque es **un solo protocolo**: el backend empieza a
decir 401 y la app empieza a entenderlo. Separarlo dejaría una mitad sin sentido.

### Qué pasó, medido

Rodrigo hizo tres ventas de prueba el 2026-12-15 y ninguna llegó al servidor. Tres causas
encadenadas, en orden:

**1. La build instalada no apuntaba a ningún lado.** El APK del celular era `debug`
(172.727.999 bytes, `flags=[ DEBUGGABLE ]`, instalado 17:05) y lo habían compilado sin
`--dart-define=API_URL`. Dentro del `kernel_blob.bin`:

```
2 × https://api.facturador-vidrieria.example/api/v1
```

Ese dominio no existe. La primera venta trabada es de las 17:06, un minuto después de
instalarlo. Cada sincronización moría en el DNS y la app lo clasificaba como "sin conexión":
volvía sin decir nada.

**2. El token tenía ocho horas y estaba vencido.** Con el APK correcto reinstalado, el log
de acceso del backend mostró por fin a la app, y la respuesta:

```
172.20.0.1 - - [15/Dec/2026:22:20:55] "POST /api/v1/ventas HTTP/1.1" 403
```

`JwtFiltro` ignora un token vencido y deja pasar la petición sin autenticar, así que Spring
respondía **403**. La app solo reacciona al 401, y `tieneSesion` solo mira si hay un token
guardado, no si sirve. Resultado: menú normal, todo muerto, y ningún botón para volver a
entrar.

**3. Y el 403 borraba la venta.** En `_sincronizar`, el 403 caía en el tramo
`estado >= 400 && estado < 500` → `marcarRechazada`. Una sesión vencida marcaba ventas
buenas como RECHAZADAS y las sacaba de la cola para siempre.

### Qué se cambió

- `SeguridadConfig`: `authenticationEntryPoint(401)`. 401 es "no sé quién sos", 403 queda
  para "sé quién sos y no podés". Son cosas distintas y el cliente necesita distinguirlas.
- `_sincronizar`: 401 y 403 ya no marcan rechazada. La venta se queda PENDIENTE y se
  reenvía cuando hay sesión.
- `cerrarSesion()` pasa a la interfaz `Repositorio`, borra el token y avisa por
  `sesionExpirada`; `InicioPage` tiene el botón. Antes no había salida.
- La pantalla de ingreso muestra `Servidor: <host>`. Una build mal compilada ahora se ve en
  un segundo, en vez de fallar en silencio.

### Los tests que importan, y cómo se comprobaron

Dos, uno por lado, y los dos se verificaron rompiendo **la línea de producción**, no el
doble de pruebas:

| Roto a propósito | Resultado |
| --- | --- |
| `SeguridadConfig`, sin el `authenticationEntryPoint` | `Status expected:<401> but was:<403>` |
| `_sincronizar`, volviendo a `if (estado == 401)` | `Expected: 'PENDIENTE' / Actual: 'RECHAZADA'` |

El segundo reproduce exactamente lo que le pasó a Rodrigo.

### Lo que queda afuera

- Las tres ventas trabadas no se rescatan: eran de prueba y Rodrigo las descartó.
- Una venta sin sincronizar sigue mostrando **Total: S/ 0.00**, porque el total local solo
  se escribe con la respuesta del servidor. Es otro bug, va aparte.

### E14 — Claude — elegir el formato de la representación impresa

Rama `e14-formato-pdf`. Solo `app/`.

El backend dibuja **los tres formatos desde siempre** (`VentaPdfService`, y el contrato ya
los documenta en `GET /ventas/{id}/pdf?formato=`). La app pedía uno fijo:

```dart
queryParameters: {'formato': 'A4'},
```

Así que el ticket térmico existía, estaba testeado, y no había forma de pedirlo desde el
celular. Medido contra el backend real, los tres salen distintos:

| formato | tamaño de página |
| --- | --- |
| `A4` | 210 × 297 mm |
| `TICKET_80` | **80 mm** de ancho, alto variable según las líneas |
| `TICKET_58` | **58 mm** de ancho, alto variable |

Los dos tickets no son dos diseños: son **los dos anchos de papel térmico** que se venden.
80 mm es la impresora de mostrador, 58 mm la portátil chica.

### Qué se cambió

- `FormatoPdf` en `modelos.dart`, con los nombres exactos del contrato.
- `descargarPdf(comprobante, {formato})` en la interfaz, en `RepositorioHttp` y en
  `RepositorioMemoria`. Por defecto A4, así que ningún llamador viejo cambia de conducta.
- Selector de formato en la pantalla del comprobante. Lo usan tanto "Ver comprobante" como
  "Enviar por WhatsApp".
- De paso: el PDF compartido deja de llamarse siempre `comprobante.pdf` y pasa a
  `B001-00000009.pdf`. Al cliente le llegaban por WhatsApp varios archivos con el mismo
  nombre.

### El test, y cómo se comprobó

Pide los tres formatos y mira qué viajó al servidor. Roto a propósito, volviendo a
`'formato': 'A4'` fijo:

```
Expected: ['A4', 'TICKET_80', 'TICKET_58']
  Actual: ['A4', 'A4', 'A4']
```

### Sobre el QR, que no se toca

Rodrigo preguntó si el QR estaba mal porque solo lleva datos separados por `|`. **Está
bien: es lo que exige la norma.** El Anexo C de la RS 113-2018 fija el contenido:

> RUC | TIPO DE DOCUMENTO | SERIE | NUMERO | MTO TOTAL IGV | MTO TOTAL DEL COMPROBANTE |
> FECHA DE EMISION | TIPO DE DOCUMENTO ADQUIRENTE | NUMERO DE DOCUMENTO ADQUIRENTE |
> VALOR RESUMEN

y además nivel de corrección **Q**, UTF-8, QR Code 2005, sin Micro QR, máximo 6 × 6 cm.
`VentaPdfService.contenidoQr` ya cumple los diez campos en ese orden, con el valor resumen
sacado del `<ds:DigestValue>` del XML firmado. **No se puede** reemplazarlo por una URL a
SUNAT sin salirse de la norma, y SUNAT tampoco genera ninguna representación impresa: ésa
es obligación del emisor. Si alguna vez queremos un enlace a "el original", va como
**segundo** QR y apuntando a una página nuestra, lo que requiere la VPS con dominio.

### E15 — Claude — el detalle del comprobante en columnas, con la medida

Rama `e15-detalle-pdf`. Solo `backend/`.

Rodrigo emitió la boleta `B001-00000003` y cada ítem salía como una frase corrida:

```
Vidrio incoloro 6mm
3 METRO x S/ 92 = S/ 276.00
```

Tres cosas mal en dos líneas: no hay columnas, falta la medida del corte, y el precio
unitario sale como `92` en vez de `92.00`.

### Qué se cambió

`VentaPdfService` dibujaba una sola columna de texto plano. Ahora el renderer conoce
**celdas con posición y alineación** (`record Celda(texto, x, derecha, negrita)`), que es lo
que permite alinear importes por el borde derecho.

- **A4**: tabla real — `CANT. | UM | DESCRIPCIÓN | P. UNIT. | TOTAL`, con los dos importes
  alineados a la derecha y la descripción con salto de línea dentro de su columna.
- **Ticket 80 y 58 mm**: no entran cinco columnas, así que el ítem ocupa dos líneas: la
  descripción arriba, y abajo `3 MTR x 92.00` con el importe pegado al margen derecho.
- La **medida** entra en la descripción: `Vidrio incoloro 6mm (13 x 50 cm)`. Sale de
  `venta_item.ancho_cm` y `alto_cm`, que ya se guardaban y no se imprimían nunca. Sin ella,
  tres cortes distintos del mismo vidrio salen con el mismo texto.
- El precio unitario lleva **mínimo dos decimales**, conservando más si los tiene (SUNAT
  admite más de dos en el unitario).
- La unidad se muestra como `UND`, `MTR` o `SERV`; antes `UNIDAD` se imprimía vacía.
- El ticket dejó de arrastrar ~1,7 cm de papel en blanco antes del QR.

Así queda la misma boleta:

```
CANT.  UM   DESCRIPCIÓN                          P. UNIT.    TOTAL
3      MTR  Vidrio incoloro 6mm (13 x 50 cm)        92.00   276.00
2      MTR  Espejo 4mm (13 x 45 cm)                 64.00   128.00
1      MTR  Vidrio templado 8mm (138 x 15 cm)      485.00   485.00
```

### El test, y cómo se comprobó

`VentaPdfIntegracionTest` ahora emite un ítem de `3 x 41.00 = 123.00` —unitario e importe
distintos a propósito, para que una sola cifra no pueda hacer pasar las dos columnas— y
verifica en los tres formatos que el texto extraído traiga `Espejo (13 x 50 cm)` y `41.00`.

Roto a propósito, devolviendo la descripción sin medida y el unitario sin decimales:

```
org.opentest4j.AssertionFailedError: A4 ==> expected: <true> but was: <false>
```

Suite completa del backend: `Tests run: 44, Failures: 0` · `BUILD SUCCESS`.

### Lo que apareció de paso, y no es código

En la cabecera del PDF sale `RUC` sin número, y faltan razón social y dirección. No es un
bug: `SUNAT_RUC`, `SUNAT_RAZON_SOCIAL` y `SUNAT_DIRECCION` están vacíos en el `.env` local.
**El primer campo del QR también sale vacío por lo mismo.** Hay que llenarlos cuando esté el
RUC real de la vidriería, y antes de emitir nada de verdad.

### E16 — Claude — la unidad: en el XML estaba mal, en el ticket engañaba

Rama `e16-unidad-sunat`. Solo `backend/`.

Rodrigo miró `6 MTR x 153.00` y dijo que eso se lee como **seis metros** cuando son **seis
cortes de vidrio**. Tenía razón, y mirando por qué apareció salió algo peor.

### El bug: el XML llevaba una unidad que no existe

`venta_item.unidad_sunat` guarda el valor del contrato (`UNIDAD`, `METRO`, `SERVICIO`).
`EmisionFacturasWorker` lo lee y `GeneradorXmlSunat` lo ponía **tal cual** en el XML:

```java
.unidadMedida(i.unidadSunat())
```

Pero el XML necesita el código del **catálogo 03** de SUNAT: `NIU`, `MTR`, `ZZ`. El propio
contrato lo dice en `modelo-datos.md`: *`UNIDAD`(NIU) | `METRO`(MTR) | `SERVICIO`(ZZ)*. O
sea: una factura real salía con `unitCode="METRO"`, que no existe.

**Por qué nadie lo vio.** Dos razones, y las dos son interesantes:

1. La boleta de E11a que SUNAT aceptó viajó por **resumen diario**, que no lleva la unidad
   de cada ítem. El camino que sí la lleva —la factura individual— nunca se recorrió de
   verdad contra el beta.
2. Todos los tests le pasaban `"NIU"` **a mano** al generador. Production le pasa lo que
   hay en la base. El test estaba de acuerdo con un dato que production nunca produce: el
   mismo patrón que vengo marcándole a los agentes desde la ola 5, acá en nuestro backend.

Probado antes de arreglar:

```
org.opentest4j.AssertionFailedError: expected: <NIU> but was: <UNIDAD>
```

### Qué se cambió

- `GeneradorXmlSunat.codigoUnidad()` traduce `UNIDAD→NIU`, `METRO→MTR`, `SERVICIO→ZZ`, y
  **revienta** ante cualquier otra cosa. Mejor fallar al generar que mandarle a SUNAT un
  código inventado.
- Los tests ahora le entregan el valor del contrato, no el código ya traducido, que es lo
  que hace production.
- En el ticket la unidad **se calla cuando es `UNIDAD`**: `6 x 153.00` en vez de
  `6 UND x 153.00`. En A4 la columna UM se mantiene, porque ahí sí hay lugar y es un
  documento formal.

### Lo que queda abierto, y no es código

Los tres vidrios de la base están guardados con `unidad_sunat = METRO`, pero se venden por
pieza: deberían ser `UNIDAD`. Dos cosas:

- hay que corregir esos productos (decisión de Rodrigo, porque cambia lo que dice el
  comprobante);
- y la pantalla de Productos **no tiene campo de unidad**: siempre manda `UNIDAD`, así que
  ni se puede arreglar desde la app ni se puede dar de alta un `SERVICIO`.

### E17 — Claude — la cabecera del comprobante: emisor, documento y adquirente

Rama `e17-cabecera-comprobante`. Solo `backend/` (y `.env.example`).

Rodrigo pidió separar los datos de la tienda de los del cliente, como en los ejemplos de
SUNAT, y preguntó si se podía poner la dirección de la tienda. Sí: **es obligatorio**.

### Lo que dice la norma

Del **Anexo II de la RS 318-2017** (boleta de venta electrónica), columnas *requisito
mínimo* y *representación impresa*, las dos marcadas:

| | campo |
|---|---|
| 2 | Apellidos y nombres, denominación o razón social |
| 3 | Nombre comercial, si lo tuviera |
| 4 | **Domicilio fiscal** |
| 5 | Número de RUC |

Del adquirente pide *"Tipo y número de documento"* y *"Apellidos y nombres"*, y solo cuando
el importe pasa de S/ 700. **La dirección del adquirente no está en la lista**: se puede
poner, no es obligatoria.

Dos cosas más que salieron del mismo anexo:

- La leyenda obligatoria es exactamente *"Representación impresa de la factura
  electrónica"*, "solo en la representación impresa". Es la que ya usábamos.
- Sobre la unidad de medida: *"No será necesario consignar la unidad de medida si ésta es
  'NIU' (unidad) o 'ZZ'"*. E16 ya la callaba para `UNIDAD`; ahora también para `SERVICIO`.

### Qué se cambió

- **Bloque del emisor** arriba a la izquierda: razón social en negrita, nombre comercial,
  domicilio fiscal, ubigeo.
- **Recuadro del documento** arriba a la derecha, con RUC, denominación y número — como en
  los ejemplos de SUNAT. En ticket no hay ancho para dos columnas, así que va apilado.
- **Bloque del adquirente** debajo, separado por una regla horizontal.
- La etiqueta del nombre **cambia con el documento**: `Apellidos y nombres` para una
  persona, `Denominación o razón social` para una empresa. Antes era siempre "Cliente",
  que no es ninguna de las dos.

### El test

`elNombreDelAdquirenteSeEtiquetaSegunSuDocumento` convierte al cliente en empresa y exige
la etiqueta correcta. Roto a propósito, devolviendo "Cliente" como antes, fallan dos tests
y el mensaje muestra el PDF entero: `... Cliente: Comercial Los Andes S.A.C. ...`.

Suite completa: `Tests run: 46, Failures: 0` · `BUILD SUCCESS`.

### Lo que falta, y no es código

El `.env` local no tenía ninguno de los `SUNAT_*`, así que la cabecera salía vacía. Quedó
cargado con datos **de prueba** (RUC `20000000001`, el público del beta) y el ubigeo real,
Comas. Faltan, y son de Rodrigo: **razón social, nombre comercial y domicilio fiscal
reales**, cuando tenga el RUC y el certificado.

### E18 — Claude — la cabecera, ajustada a los comprobantes que la tienda ya emite

Rama `e18-cabecera-como-el-ejemplo`. Solo `backend/`.

Rodrigo pasó dos comprobantes reales de la vidriería (en `data/`, que está ignorado por
git) y tres correcciones sobre E17.

### Qué se cambió

- **Etiquetas**: `Señor(es)` para una persona y `Razón social` para una empresa, que es
  como las nombra la vidriería hoy. E17 usaba las del anexo —"apellidos y nombres",
  "denominación o razón social"—, correctas pero más largas y ajenas.
- **El nombre comercial va primero**, encima de la razón social, las dos en negrita. Así
  está en los comprobantes que ya emite: lo que el cliente reconoce es el nombre del
  negocio, no el nombre de la persona.
- **El recuadro del documento se ajusta a su contenido.** Medía 70 pt para tres líneas de
  14: sobraban 16 pt abajo y unos cuantos arriba, y se veía como un renglón vacío dentro de
  la caja. Ahora `CAJA_ALTO = 52`, que es 3 × 14 más 5 de aire arriba y abajo. Además el
  orden dentro de la caja es el del ejemplo: denominación, `RUC: …`, número.

### Lo que no es código, y es lo que faltaba

La cabecera salía en blanco porque el `.env` local no tenía los `SUNAT_*`. Ya está cargado
con los datos reales sacados de `data/`: nombre comercial, razón social, RUC, domicilio
fiscal y ubigeo.

**Eso vive solo en `despliegue/.env`, que git ignora. El repo es público: no debe aparecer
en ningún archivo versionado, ni en un test, ni en un ejemplo.** Los tests siguen usando el
RUC `20000000001`, el público del beta.

### Una diferencia que no se copia

El ejemplo de la tienda termina con *"Esta es una representación impresa … generada en el
Sistema de la SUNAT"*. Esa leyenda es de los comprobantes emitidos **desde el portal de
SUNAT con Clave SOL**. Nosotros emitimos desde sistema propio, así que la nuestra es la que
manda el anexo: *"Representación impresa de la boleta de venta electrónica"*. Copiar la
otra sería declarar algo falso.

Suite completa: `Tests run: 46, Failures: 0` · `BUILD SUCCESS`.

### E19 — Claude — Gradle y AGP para Flutter 3.50.3

Rama `e19-gradle-para-flutter-3-50`. Solo `app/`.

El APK dejó de compilar sin que nadie tocara el proyecto. **Flutter se actualizó solo** a
3.50.3 (revisión del 2026-12-10) y subió sus mínimos.

### Tres paredes seguidas

El error cambiaba en cada intento, cada uno tapando al siguiente:

1. `Building with plugins requires symlink support` — el **Modo de desarrollador de Windows**
   estaba apagado (`AllowDevelopmentWithoutDevLicense = 0`). Flutter arma los plugins con
   enlaces simbólicos, y crearlos en Windows pide un privilegio que por defecto solo tiene
   el administrador. Por eso falla únicamente en proyectos con plugins. No es del repo: es
   de la máquina.
2. `Your project's Gradle version (9.1.0) is lower than Flutter's minimum of 9.3.1`.
3. `Your project's Android Gradle Plugin version (9.0.1) is lower than Flutter's minimum of
   9.1.1`.

### Qué se cambió

- Gradle wrapper **9.1.0 → 9.5.0**. El mínimo duro era 9.3.1, pero el propio build avisa que
  *"Flutter support for your project's Gradle version (9.3.1) will soon be dropped"*: hacerlo
  en dos pasos era volver a pasar por acá en un mes.
- AGP **9.0.1 → 9.1.1**, el mínimo que pide.
- `pubspec.lock`: 7 dependencias subieron (`stack_trace`, `test_api`, `vector_math` y otras).
  **No es opcional** — es el SDK nuevo resolviendo distinto. En el primer intento las revertí
  creyendo que era ruido del build; volvieron solas. Van adoptadas a propósito.
- `analysis_options.yaml`: migración que hace el propio Flutter para excluir `build/` y las
  carpetas de plataforma.

### Verificación

```
flutter test     -> +48: All tests passed!     (los mismos 48 de antes)
flutter analyze  -> 14 issues, todos info
flutter build apk --release --dart-define=API_URL=http://<IP>:8080/api/v1  -> 56.5 MB
```

Y lo que de verdad importa del APK, comprobado dentro del binario:

```
grep -a -c '192.168.0.203'            libapp.so -> 1
grep -a -c 'facturador-vidrieria.example' libapp.so -> 0
```

El define entró y la URL de ejemplo no quedó. Instalado en el celular: `Success`.

### Lo que deja abierto

Los 14 avisos de `analyze` son nuevos y todos el mismo:
*"'package:flutter/material.dart' is deprecated … Use package:material_ui/material_ui.dart"*.
Son `info`, no rompen nada hoy, pero es una migración que Flutter va a terminar exigiendo.
No entra acá: mezclarla con un arreglo de compilación sería meter dos cosas en un entregable.

### E20 — Claude — la emisión real nunca había corrido

Rama `e20-emision-real-nunca-habia-corrido`. `backend/` y `despliegue/Dockerfile`.

Se encendió el adaptador `sunat` contra el beta por primera vez. Las once ventas de prueba
decían "en cola" en la app y nadie sabía por qué. Salieron **tres bugs encadenados**, y
ninguno se veía con el adaptador en `falsa`.

### 1. Las rutas de Camel nunca se registraban en el artefacto desplegado

El síntoma final era:

```
No consumers available on endpoint: direct://xsender-billService
Routes startup (started:0)
```

OpenUBL XSender descubre sus rutas **escaneando un paquete del classpath**. Dentro del jar
ejecutable de Spring Boot las clases viven en `BOOT-INF/classes` y `BOOT-INF/lib/*.jar`, y
ese escaneo no encuentra nada. En los tests sí funciona, porque ahí el classpath es plano.

**Por eso `SunatBetaIntegrationTest` pasaba mientras la emisión desplegada no había
funcionado nunca.** El mismo patrón de siempre: el test corría sobre un montaje que
producción no usa.

La imagen ahora se despliega **explotada** (`java -Djarmode=tools -jar app.jar extract`), que
deja el mismo classpath plano que ven los tests. Después del cambio: `Routes startup
(started:4)`.

Se probó primero registrar `SunatRouteBuilder` a mano. Funcionaba a medias —después pedía un
bean de CXF que el mismo escaneo tampoco creaba— y nos ataba a las internas de OpenUBL. Se
descartó por el arreglo de fondo.

### 2. Una venta mala frenaba la cola entera

`procesar()` llamaba a `prepararDocumentos()` **antes** del bucle de envío, sin protección.
Una factura cuyos importes no cuadraban lanzaba, la excepción subía, y las otras cinco —ya
firmadas y en cola— no se enviaban. Desde afuera parecía que SUNAT no contestaba.

Ahora cada venta se prepara sola y preparar no puede tumbar a enviar. El test
`unaFacturaQueNoCuadraNoFrenaALasDemas` lo fija contra una base real. Roto a propósito:

```
AssertionFailedError: una venta que no cuadra no puede tumbar el trabajo entero
  ==> Unexpected exception thrown: IllegalArgumentException: Los totales XML generados no coinciden
```

### 3. El error real quedaba invisible

`SunatDirectoAdapter` envuelve **cualquier** excepción como `EmisionTimeoutException`. Un
SOAP fault, una credencial mala o un XML inválido entran todos al camino de "reintentar en
dos minutos", para siempre, sin registrar la causa. Así se veían cinco documentos en
`CONSULTANDO` sin un solo mensaje. Ahora la causa se registra.

### El resultado

```
El Resumen diario RC-20261218-1, ha sido aceptado     codigo 0
B001-1..5  ->  ACEPTADA
```

**Cinco boletas aceptadas por SUNAT**, de punta a punta: venta en la base, resumen diario
armado, XML firmado con un certificado autofirmado, envío, ticket, consulta y CDR guardado.

### Lo que queda abierto

- **Las facturas individuales siguen fallando** con `SoapFault: Internal Error` de SUNAT. El
  camino del resumen diario (boletas) funciona; el de documento individual nunca se había
  probado, ni siquiera en el test optativo, que solo ejercita el resumen.
- **Una factura no se puede emitir** porque el XML suma un centavo de más: el backend redondea
  cada línea y después suma (`12.71 + 322.03 = 334.74`), mientras OpenUBL suma las líneas en
  precisión completa y redondea al final (`334.745… -> 334.75`). Los datos guardados están
  bien; lo que no cuadra es dónde se redondea. Necesita decisión, no parche.

### E21 — Claude — la factura individual sí entra al beta: el `Internal Error` no era del envío

Rama `e21-factura-individual-beta`. Solo `backend/`.

E20 dejó anotado que *"las facturas individuales siguen fallando con `SoapFault: Internal
Error`"*. **El envío nunca fue el problema.** El fault venía de la consulta del CDR, y la
consulta se había vuelto una trampa de la que el documento no salía nunca.

### Lo primero: el envío funciona, y funcionaba desde E20

Corriendo el test optativo que ya existía y nadie había corrido —`SunatBetaIntegrationTest
#envioRealAlBetaDevuelveCdr`— con el cuerpo SOAP a la vista
(`-Dorg.apache.cxf.logging.enabled=pretty`), SUNAT contestó a la primera:

```
RESP_IN  ResponseCode: 200   <br:sendBillResponse>...<applicationResponse>
SUNAT BETA respuesta=0 mensaje=La Factura numero F001-1, ha sido aceptada cdr_bytes=1304
```

El ZIP que viajó se llama `20000000001-01-F001-1.zip` y adentro va
`20000000001-01-F001-1.xml`, el mismo nombre que el `cbc:ID` del XML.

### De dónde salía el `Internal Error`

Del **otro** servicio. Leyendo la traza completa en vez del renglón del fault:

```
Message History
    xsender-billConsultService/xse from[direct://xsender-billConsultService]
...
Caused by: org.apache.cxf.binding.soap.SoapFault: Internal Error
    at ...
Caused by: ... SunatDirectoAdapter.consultarCdrDocumento(SunatDirectoAdapter.java:72)
```

`getStatusCdr` **no vive en el mismo servicio que `sendBill`**: está en otro contexto
(`ol-it-wsconscpegem`). La URL se derivaba con
`endpoint.replace("billService","billConsultService")`, que contra el beta apunta a
`ol-ti-itcpfegem-beta/billConsultService`. Comprobado con `curl`:

| URL | respuesta |
|---|---|
| `e-beta…/ol-ti-itcpfegem-beta/billConsultService?wsdl` | **200 con 0 bytes** — no hay servicio ahí |
| `e-beta…/ol-it-wsconscpegem-beta/billConsultService?wsdl` | 404 |
| `e-factura…/ol-it-wsconscpegem/billConsultService?wsdl` | 200, WSDL real (1900 bytes) |

O sea: **en el beta de SUNAT no existe la consulta de CDR**, y la URL que usábamos tampoco
existe en ningún lado.

**Por qué el resumen diario nunca lo vio.** La ruta `xsender-billService` de OpenUBL tiene
`onException(SoapFault.class).continued(true)`, así que un fault del envío se convierte en
respuesta con código SUNAT. La ruta `xsender-billConsultService` **no tiene ese manejador**:
ahí el fault sale como excepción. Y el resumen nunca llama a `getStatusCdr` —usa `getStatus`
con el ticket, que sí está en `billService`—, así que recorría solo el camino protegido.

### El bug de verdad: la consulta era una puerta sin salida

En `EmisionFacturasWorker.procesar`, un documento en `CONSULTANDO` se consultaba **antes** de
reenviarse:

```java
respuesta = emision.consultarCdrDocumento(documento);   // revienta
if (respuesta == null) respuesta = emision.enviarFactura(documento);   // nunca llega
```

La excepción subía, el `catch` volvía a consultar —fallaba otra vez— y dejaba el documento
en `CONSULTANDO` con `siguiente_intento` a dos minutos. **El reenvío no corría nunca.** Lo
mismo en `EmisionDocumentoService.enviar`. Cinco facturas llevaban 14 intentos así, sin CDR
y sin un solo código de respuesta, con el plazo legal de 3 días corriendo.

Medido antes de tocar nada, poniendo **una sola** de las cinco en `POR_ENVIAR` a mano —el
estado que sí reenvía—:

```
20000000001-01-F001-1.xml | ACEPTADA | 0 | La Factura numero F001-1, ha sido aceptada | cdr: t
```

El envío andaba. Lo que no andaba era volver a intentarlo.

### Qué se cambió

- **`SunatDirectoAdapter`**: la URL de consulta es su propia configuración,
  `facturador.sunat-consulta-endpoint` (`SUNAT_CONSULTA_ENDPOINT`), no un
  `replace` sobre la del envío. Vacía —el caso del beta— devuelve `null` ("no pude
  consultar") y avisa por log, en vez de golpear un servicio que no existe.
- **`EmisionFacturasWorker` y `EmisionDocumentoService`**: una consulta que revienta
  significa *"no sé si SUNAT lo tiene"*, no *"no sigas intentando"*. Se registra y se reenvía
  el mismo archivo firmado. No puede nacer un comprobante duplicado: son los mismos bytes, el
  mismo `cbc:ID` y el mismo nombre de ZIP.

### Los tests, y cómo se comprobaron

Tres, cada uno roto a propósito en **la línea de producción** y corrido roto:

| Roto a propósito | Resultado |
| --- | --- |
| `EmisionDocumentoService`, volviendo a `emision.consultarCdrDocumento(documento)` | `EmisionTimeoutException: No se pudo consultar getStatusCdr antes del reintento` (el reenvío nunca corre) |
| `EmisionFacturasWorker`, lo mismo en la rama `CONSULTANDO` | `AssertionFailedError: una consulta de CDR que revienta no puede dejar el documento sin reenviar: [{F001-1, CONSULTANDO, tiene_cdr=false}, {F001-2, CONSULTANDO, tiene_cdr=false}] ==> expected: <0> but was: <2>` |
| `SunatDirectoAdapter`, sacando la guarda y volviendo al `replace` | `EmisionTimeoutException: No se pudo consultar getStatusCdr antes del reintento` |

El segundo reproduce exactamente lo que pasó: el documento vuelve a `CONSULTANDO` sin CDR.

Suite completa: `tests=51 failures=0 errors=0 skipped=2` (los dos optativos del beta).

### El resultado, en el backend desplegado

Imagen reconstruida y las cinco facturas que llevaban desde la mañana trabadas, sin tocar la
base a mano:

```
 20000000001-01-F001-1.xml | ACEPTADA | 0 | La Factura numero F001-1, ha sido aceptada | cdr: t | venta: ACEPTADA
 20000000001-01-F001-2.xml | ACEPTADA | 0 | La Factura numero F001-2, ha sido aceptada | cdr: t | venta: ACEPTADA
 20000000001-01-F001-3.xml | ACEPTADA | 0 | La Factura numero F001-3, ha sido aceptada | cdr: t | venta: ACEPTADA
 20000000001-01-F001-4.xml | ACEPTADA | 0 | La Factura numero F001-4, ha sido aceptada | cdr: t | venta: ACEPTADA
 20000000001-01-F001-5.xml | ACEPTADA | 0 | La Factura numero F001-5, ha sido aceptada | cdr: t | venta: ACEPTADA
```

Y el CDR guardado es el de SUNAT, firmado por SUNAT (RUC `20131312955`), no una respuesta de
transporte:

```
<cbc:ResponseCode>0</cbc:ResponseCode>
<cbc:Description>La Factura numero F001-4, ha sido aceptada</cbc:Description>
<cbc:ID>F001-4</cbc:ID>
```

### Lo que se descartó, con evidencia

- **El correlativo sin ceros a la izquierda no es el problema.** SUNAT aceptó
  `20000000001-01-F001-1.zip` tal cual. El `cbc:ID` del XML (`F001-1`) y el nombre del ZIP
  coinciden, que es lo que la norma exige. Los ocho dígitos del PDF (`F001-00000001`) son
  solo el encabezado impreso —igual que los imprime la propia SUNAT—; el QR usa
  `String.valueOf(correlativo)`, el mismo valor que el XML. No hay inconsistencia.
- **Lo que decía el agente anterior —`codigo=0` reenviando un documento— no estaba
  respaldado.** Antes de tocar nada, `emision_documento` tenía las cinco filas en
  `CONSULTANDO` con `cdr is null`, `respuesta_codigo` null y 13-14 intentos. Era falso.
- **Reenviar el mismo archivo firmado no duplica el comprobante.** Probado contra el beta:
  con `F001-1` ya aceptada, borrando el CDR guardado y volviendo a mandarlo, SUNAT devolvió
  otra vez `0 / La Factura numero F001-1, ha sido aceptada`. **Ojo: esto se midió en el beta;
  en producción no está comprobado.**

### Lo que queda abierto

- **`SUNAT_CONSULTA_ENDPOINT` hay que cargarlo en producción**, con
  `https://e-factura.sunat.gob.pe/ol-it-wsconscpegem/billConsultService`. Mientras esté
  vacío, un envío sin respuesta se reintenta sin poder preguntar antes si SUNAT ya lo tiene.
  En el beta no hay alternativa —ese servicio no existe ahí—, pero en producción sí, y es la
  red de contención contra el error 1033. Va en `despliegue/.env`, que esta rama no toca.
- **El `getStatusCdr` de producción además pide usuario SOL con permiso de consulta.** No se
  pudo probar: no hay credenciales de producción todavía.
- **Un fault SOAP con `faultcode` no numérico sigue entrando como "timeout".** El
  `SoapSunatErrorResponseProcessor` de OpenUBL lanza
  `IllegalStateException("Could not extract sunat error code")` si no puede sacar un número
  del `faultcode` ni del mensaje —exactamente el caso de `Server / Internal Error`—, y eso
  vuelve a caer en el camino de reintentar. Hoy no estorba porque el envío anda; si algún día
  SUNAT contesta así en el envío, el síntoma va a ser el mismo que acabamos de desenredar.
- **La factura del centavo sigue sin emitirse**, y no se tocó: es la decisión que espera a
  Rodrigo. En el log del backend desplegado se la ve a cada vuelta del poller:
  `No se pudo preparar la factura ... Los totales XML generados no coinciden con los importes
  fiscales (base=334.75, igv=60.26, total=395.01)`. Con el arreglo de E20 ya no frena a las
  demás.
- **Para leer el cuerpo SOAP, `-Dorg.apache.cxf.logging.enabled=pretty`.** Fue lo que destrabó
  todo esto en una corrida. **No dejarlo prendido en producción**: el log imprime el
  `wsse:Password` del usuario SOL en claro.

### E22 — Claude (noche, con autoridad delegada) — el centavo: manda 334.74

Rama `e22-redondeo-por-linea`, PR #26. Solo `backend/` y estos docs. Auditado por **Codex**.

Ejecuta la decisión de Rodrigo de `docs/estado.md`: el XML lleva el total del backend.

### Dónde estaba el centavo

No en el redondeo del backend, que no se tocó. En OpenUBL xbuilder 5.1.1, `GeneradorXmlSunat`
le pasaba `igvBaseImponible` ya redondeado pero dejaba `iscBaseImponible` vacío.
`IscBaseImponibleRule` lo rellena con **`cantidad × precio` sin redondear**, y ese campo es
justo el que:

- pinta el `LineExtensionAmount` de cada línea (`document-line.xml`: `{#if item.iscBaseImponible}`), y
- suman `DetalleUtils.getImporteSinImpuestos` y `calImpuestoByTipo` para el encabezado.

`5 × 2.5423728814 + 10 × 32.2033898305 = 334.7457…` → `334.75`. El comprobante dice
`12.71 + 322.03 = 334.74`.

### El arreglo

Cada línea lleva `iscBaseImponible = valor_venta`, `isc = 0` y `totalImpuestos = igv`, los
tres ya redondeados como los guardó el backend. OpenUBL ya no recalcula nada, y el encabezado
sigue siendo **la suma de las líneas**, así que no pueden divergir. `validarTotalesXml` ahora
también exige que los `LineExtensionAmount` de las líneas sumen el valor de venta declarado.

### Tests

`Tests run: 52, Failures: 0, Errors: 0, Skipped: 2` (los optativos del beta), Docker encendido.

Nuevo: `GeneradorXmlSunatTest#elXmlLlevaLosImportesYaRedondeadosPorLineaYLasLineasSumanElTotal`,
con los importes exactos de F001-6. Corrido **antes** del arreglo y otra vez **quitando solo**
`.iscBaseImponible(i.valorVenta())`; las dos veces:

```
GeneradorXmlSunatTest.elXmlLlevaLosImportesYaRedondeadosPorLineaYLasLineasSumanElTotal <<< ERROR!
java.lang.IllegalArgumentException: Los totales XML generados no coinciden con los importes fiscales (base=334.75, igv=60.26, total=395.01)
```

Es el mismo mensaje que el backend desplegado registraba a cada vuelta del poller.

### Contra el beta de verdad

Imagen construida desde la rama y levantada en el despliegue local. Sin tocar la base, el
poller tomó la factura que no se podía preparar:

```
F001-6 | ACEPTADA | 0 | La Factura numero F001-6, ha sido aceptada | cdr:true | venta:ACEPTADA
```

CDR `R-20000000001-01-F001-6.xml`: `ResponseCode 0`, firmado por SUNAT (`SignSUNAT`, RUC
20131312955), **sin `cbc:Note`**: sin observaciones. XML enviado: encabezado
`334.74 / 60.26 / 395.00`, líneas `12.71 + 322.03` y `2.29 + 57.97`.

**Las seis facturas del beta están en `ACEPTADA` con CDR.**

### La auditoría de Codex

Pedido en `backend/target/pedido-auditoria-e22.md` (ignorado por git). Codex rastreó las
reglas y plantillas de xbuilder, corrió la suite él mismo (`52 / 0 / 0 / 2`) y rompió el
arreglo (mismo `base=334.75`). Resultado textual: **"NO ENCONTRÉ NADA QUE BLOQUEE"**.

Lo que **no** hizo, aunque se le pidió: probar casos propios con más de dos líneas o
cantidades fraccionarias. Lo dice él mismo; argumenta que la suma itera todas las líneas sin
depender de la cantidad. Es razonable —la base de cada línea ahora es `valor_venta` tal cual,
sin cuenta de por medio—, pero queda anotado como no medido.

### Decisiones que tomé por mi cuenta

- Forzar desde la **línea** (`iscBaseImponible`) y no fijando los totales del encabezado. Así
  el encabezado no puede contradecir a las líneas.
- La guarda de "las líneas suman lo declarado" en `validarTotalesXml` **no tiene un test que
  la rompa por separado**: con el arreglo puesto no hay entrada pública que la dispare. Es
  defensiva.
- `PriceAmount` sigue saliendo con 2 decimales (`2.54`, `32.20`) y `2.54 × 5 ≠ 12.71`. SUNAT
  lo aceptó sin observación en el beta. No se tocó.
- Para desplegar construí la imagen desde el worktree con el tag `despliegue-backend` y la
  levanté desde el checkout principal (`up -d --no-build backend`), porque el certificado se
  monta con ruta relativa (`./certificados`) que solo existe allá. La imagen anterior quedó
  como **`despliegue-backend:pre-e22`** por si hay que volver.

### Lo que quedó fuera (no era mío decidirlo, sigue igual que en E21)

- `SUNAT_CONSULTA_ENDPOINT` para producción y el usuario SOL con permiso de consulta.
- El reenvío de un documento que no se puede consultar: medido que no duplica en el beta, no
  en producción. No se tocó.

---

## Ola 12 — notas de crédito. Solo backend

### E23 — notas de crédito, lado servidor — carpeta `backend/`

Rama `e23-notas-credito`. **Solo `backend/`** y estos docs. Contrato: `modelo-datos.md` **v0.4.0**,
sección "Notas de crédito" — leerla entera antes de escribir nada, incluida la advertencia del
motivo `09`.

Decidido con Rodrigo el 18/12/2026: **solo backend**, sin tocar la app. Series **`FN01`** (modifica
factura) y **`BN01`** (modifica boleta).

#### Alcance

1. `tipo` de `venta` acepta `NOTA_CREDITO_BOLETA` y `NOTA_CREDITO_FACTURA`; tres campos nuevos
   (`documento_modificado_id`, `motivo_codigo`, `motivo_descripcion`) obligatorios en esos dos
   tipos y prohibidos en el resto. Migración de base.
2. Dos filas nuevas en `serie` (`FN01`, `BN01`), numeradas por el servidor con el mismo bloqueo
   transaccional que boletas y facturas, correlativo propio desde 1.
3. Endpoint para emitirla, en `openapi.yaml`. Valida **todo** lo de la sección del contrato:
   el tope acumulado, sobre qué se puede emitir, el cliente heredado, un solo comprobante por nota.
4. XML de la nota con OpenUBL (`CreditNote`), firmado, con los importes **ya redondeados por
   línea** como dejó E22. `validarTotalesXml` tiene que cubrirla igual que a la factura.
5. Entra a la cola de emisión existente. No se construye una cola nueva.
6. Los cinco casos de cálculo del contrato, como tests.

#### Lo que NO entra

- La app. Ninguna pantalla, ningún cambio en Flutter.
- La **comunicación de baja**. `GeneradorXmlSunat.comunicacionBaja()` ya existe sin usar; cerrarla
  es otro entregable. No la toques de paso.
- Notas de **débito**. El enum del catálogo 09 es solo de crédito.
- Los motivos del catálogo 09 fuera de los seis del contrato.

#### El punto que decide el diseño, y se decide midiendo

Una nota sobre **boleta** la norma admite por los dos caminos (individual o resumen diario; contrato,
art. 14.2). Se implementa **individual para las dos**, porque el camino individual hay que
construirlo igual para las facturas y así hay un solo circuito.

**Hay que probarlo contra el beta, no razonarlo.** Emitir una nota sobre una de las cinco boletas
ya aceptadas y mirar qué contesta SUNAT:

- CDR con `ResponseCode=0` → un solo camino, listo.
- Rechazo → fallback: meterla en el resumen diario. OpenUBL lo soporta
  (`Comprobante.comprobanteAfectado` en el paquete `sunat.resumen`), pero `GeneradorXmlSunat.resumen()`
  hoy fija `tipoOperacion("1")` y `Catalog1_Invoice.BOLETA`, así que habría que abrirlos.

Si sale el rechazo, **pará y reportá antes de construir el fallback**: cambia el alcance.

#### Cómo se prueba

```
# JAVA_HOME en el 21 y Docker Desktop prendido, o los tests de integracion se OMITEN en silencio
java -version
cd backend && mvn -B clean verify
```
Mirar el número de `Skipped`. Un `BUILD SUCCESS` con tests omitidos no es un entregable verificado.

Contra el beta: `SUNAT_EMISION_ADAPTER=sunat`, `SUNAT_CONSULTA_ENDPOINT` vacío (en el beta
`getStatusCdr` no existe). Credenciales del beta, `MODDATOS/MODDATOS` — **no** las de producción:
el beta no las valida y no hay nada que ganar.

#### Criterios de aceptación

- Los cinco casos del contrato pasan, con los importes exactos de la tabla.
- Una nota que pasa el tope **no se numera** — el correlativo no se consume.
- Una nota sobre una venta `RECHAZADA`, sobre una cotización o sobre otra nota: rechazada con
  mensaje en español.
- Una nota sobre una FACTURA que todavía no está `ACEPTADA`: rechazada.
- Al menos una nota real aceptada por el beta, con su CDR firmado, y el número de comprobante
  anotado en el reporte.
- Romper a propósito la validación del tope y ver que algún test se cae. Si no se cae, el test
  es decorativo.

### E23 — resultado (Claude, directo, 18/12/2026)

Rama `e23-notas-credito`. **Hecho.** Gate: `mvnw clean verify` → **83 tests, 0 fallas,
4 omitidos** (los de beta, optativos por diseño; se corrieron aparte con `-Dsunat.beta=true`).

#### El punto de arquitectura: resuelto midiendo, y salió que sí

El brief mandaba preguntarle al beta si acepta una nota sobre **boleta** enviada
individualmente, en vez de discutir la norma. Respuesta de SUNAT:

```
### nota FN01-1 sobre F001-6 (motivo 07) -> codigo=0  "La Nota de Credito numero FN01-1, ha sido aceptada"  cdr=1315 bytes
### nota BN01-1 sobre B001-1 (motivo 07) -> codigo=0  "La Nota de Credito numero BN01-1, ha sido aceptada"  cdr=1313 bytes
```

**Un solo circuito para las dos.** No hace falta el fallback por resumen diario, y
`GeneradorXmlSunat.resumen()` queda sin tocar.

#### Dos bugs que ningún test habría encontrado sin recorrer el camino

**1. OpenUBL informaba el motivo equivocado, y el XML validaba igual.**

`xbuilder` 5.1.1 pone `comprobanteAfectadoTipo` (catálogo **01**) en
`DiscrepancyResponse/ResponseCode`, donde SUNAT espera el motivo (catálogo **09**). Su
plantilla `creditNote.xml` **nunca renderiza `tipoNota`**, aunque `TipoNotaCreditoRule` lo
normalice. Comprobado con una sonda: con `tipoNota("07")` el XML sale con
`<cbc:ResponseCode>01</cbc:ResponseCode>`.

Es exactamente el patrón del centavo de E22 — la librería rellena un campo sola — con el
agravante de que **`01` y `03` son motivos legales del catálogo 09**, así que SUNAT acepta
el XML sin chistar. Toda nota sobre factura se habría informado como `01` (anulación de la
operación) y toda nota sobre boleta como `03` (corrección de la descripción). Una devolución
de dos planchas declarada como la anulación de la factura entera.

Se corrige después de renderizar (`corregirMotivoDelCatalogo09`), y si la plantilla cambia de
forma el método **revienta** en vez de dejar pasar un motivo equivocado. El test recorre los
**seis** motivos a propósito: con el arreglo roto, el `01` pasa igual porque coincide con el
código de factura. Un test de un solo motivo habría dado verde con el bug adentro.

**2. El tope acumulado no aguantaba notas simultáneas.**

El cerrojo era el del id de la nota, como en `crear`. Dos notas distintas sobre la misma
factura toman cerrojos distintos, las dos leen lo acreditado antes de que la otra inserte, y
las dos pasan. El `for update` de la serie no alcanza: serializa el numerado, que pasa
**después** de validar el tope.

Medido rompiendo el arreglo: seis notas de `400.00` acreditaron **`2400.00` sobre una factura
de `1760.00`**. Se agrega un segundo cerrojo sobre el documento modificado, en orden fijo
para que no haya abrazo mortal.

#### Lo que quedó fuera, y por qué

- **La representación impresa de la nota.** Saldría rotulada "BOLETA DE VENTA ELECTRÓNICA" y
  con tipo `03` en el QR, y sin el documento modificado que el Anexo N.º 3 exige en la
  impresa. Un PDF mal rotulado es peor que ninguno: el cliente se va con un papel que dice
  una cosa y un XML que dice otra. `/ventas/{id}/pdf` responde **422** para las notas, con
  test. **Es lo primero que falta.**
- **La app.** Como decía el brief.
- **La comunicación de baja.** Sigue a medias (`comunicacionBaja()` sin llamador,
  `/ventas/{id}/anular` como stub que siempre devuelve 422). No se tocó.
- **Notas de débito.**

#### Decisiones propias

- **Las notas van en `venta`, no en una tabla aparte.** Comparten ítems, numeración, cola y
  máquina de estados; el enum de `tipo` ya mezclaba `COTIZACION` (no fiscal) con los
  comprobantes. Está anotado en el contrato.
- **`ReglaNegocioException` → 422** para las reglas del dominio, como declara el OpenAPI.
  **No** se unificó con `FACTURA_REQUIERE_RUC` y las demás validaciones de E4, que siguen
  devolviendo **400** por `IllegalArgumentException`: la app de E9c ya depende de ese código
  y cambiarlo la rompe. Queda la inconsistencia, a propósito y anotada.
- **Las validaciones van también como `CHECK` en la base**, no solo en Java: los tres campos
  obligatorios en los tipos `NOTA_CREDITO_*` y prohibidos en el resto, los seis motivos del
  catálogo 09, y que una nota no se modifique a sí misma. Un script, una restauración o una
  migración futura no tienen que poder escribir una nota inválida. Con tests que lo prueban.

#### Revisión del arquitecto y auditoría de Codex

Gate final: **92 tests, 0 fallas, 4 omitidos** (los de beta, optativos).

**Codex** (auditoría en frío, otro modelo) reprodujo las tres mutaciones de forma
independiente, con los mismos mensajes: `(a)` 2 tests, `expected: <02> but was: <01>`;
`(b)` 1 test, `Se acreditaron 2400.00 sobre una factura de 1760.00`; `(c)` 3 tests. Worktree
limpio. Los tests no son decorativos. Le costó tres intentos y el motivo está en
`docs/agentes/evaluacion.md`: el encargo amplio no funcionó, el angosto sí.

**La revisión del arquitecto encontró tres cosas más**, todas con el gate ya en verde:

1. **`]]>` en el motivo dejaba el comprobante trabado en silencio.** Cierra el CDATA del
   `cbc:Description` y el XML sale malformado — pero falla en el **worker**, no en el request:
   la nota se creaba, se numeraba, devolvía 201, y después `prepararDocumentos()` logueaba y
   seguía de largo. Sin documento de emisión, reintentándose para siempre, sin llegar a SUNAT
   y sin avisarle a nadie. El modo de falla de E20. Ahora se valida en el borde de la API.
   Lo demás aguanta: acentos, comillas, `&` y texto que parece XML viajan bien, y la
   corrección del catálogo 09 le pega igual al elemento correcto (comprobado con una sonda).
2. **Un motivo de más de 250 caracteres devolvía 409 "El dato ya está registrado"**, porque
   pegaba contra el `VARCHAR(250)`. Para un campo largo eso es mentira. Ahora es 400.
3. **Faltaban el caso vecino y el formato de cable.** El caso vecino es el discriminador de la
   ola 3: el **mismo** total repartido en otra cantidad de ítems. Y no da lo mismo —
   `4×155+6×190` da `1491.52/268.48` y `10×176` da `1491.53/268.47`— así que si diera
   `1491.52` el código estaría reconociendo el total. El formato de cable: todos los tests
   llamaban al service directo, ninguno probaba que `motivo_codigo` llegue en snake_case;
   `NotaCreditoHttpTest` pega por HTTP y fija 201 / 200 / 422 / 404 / 400.

Las seis categorías del encargo quedaron: **dinero** sin `float`/`double` en ruta de dinero
(los 20 de `VentaPdfService` son coordenadas de PDFBox y son de E7a); **atajos por valor
esperado** ninguno (los aciertos de `grep` son comentarios); **el workaround de OpenUBL**
resistió todo menos `]]>`, ya arreglado; **el tope** aguanta encadenado y simultáneo;
**contrato** conforme, ahora probado por HTTP; **reglas duras** solo `backend/` y `docs/`, sin
secretos ni tests suprimidos.

#### Dudas sobre el contrato

Ninguna. Lo que estaba abierto (el camino de la nota de boleta) lo resolvió el beta.

#### Trampa del entorno encontrada

`mvn` **no está en el PATH** de esta máquina: hay que usar `backend\mvnw.cmd`. Y
`Set-Content -Encoding utf8` de PowerShell le mete BOM a los `.java` y rompe la compilación;
para editar fuentes desde la consola, usar Python o las herramientas de edición.


## E24 — La representación impresa de la nota de crédito

**Hecho.** Rama `e24-nota-credito-pdf`, apilada sobre `e23-notas-credito` porque las dos
tocan `VentaPdfService`.

Hasta E23 el endpoint devolvía **422 a propósito**: el PDF habría salido rotulado "BOLETA DE
VENTA ELECTRÓNICA" y con tipo `03` en el QR. Ahora cumple el **Anexo N.º 3 de la
R.S. 318-2017**, que se bajó de `sunat.gob.pe` y se leyó *antes* de escribir código:

| campo | qué pide | dónde está |
|---|---|---|
| 8 | la denominación "Nota de crédito electrónica", **antes de la numeración** | `Catalogo01.denominacion` |
| 31 | serie y número del documento que modifica | bloque `if(v.esNota())` |
| 32 | tipo de ese documento, **por su denominación, no por el código** | `Catalogo01.denominacion` |
| 11 | motivo o sustento, "campo lleno" | bloque `if(v.esNota())` |

El campo 32 **lo habría hecho mal sin leer el anexo**: iba a imprimir el `01` del catálogo.
El texto es explícito — "en la representación impresa debe sustituirse el código de tipo de
documento por la denominación de éste".

**Un duplicado peligroso que salió de paso:** el mapeo del catálogo 01 estaba copiado en
`EmisionFacturasWorker` y en `VentaPdfService`. Si esas dos copias se hubieran
desincronizado, el XML se llamaría `...-07-...` y el QR diría `03`: SUNAT lo acepta y el
comprobante queda mal tipificado para siempre. Ahora vive en `comun/Catalogo01`.

El test de E23 que afirmaba el 422 **quedó dado vuelta, no borrado**, para que se vea que el
bloqueo fue deliberado.

## E25 — La matriz de comprobantes contra el beta

**Hecha, 12 de 12.** Es el **gate antes de producción**.

A diferencia de los otros tests de beta, que arman el XML a mano, la matriz recorre el
**circuito completo y real**: `VentaService` numera y calcula, el worker prepara y firma, el
adaptador envía, y después se lee de la base qué contestó SUNAT. Si algo se rompe *entre* dos
capas, acá se ve.

| # | caso | resultado contra el beta |
|---|---|---|
| 1 | Factura de **un** producto | `codigo=0`, aceptada |
| 2 | Factura de **cinco** productos | `codigo=0`, aceptada |
| 3 | Nota **01** (anulación total) sobre factura | `codigo=0`, aceptada |
| 4 | Nota **07** (devolución por ítem) sobre factura | `codigo=0`, aceptada |
| 5 | Nota **09** (disminución de valor) sobre factura | `codigo=0`, aceptada |
| 6-7 | Boleta de **uno** y de **tres** productos, por resumen diario | `RC-20261219-1, ha sido aceptado` |
| 8 | Nota **06** (devolución total) sobre boleta | `codigo=0`, aceptada |
| 9 | Nota **07** sobre boleta | `codigo=0`, aceptada |
| 10 | Nota que se pasa del total | frenada por la regla, **no llegó a SUNAT** |
| 11 | Nota sobre una nota | frenada por la regla |
| 12 | el original **después** de su nota | sigue `ACEPTADA` |

**El caso 12 contesta la pregunta de Rodrigo.** Una nota de crédito **no anula ni borra** el
comprobante original: la factura sigue emitida, sigue aceptada y sigue existiendo. Quedan los
dos documentos. Lo que da de baja una factura con errores es la **comunicación de baja**, que
es otro mecanismo y está a medio construir.

### Tres cosas que salieron al armarla

1. **El valor del adaptador es `sunat`, no `directo`.** Lo deduje del comentario del
   `application.yml` y estaba mal.
2. **`@EnabledIfSystemProperty` en el método no alcanza.** Spring arma el contexto igual, así
   que el gate normal reventaba con `No qualifying bean of type EmisionPort`. Va en la clase.
3. **El beta guarda lo que se le manda.** Arrancar siempre en el correlativo 1 haría chocar
   la segunda corrida con la primera, y SUNAT contestaría que ya fueron informados: fallas
   que parecen bugs y no lo son. Cada corrida arranca en un número derivado del minuto.

### Y el resumen diario es asíncrono

La primera corrida lo dejó en `EN_PROCESO` a los 60 segundos. **No era un defecto**: el
ticket había salido bien, o sea que SUNAT aceptó el envío. Ahora se miden las dos cosas por
separado —hubo ticket (inmediato) y quedaron `ACEPTADA` (puede tardar)— y si se agota la
espera con el ticket ya emitido se reporta como pendiente, no como roto.

### Un RUC inválido en siete fixtures

`20111111111` **no es un RUC válido**: su dígito verificador es 1 y debería ser 2. Estaba en
siete tests. No era un bug de producción —`RucValidador` está bien y cableado en
`ClienteController`— pero un fixture inválido enseña el patrón equivocado. Se cambió por
`20557912879`. Los `20100070971` siguen inválidos **a propósito**: son los que prueban el
rechazo.

### Cómo correrla

```powershell
# carga SUNAT_RUC y SUNAT_RAZON_SOCIAL de despliegue/.env en SUNAT_BETA_*
cd backend
.\mvnw.cmd -B test "-Dtest=MatrizComprobantesBetaTest" "-Dsunat.beta=true"
```

Tarda ~75 segundos y **emite de verdad** contra el beta. Está fuera del `verify` normal.


## E26 — Las notas de crédito en la app

**Hecho.** Rama `e26-front-notas`. 60 tests en la app (48 previas + 12 nuevas), 0 fallas.

El modelo mental con el que se pidió esto fue *"entro, busco el comprobante, le doy a generar
nota de crédito y un motivo"*. La pantalla es exactamente eso, con una aclaración que no es un
detalle de redacción:

> **La nota no borra el comprobante.** La boleta sigue emitida, aceptada y existiendo. La nota
> es un documento *aparte* que le resta efecto. Quedan los dos.

Por eso en ningún lado dice "eliminar", y el detalle **lo dice en pantalla** en vez de dejarlo
para un manual que nadie lee. Lo que sí da de baja una factura con errores es la **comunicación
de baja**, que es otro mecanismo y sigue a medio construir.

### Qué se agregó

- `TipoVenta` suma `NOTA_CREDITO_BOLETA` y `NOTA_CREDITO_FACTURA`. Como los `switch` de Dart
  son exhaustivos, el analizador marcó solo el que había que tocar: útil, y gratis.
- `MotivoNotaCredito`: los seis del catálogo 09, con **etiqueta y ayuda en castellano**
  ("Anular todo el comprobante", "El cliente devolvió todo"), porque quien atiende el mostrador
  no tiene por qué saberse el catálogo de SUNAT de memoria.
- Los tres motivos que anulan el comprobante entero (**01**, **02**, **06**) copian todos los
  ítems y **no dejan tocarlos**: una anulación parcial no es una anulación.
- Los ítems se prellenan trayéndolos del comprobante original, en vez de hacerle tipear todo
  de nuevo. Se arman siempre por precio unitario, aunque la venta se haya cargado por total: si
  se copiara el modo `TOTAL` habría que recalcular el importe y los dos lados podrían no
  coincidir.
- **El botón solo aparece sobre una boleta o factura que SUNAT ya aceptó.** Sobre una cotización
  no hay nada que corregir, y una nota no se corrige con otra nota. El backend lo rechaza igual,
  pero ofrecer un botón que va a fallar es peor que no ofrecerlo.
- Confirmación antes de emitir, con el importe y a qué comprobante afecta, porque esto sale a
  SUNAT y no se deshace.
- El error del backend se muestra **tal cual**: ya viene en castellano y con el detalle exacto
  (*"ya se acreditaron 155.00 de 155.00 y esta nota suma 9999.00"*). Taparlo con un "ocurrió un
  error" no ayuda a nadie.

### La decisión que más vale anotar: la nota no es offline

Todo lo demás en esta app se encola y se sincroniza después. Una nota **no puede**: el backend
valida que la suma de las notas no pase el total del comprobante, y eso depende de **las otras
notas, que el teléfono no conoce**. Dejarla salir offline sería prometerle al cliente una
numeración que puede no existir. Si no hay conexión, falla y lo dice.

### Break-the-fix

| mutación | qué cayó |
|---|---|
| el botón ignora el estado de SUNAT | `Expected: false / Actual: <true>`, con `reason: estado EstadoComprobante.EN_COLA` |
| se permite nota sobre nota | cayó "no se corrige una nota con otra nota" |
| se saca el aviso de que no borra | `Found 0 widgets with text containing No lo borra` |

### Una trampa de los tests de pantalla

Un `ListView` **no construye lo que no entra en pantalla**, así que lo que vive abajo de todo no
existe para el buscador hasta que se baja hasta ahí. Dos tests fallaban por eso y no por un
bug. Y al revés: después de bajar por los seis motivos, el encabezado queda arriba fuera de
pantalla y también se descarta, así que lo del encabezado se afirma **antes** de bajar.
