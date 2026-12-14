# Pendientes técnicos

Hallazgos de revisión que no bloquearon el merge pero tienen que resolverse.
Distinto de `pendientes-ui.md`, que son observaciones de usar la app.

## De la revisión de E6 (2026-12-13)

### 1. El poller de emisión no se rinde nunca y no avisa a nadie — **resuelto en E7a** (`c7530f0`)

`ResumenTicketWorker` y `ResumenDiarioRepository` reintentan sin tope:

- `reclamarVencidos()` toma todo lo que esté en `POR_ENVIAR`, `ENVIADO` o `CONSULTANDO`
  con `siguiente_consulta` vencida.
- `reintentar()` reprograma a +5 minutos; `resultado()` con un código no final, a +1 minuto.
- La columna `intentos` se incrementa en **todos** los caminos y **no se lee en ninguno**
  (verificado con `grep`: solo aparece como `intentos+1`).

Entonces un resumen que nunca llega a `ACEPTADA` o `RECHAZADA` consulta para siempre,
cada 1–5 minutos, sin tope, sin espera creciente y sin que nadie se entere.

**Por qué importa más de lo que parece:** el plazo legal es el **7º día calendario**. Un
resumen trabado significa boletas que la tienda cree informadas y no lo están, y hoy no
hay nada que lo saque a la superficie. El riesgo no es técnico, es fiscal.

**Caso concreto que lo dispara:** `estado()` mapea a `RECHAZADA` solo los códigos
`2000–3999`. El rango `0100–1999` de SUNAT (excepciones, no rechazos) cae en el `else` y
vuelve a `ENVIADO`, así que se reconsulta indefinidamente.

**Arreglo:** leer `intentos`; después de N intentos pasar a un estado terminal de
atención (`REQUIERE_ATENCION` o similar), con espera creciente en el camino, y que ese
estado sea visible — en el dashboard de Inicio es justo el dato que más vale
(ver `pendientes-ui.md`, punto 3).

**No es culpa del agente:** el brief de E6 pidió "que reintente, no que pierda boletas" y
eso es exactamente lo que hizo. El tope y el aviso no estaban pedidos. Es un hueco del
brief, no del entregable.

**Arreglo (hecho).** Tope de **8 intentos**, espera exponencial de 1 a 32 minutos, y estado
terminal **`REQUIERE_ATENCION`** que deja de consultarse (`siguiente_consulta = null`).
Migración `V4` con el `CHECK` nuevo y un índice parcial para encontrarlos. Los códigos
`1000-1999` ya no caen en el `else`: van directo a atención, porque son excepciones que se
arreglan corrigiendo el XML, no reconsultando. El estado se expone en `GET /ventas/{id}`
(contrato v0.3.2) y la app lo muestra.

**Queda vivo lo que depende de esto:** que ese estado salte a la vista sin que haya que
entrar a cada venta. Eso es el punto 3 de `pendientes-ui.md`, el dashboard de Inicio.

---

### 2. Un documento mal tipeado no se puede corregir — **abierto**

Lo levantó E8a en "Dudas sobre el contrato", y es cierto: `ClienteCambios` acepta `nombre`,
`direccion`, `telefono`, `correo`, `frecuente` y `activo`, pero **no** `tipo_documento` ni
`numero_documento`. Si alguien carga un RUC con un dígito cambiado, por contrato no hay
forma de arreglarlo: hay que crear otro cliente y dejar el equivocado desactivado.

En una tienda real eso pasa seguido, y deja la base sucia.

**No es un olvido del contrato**, es una decisión implícita: el número de documento es la
identidad del cliente y cambiarlo puede chocar con otro que ya existe — por eso el `409`
está declarado en el `PATCH`.

**Propuesta para cuando se toque:** permitir cambiar `tipo_documento` y `numero_documento`
**solo si el cliente no tiene ventas emitidas**; con una venta emitida, el documento ya
viajó a SUNAT y corregirlo acá no arregla nada allá. Requiere trabajo de backend, así que
va a un entregable propio, no a un parche.

---

### 3. Sacar la IP local del `network_security_config` antes de publicar — **abierto**

`app/android/app/src/main/res/xml/network_security_config.xml` permite HTTP en claro hacia
`192.168.0.203`, la PC de desarrollo. Está en `src/main/` y no en `src/debug/` por una
razón técnica: **`--dart-define` no se aplica al kernel de una build de `--debug`**, así que
la prueba desde el celular se hace con `--release`, que sí lo toma, y release no incluye
`src/debug/`.

**No es un agujero hacia Internet:** una IP privada no es alcanzable desde fuera de la red
local, y la excepción es por host, no global — `base-config` sigue en
`cleartextTrafficPermitted="false"`.

Igual hay que sacarla antes de publicar en Play, por dos motivos: ya no va a servir de nada,
y deja en el APK una pista de la red de desarrollo.

**Cuando exista la VPS con HTTPS**, el bloque `<domain-config>` entero se borra y la app
queda con cifrado obligatorio contra todo.
