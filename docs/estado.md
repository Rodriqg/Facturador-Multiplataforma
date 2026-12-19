# Estado del proyecto

Dónde quedó todo, para que una sesión nueva arranque sin releer el historial.
**Última actualización: 2026-12-18**, al cerrar E20-E22 y dejar el contrato y el brief de E23 listos.

## Continuamos acá

Lo último que se hizo: **la emisión a SUNAT quedó funcionando de punta a punta** contra el
beta, después de tres bugs encadenados que nadie había visto porque el adaptador siempre
estuvo en `falsa` (E20, E21, E22 — leelos en `docs/entregables.md`, explican el porqué).
Once comprobantes aceptados con CDR firmado por SUNAT: cinco boletas por resumen diario y
seis facturas individuales.

La tienda **ya tiene su Certificado Digital Tributario** y su clave ya está cargada en
`despliegue/.env`, en el bloque `#PROD`. Ver la sección "El certificado de firma" abajo.

**Lo que toca ahora: las notas de crédito.** Decidido con Rodrigo el 18/12. Hoy no existen
—el enum de tipos es `COTIZACION | BOLETA | FACTURA`— así que **un comprobante mal emitido
no tiene arreglo posible**. En una tienda real eso pasa en las primeras semanas, y tiene que
estar listo **antes** de la primera emisión real, no después.

**E23 está hecho** (rama `e23-notas-credito`, sin mezclar todavía). Contrato en **v0.4.0**,
OpenAPI **0.3.0**, solo backend, series `FN01` y `BN01`. Gate: **92 tests, 0 fallas**, auditado
por Codex (otro modelo) y revisado por el arquitecto.
**Dos notas aceptadas por el beta con CDR firmado**: `FN01-1` sobre `F001-6` y `BN01-1` sobre
`B001-1`, las dos con `ResponseCode=0`.

Eso **cierra el punto de arquitectura midiendo**: el beta acepta la nota sobre boleta enviada
individualmente, así que hay **un solo circuito** para las dos y no hace falta el fallback por
resumen diario.

**E24 y E25 también están hechos** (rama `e24-nota-credito-pdf`, apilada sobre la de E23).
E24 es la **representación impresa** de la nota, según el Anexo N.º 3 de la R.S. 318-2017.
E25 es **la matriz**: doce casos recorridos de punta a punta contra el beta, **12 de 12**,
incluidas las dos boletas por resumen diario (`RC-20261219-1, ha sido aceptado`).

**La base de pruebas quedó limpia (19/12/2026).** Se borraron las 11 ventas de prueba, sus 15
ítems, los 6 documentos de emisión, los 5 vínculos de resumen y los 2 resúmenes; los
correlativos de `F001` y `B001` volvieron a 0. Los 4 clientes y los 8 productos **se quedaron**.
Hay respaldo previo en `C:\Users\rodri\Respaldos_Vidrieria\` (fuera del repo).

> **OJO CON LA SECUENCIA.** La base desplegada está en **V4**. La migración
> `V5__notas_credito.sql` existe en el repo pero **todavía no está aplicada**, porque E23 no
> está mezclado: por eso la tabla `serie` solo tiene `B001` y `F001`, sin `FN01` ni `BN01`.
> **Las notas de crédito no funcionan en el entorno desplegado hasta mezclar el PR y volver a
> desplegar el backend.** Flyway aplica la V5 sola al arrancar.

**E26 también está hecho** (rama `e26-front-notas`): la app ya emite notas de crédito. El botón
aparece solo sobre una boleta o factura **que SUNAT ya aceptó**, y la pantalla dice en castellano
que **la nota no borra el comprobante**, que es el malentendido que motivó todo el entregable.
60 tests en la app, 0 fallas.

**Lo que falta ahora, por orden:**

1. **La prueba controlada en producción.** Mezclar, redesplegar (para que Flyway aplique la V5),
   emitir la factura que pidieron, y buscarla en el portal. Ojo con dónde: la factura se ve en el
   canal del **SEE-Del Contribuyente** (el permiso "Consultar Envío de Comprobante de Pago
   Electrónicos" de FACTUSER), **no** en "Consultar Factura y Nota" del SEE-SOL, que solo lista lo
   tipeado en el portal. Las boletas no se listan igual: van por resumen diario y se verifican de
   a una con la Consulta de Validez.
2. **La comunicación de baja**, que es lo que de verdad anula una factura con errores dentro de
   los 7 días. Está a medio construir (`GeneradorXmlSunat.comunicacionBaja` ya existe).
3. **El dashboard de Inicio** y el "Total: S/ 0.00" de las ventas sin sincronizar.

Los dos bugs que aparecieron al recorrer el camino están en `docs/entregables.md`, sección
"E23 — resultado". Vale leerlos: el de OpenUBL es el patrón de E22 otra vez (la librería
rellena un campo sola y el XML igual valida), y habría informado a SUNAT todas las notas con
el motivo equivocado.

Datos de SUNAT confirmados en fuente oficial (Anexo N.º 8, Catálogo 09, R.S. 193-2020):

| Código | Motivo |
|--------|--------|
| 01 | Anulación de la operación |
| 02 | Anulación por error en el RUC |
| 03 | Corrección por error en la descripción |
| 06 | Devolución total |
| 07 | Devolución por ítem |
| 09 | Disminución en el valor |

(La tabla completa llega a 13; el 13 lo agregó la R.S. 193-2020 para corregir la forma de
pago al crédito. El PDF oficial extrae con las columnas corridas dos filas: verificar contra
dos fuentes antes de codificar.)

**La pregunta de arquitectura quedó resuelta el 18/12.** Una nota sobre **boleta** admite
**los dos caminos**: el art. 14.2 de la R.S. 000048-2026 habla de la nota "cuyo ejemplar se
remitió a la SUNAT **o** cuya información se remitió mediante un resumen diario". Y los plazos
son 3 días calendario para la nota de factura (art. 12.1.a) y 7 para la de boleta; el "5 días"
de una página de SUNAT no está en el texto normativo.

Como la nota de **factura** obliga a envío individual, ese camino hay que construirlo igual, así
que **se implementa individual para las dos** y se prueba la de boleta contra el beta. Si el beta
la rechaza, el fallback es el resumen diario. Se decide midiendo, no discutiendo la norma.

**Ojo con la R.S. 000048-2026/SUNAT: entra en vigor el 1/1/2027** (postergada desde el 1/8/2026
por la R.S. 000143-2026; verificado en los dos PDF oficiales). Para lo nuestro casi no cambia
nada, pero trae una regla que sí: **una nota modifica un solo comprobante**. El contrato ya la
incorpora. Lo que dicen los blogs sobre esa resolución no coincide del todo con el texto:
verificar contra el PDF.

**No activar producción todavía.** La base tiene once ventas de prueba; si se activa, se
emiten como comprobantes fiscales reales. El `.env` tiene los pasos en orden en el bloque
`#PROD`.

## En una línea

Catorce entregables mezclados, siete olas cerradas. **La app anda en un celular real contra
el backend real**, y los cuatro bugs que aparecieron al usarla ya están arreglados. **La app y el backend ya están conectados**
(E8a) y el backend **se puede desplegar con HTTPS** (E8b). Antes de la ola 6 eran dos
circuitos que nunca se habían tocado.

El circuito de emisión funciona contra el entorno de pruebas de SUNAT: se emite una factura, SUNAT la acepta y
devuelve su CDR, se genera el PDF con QR y se comparte por WhatsApp desde el celular.
Verificado el 2026-12-13 emitiendo `F001-13127741` contra el beta.

**Nada está en producción todavía**: falta el certificado real (CDT) y el RUC de la tienda.

## Qué está mezclado

| # | entregable | agente | PR |
|---|---|---|---|
| E0 | contrato (`contrato/`) | Claude | — |
| E1 | backend: clientes y productos | Codex | — |
| E1b | pruebas de contrato | Copilot | — |
| E2 | app: base, clientes, productos | Codex | #1 |
| E3 | investigación SUNAT | Gemini | — |
| E4 | backend: ventas, numeración, auth | Codex | #2 |
| E5 | app: nueva venta y offline | Copilot | #3 |
| E6 | adaptador de emisión a SUNAT beta | Codex | #4 |
| E7a | PDF con QR, emisión real, tope del poller | Codex | #6 |
| E7b | ver el comprobante y enviarlo por WhatsApp | Copilot | #5 |
| E8a | conectar la app al backend por HTTP | Codex | #8 |
| E8b | despliegue con Docker, Caddy y HTTPS | Copilot | #7 |
| E9a | la cola no se bloquea con una venta rechazada | Codex | #10 |
| E9b | pantalla de cuotas para ventas a crédito | Codex | #11 |
| E9c | errores de validación dentro del campo | Copilot | #9 |
| E9d | precio por pie² calculado en vivo | Copilot | #12 |

Contrato en **v0.3.2**. Los doce PR están MERGED; no hay ninguno abierto.
La app: **39/39 tests**, `analyze` limpio, con los cuatro entregables de la ola 7 juntos.

## Lo siguiente

1. ~~Volver a probar el flujo completo en el celular.~~ **Hecho el 18/12/2026**: Rodrigo creó
   una factura, vio el PDF A4 con QR y lo compartió por WhatsApp. El flujo de la app cierra.
   Lo que sigue abajo es el historial de cómo se llegó, que vale por las trampas.

   La prueba del 15/12 encontró tres causas encadenadas, ya arregladas en E13 (ola 11), y
   ninguna era la sincronización de E12:

   - El APK instalado era una build **debug** compilada sin `--dart-define=API_URL`, así
     que apuntaba a `api.facturador-vidrieria.example`, que no existe. Cada intento moría
     en el DNS y la app lo tomaba como "sin conexión": fallaba en silencio. **Compilá
     siempre con el define**, y si dudás, la pantalla de ingreso ahora muestra el servidor.
   - El token dura 8 horas y `JwtFiltro` ignora uno vencido, así que Spring respondía
     **403**. La app solo reaccionaba al 401: menú normal, todo muerto, y ningún botón para
     volver a entrar.
   - Y el 403 caía en el tramo de rechazo de `_sincronizar`, que marcaba la venta
     **RECHAZADA** y la sacaba de la cola para siempre. Una sesión vencida mataba ventas
     buenas. Tres se perdieron así (eran de prueba).

   Lo verificado después del arreglo, en el celular: el backend responde 401, la app vuelve
   sola a la pantalla de ingreso, y al entrar la lista trae los comprobantes con su serie.
2. ~~**Emitir una boleta real contra el beta.**~~ **Hecho en E11a (ola 9).** Boleta aceptada
   por el beta por resumen diario. Verificado dos veces con correlativos distintos:
   `ResponseCode=0`. La prueba de romper la validó SUNAT, que rechazó con
   `2992 ... Tasa del tributo faltante para código 1000`. De paso salieron dos bugs de
   producción que solo aparecen recorriendo el camino real (ver `evaluacion.md`, ola 9).
3. **La VPS.** `docs/despliegue.md` está listo y probado en local. Falta levantarla.
4. **El CDT y el usuario SOL** — trámite del dueño, gratuito hasta el 31/12/2027.
5. **El dashboard de Inicio** (`pendientes-ui.md` punto 3). E12 le agregó el acceso al
   historial y el contador de pendientes, que es la parte que más falta hacía.
6. **Una venta sin sincronizar muestra `Total: S/ 0.00`.** El total local solo se escribe
   con la respuesta del servidor, así que mientras está en cola la pantalla miente sobre la
   plata. Chico y feo; sale del payload que ya está guardado.
7. **Notas de crédito**, y el pendiente 2 (corregir un documento mal tipeado).
8. **Impresión térmica real**: los formatos están hechos y testeados, nadie los imprimió.

## Lo que la ola 7 dejó claro sobre el método

Los cuatro problemas de la ola 7 **no los encontró ningún test ni ninguna revisión**: los
encontró el dueño usando la app en su celular. Con los cuatro adentro, `analyze` estaba
limpio y los 27 tests en verde.

Es la tercera vez que lo que falla es lo que nadie pidió. **Revisar agentes con más rigor no
sustituye usar el producto.** Después de cada ola que toque la app, hay que instalarla y
recorrerla.

## Trampas del entorno, agregadas en la ola 7

- **Un diff contra una rama vieja parece un borrado.** `git diff main..origin/<rama>` muestra
  como eliminaciones todo lo que se mezcló en `main` **después** de que esa rama saliera.
  Pasó dos veces (E8b y E9c) y las dos veces parecía que el agente había borrado trabajo
  ajeno. **Antes de acusar, correr `git log --oneline main..HEAD -- <archivo>`**: si está
  vacío, el agente no lo tocó.
- **Un PR apilado se mezcla en su rama base, no en `main`.** Cuando dos entregables tocan el
  mismo archivo se secuencian con `--base-branch`, así que el segundo apunta al primero. Si
  mezclás el padre y después el hijo, el hijo entra en la **rama base ya obsoleta**: `gh`
  dice `MERGED` y el entregable no está en `main`. Pasó con E9d. Hay que retargetear a `main`
  antes de mezclar, o comprobar `gh pr view <n> --json baseRefName`.
- **Leer los mensajes de orquestación pendientes antes de mezclar.** El informe del padre de
  la ola 7 traía el orden de merge y el apilado explicados; lo leí después de mezclar porque
  el runtime de Orca estaba caído al consultar. Si Orca no responde, eso es motivo para
  esperar, no para seguir sin la información.
- **`--dart-define` no entra en una build de `--debug`.** El APK sale con el `defaultValue` de
  `String.fromEnvironment` y la app parece "sin conexión". Se comprueba con
  `grep -a -c "192.168" libapp.so`. Ver `docs/prueba-local.md`.
- **El permiso de INTERNET** venía solo del manifest de debug que trae Flutter; ningún plugin
  lo aporta. Ya está en el manifest principal, pero conviene saberlo si se regenera.

## Trampas del entorno, agregadas en la ola 6

- **`orca orchestration send` exige `--subject`.** Sin él falla, y si parseás mal el JSON de
  salida parece que el mensaje llegó cuando el agente quedó esperando en el prompt vacío.
- **Mezclá `main` en el worktree *después* del último commit de briefs**, no antes. Si no,
  un `git diff main..HEAD` muestra el brief viejo y parece que el agente tocó archivos
  ajenos.
- **`gemini` no tiene CLI instalado** en esta máquina; E3 se hizo por Antigravity. Y **Grok
  agotó su cuota**. Verificá disponibilidad antes de prometer un reparto.
- **El backend monta todo bajo `/api/v1`.** Un `curl` a `/auth/login` devuelve 403 sin
  cuerpo, que no se parece a "ruta equivocada".

## Pendientes anotados

- `docs/pendientes-tecnicos.md` — el poller de emisión reintenta sin tope y no avisa a
  nadie; `intentos` se incrementa y nunca se lee. Con el plazo legal de 7 días corriendo,
  un resumen trabado son boletas que la tienda cree informadas y no lo están. **Va en E7.**
- `docs/pendientes-ui.md` — los puntos 1 y 2 se resolvieron en E5. Queda el **3: el
  dashboard de Inicio**, que ya se puede plantear porque E4 y E5 están mezclados. El dato
  que más vale mostrar ahí es justo el del pendiente técnico: "hay un comprobante sin
  enviar a SUNAT".

## Dónde está cada cosa

- `contrato/` — fuente de verdad. **Solo el arquitecto lo toca.**
- `docs/entregables.md` — los briefs tal como se enviaron, y las olas.
- `docs/agentes/evaluacion.md` — la comparación de agentes entregable por entregable.
  Es el segundo objetivo del proyecto, no un anexo.
- `docs/agentes/reportes-finales.md` — lo que dijo cada agente al cerrar, rescatado antes
  de borrar su sesión. Es la evidencia que `evaluacion.md` contrasta.
- `docs/investigacion/sunat-emision.md` — la investigación de E3, con fuentes.
- `skills/` — el método extraído (`orquestar-oleada`, `auditar-entrega-agente`). Dos
  secciones están marcadas como pendientes de pulir; las armaría otro agente.

## Trampas del entorno (cuestan una ronda cada una si se olvidan)

- **`JAVA_HOME`**: el del sistema ya apunta a `C:/Program Files/Java/jdk-21.0.13.1`, pero
  los procesos hijos de Orca pueden heredar el JDK 11 viejo. Si aparece
  `UnsupportedClassVersionError ... class file version 61.0`, es esto. Verificar con
  `java -version` antes de compilar, no asumir.
- **Docker**: los tests de integración usan Testcontainers y se **omiten en silencio**
  si Docker Desktop está apagado. Un `BUILD SUCCESS` con tests omitidos no es un
  entregable verificado: mirar siempre el número de `Skipped`. Testcontainers 2.0.5
  funciona bien con Docker 29, ya se comprobó.
- **`mvn` no está en el PATH.** Hay que usar `backend\mvnw.cmd`. El `JAVA_HOME` del sistema
  ya apunta al 21, así que el wrapper sale andando.
- **`Set-Content -Encoding utf8` de PowerShell le mete BOM a los `.java`** y la compilación
  revienta con un error que no menciona la codificación. Para editar fuentes desde la consola,
  Python o las herramientas de edición, nunca `Set-Content`.
- **`git checkout -- <archivo>` se lleva puesto el trabajo sin commitear**, y en un archivo que
  acabás de escribir entero eso es todo. Pasó en E23. Commitear antes de romper nada a
  propósito.
- **`flutter test` en `app/`**: si pide Developer Mode, correr `flutter pub get` primero.
  Lo necesita drift para los symlinks en Windows.
- **CLI de Copilot**: rechaza prompts multilínea. Dejar el brief en un archivo fuera del
  repo y pasarle un prompt de una línea que lo apunte.
- **Sesiones de agente que se mueren solas**: pasó en E6 a mitad del trabajo. Los archivos
  quedan en el worktree, así que no se pierde nada, pero conviene **exigir commits
  tempranos en el brief**, no solo al final.

## Cómo se cierra un entregable

Rescatar → cerrar → borrar, en ese orden (está en `skills/orquestar-oleada`):

```bash
# 1. el reporte final del agente va a docs/agentes/reportes-finales.md
# 2. comprobar que el worktree esté limpio
# 3. cerrar y borrar
orca terminal close --worktree "name:<wt>" --all
orca worktree rm --worktree "name:<wt>"
```

Nunca por temporizador: la verificación incluye romper el arreglo del agente dentro de su
worktree para ver si sus tests son reales, y eso necesita el worktree vivo.

## Decisión tomada: el redondeo de importes (2026-12-18)

**Manda el total del backend, no el de OpenUBL.**

El backend redondea cada línea y después suma (`12.71 + 322.03 = 334.74`). OpenUBL suma las
líneas en precisión completa y redondea al final (`334.745… → 334.75`). Un centavo de
diferencia, y la validación frena la emisión antes de mandarle a SUNAT un XML que no cuadra
con el comprobante.

Rodrigo decidió **334.74**: se fuerza a OpenUBL a respetar el total del backend.

El motivo es que el comprobante impreso ya está en la mano del cliente. El XML tiene que
coincidir con ese papel, y las líneas tienen que sumar exactamente el total declarado. Lo que
se adapta es la librería, no el comprobante.

Quien implemente esto: el redondeo por línea es el correcto y no se toca. Lo que hay que
cambiar es cómo se arma el XML para que lleve los importes ya redondeados del backend.

**Hecho en E22 (PR #26, 2026-12-18).** El centavo salía de `iscBaseImponible`, que OpenUBL
calculaba como cantidad × precio sin redondear. Ahora cada línea lleva los importes del
backend. F001-6 está `ACEPTADA` en el beta con CDR firmado por SUNAT y sin observaciones:
las seis facturas y las cinco boletas del beta están aceptadas. Detalle en
`docs/entregables.md`, sección E22.

## El usuario SOL (18/12/2026)

La clave SOL sirve para **mandar**; el certificado, para **firmar**. Son dos cosas distintas y
ambas hacen falta en SEE-Del Contribuyente.

El adaptador manda **RUC + usuario pegados en un solo campo**
(`SunatDirectoAdapter.java:39`: `username(ruc + usuario)`), así que en `SUNAT_SOL_USUARIO` va
**solo el usuario**, sin el RUC adelante.

Rodrigo creó un **usuario secundario** (nunca el principal: el principal declara impuestos y
puede dar de baja el RUC) con estos permisos, de la rama **SEE-Del Contribuyente** — no la de
SEE-SOL, que es para emitir desde el portal y no sirve para el web service:

- **Servicio de Envío de Documentos Electrónicos por Servicio Web** — `SEND_BILL` y
  `SEND_SUMMARY`. **Sin** la variante que agrega "Registro y Mantenimiento de Correo y
  Certificados Digitales": esa deja cambiar el certificado de firma, y una credencial que vive
  en un `.env` de un servidor expuesto no tiene por qué poder reemplazar la identidad con la
  que firma la tienda.
- **Consultar Envío de Comprobante de Pago Electrónicos** — `GET_STATUS_CDR`. Es lo que evita
  duplicar comprobantes tras un timeout (error 1033).
- **Consultar Envío de Resumen de Boletas de Venta Electrónica** — `GET_STATUS` del ticket del
  resumen. Sin esto las boletas quedan "enviadas" sin saber si SUNAT las aceptó.
- **Consultar Envío de Comunicación de Bajas** — todavía no lo usa nadie; marcado para cuando se
  cierre la baja.
- **Consultar Disponibilidad del Servidor** — diagnóstico, no lo llama nadie. Sirve para
  distinguir "SUNAT caída" de "credencial mal".

### Dos trampas de esto
- **El beta NO valida credenciales reales.** Solo acepta `MODDATOS/MODDATOS`. Que FACTUSER
  funcione solo se comprueba contra producción. Forma segura de hacerlo sin emitir nada:
  llamar al servicio de **consulta** preguntando por un comprobante que no existe — si la
  credencial está mal vuelve un fault de autenticación, si está bien vuelve "no existe".
  **Sin hacer todavía.**
- **Regenerar la clave SOL anula los usuarios secundarios.** El día que eso pase, la emisión se
  corta hasta recrear el usuario y actualizar el `.env`.

## Dónde se ven los comprobantes, que no es donde se veían antes

Lo que la tienda emite hoy desde el portal se sigue viendo en SOL. Lo que emita la app **no
aparece en esa misma lista**: son dos consultas separadas. La página oficial
(`orientacion.sunat.gob.pe/06-servicio-web-de-consultas`) es explícita: "Las facturas y notas
emitidas a través de portal se consultan en SOL", y la consulta del sistema del contribuyente
es otra, la del servicio web que ya llama nuestro backend.

Tres consecuencias: (1) el mes que cruce los dos sistemas hay que mirar las dos listas;
(2) las series distinguen el origen de un vistazo (`E001`/`EB01` del portal, `F001`/`B001` de la
app, `FN01`/`BN01` las notas); (3) **la lista de verdad pasa a ser la app**, y la prueba de que
un comprobante fue aceptado es el **CDR firmado**, que ya se guarda. El portal deja de ser el
libro mayor. La ruta de menú exacta en SOL no está confirmada en fuente oficial.

## El certificado de firma (18/12/2026)

La tienda ya tiene su **Certificado Digital Tributario**, el que SUNAT entrega **gratis** a
las MYPE por convenio con RENIEC (R.S. 038-2020/SUNAT). Se pide desde la propia clave SOL:
*Empresas → Comprobantes de Pago → Certificado Digital Tributario*.

No se compra a un proveedor privado. Y es distinto de la clave SOL: la clave sirve para
**mandar**, el certificado para **firmar**. Por eso nunca hizo falta mientras emitían por el
portal (SEE-SOL), donde firma SUNAT; en SEE-Del Contribuyente, que es lo nuestro, firma el
emisor. La condición SEXTO de sus términos autoriza justamente ese uso.

**Vence el 17/12/2029** (emitido el 18/12/2026; verificado con `keytool`, el certificado
dice `until: Mon Dec 17 18:41:25 PET 2029`). El día que vence, la emisión se corta en
seco. No hay aviso automático: si nadie lo renueva, la tienda deja de poder facturar.

El archivo vive en `despliegue/certificados/certificado.p12`, fuera de git. Su clave la manda
SUNAT al Buzón SOL y va en `SUNAT_CERTIFICADO_CLAVE` del `.env`, nunca en el repo.

### Lo que falta para emitir de verdad
1. **Borrar las ventas de prueba de la base.** Son once. Si se activa producción con ellas
   adentro, el poller las emite como comprobantes fiscales reales. Eso no se deshace solo.
2. La clave del certificado, del Buzón SOL.
3. ~~Un usuario SOL **con permiso de consulta**.~~ **Hecho el 18/12.** Rodrigo creó un usuario
   secundario y lo cargó en el `.env`. Ver "El usuario SOL" abajo.
4. ~~Notas de crédito.~~ **Hechas en E23** (backend; falta la impresa y la pantalla).

El `.env` ya tiene el bloque `#PROD` escrito y comentado, con estos pasos en orden.
