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

---

### 4. La venta a CRÉDITO nunca pudo funcionar — **parcheado, falta la pantalla**

Encontrado probando desde el celular, con el backend real. El botón "Confirmar y guardar"
no hacía nada visible. El log del dispositivo dio la causa exacta:

```
Unhandled Exception: El crédito requiere cuotas
  #0  RepositorioHttp.intentarSincronizar  (repositorio_http.dart:288)
  #1  RepositorioHttp.guardarVentaOffline  (repositorio_http.dart:271)
  #2  _NuevaVentaPageState._confirmar      (nueva_venta_page.dart:122)
```

Son **dos fallas encadenadas**, y conviene no confundirlas:

**a) La app nunca junta cuotas.** `VentaNueva.toJson()` manda `'cuotas': const []`,
hardcodeado, y no existe ninguna interfaz para cargarlas: `grep -rn cuota app/lib/features/`
no devuelve una sola línea. El contrato lo pide desde siempre (`modelo-datos.md`,
`forma_pago`): *"`CREDITO` exige `cuotas`. Suma = `total`. La app propone N cuotas iguales
(el último ajusta los céntimos)"*.

**b) El error no llegaba a la pantalla.** `_confirmar` no tenía `try/catch`, así que la
excepción se perdía: ni mensaje, ni navegación. Desde afuera el botón estaba muerto.

**Lo que se arregló ya:** (b), que es lo que dejaba a ciegas, más un aviso explícito cuando
la forma de pago es CRÉDITO, en vez de mandar una venta que el servidor va a rechazar.

**Lo que falta:** la pantalla de cuotas. Con el contrato ya escrito es un entregable chico:
N cuotas iguales, la última ajusta los céntimos, la suma tiene que dar el total.

**De quién fue:** de nadie y del brief. E5 armó "nueva venta" sin cuotas y E8a mandó
fielmente la lista vacía que encontró. Ninguno de los dos mintió ni se salió de su alcance.
El hueco estaba **entre** los dos briefs, igual que el tope del poller en la ola 4. Y se
encontró de la única forma que se podía: usando la app contra un backend real.

---

### 5. Los errores de validación salen en la pantalla equivocada — **abierto**

Al crear un cliente con documento inválido o sin nombre, el mensaje aparece **detrás del
formulario**, en la lista. El formulario es un `showModalBottomSheet`, pero el aviso usa el
`ScaffoldMessenger` de la página:

```dart
// app/lib/features/clientes/clientes_page.dart:216
ScaffoldMessenger.of(context).showSnackBar(   // context de la lista, no del formulario
```

El arreglo correcto no es cambiar el contexto sino **poner el error dentro del campo**
(`errorText` / `Form` con validadores), que es donde la persona lo busca. Mismo criterio
para el formulario de productos.

Reportado por el dueño probando en el celular, y vale anotar por qué importa: un error que
no se ve se confunde con "la app no responde".

---

### 6. Una venta rechazada bloquea la cola entera — **abierto, el más grave**

Encontrado por el dueño: con forma de pago **Contado** la app igual decía
*"No se pudo registrar la venta: El crédito requiere cuotas"*.

La causa no es la venta nueva: es la **vieja**. `intentarSincronizar` recorre la cola local
en orden y, ante un rechazo que no sea 401 ni falta de red, **lanza y corta el lote**:

```dart
for (final pendiente in await db.leerPendientes()) {
  try { await _dio.post('ventas', ...); }
  on DioException catch (error) {
    if (_sinConexion(error)) return;
    if (error.response?.statusCode == 401) return;
    throw _errorApi(error);        // mata el lote entero
  }
}
```

Una venta que el servidor **nunca** va a aceptar (un 4xx de regla de negocio, no un problema
de red) queda al frente de la cola para siempre y tapa todas las que vienen detrás. El
usuario ve el error de la venta vieja mientras cree que es de la nueva.

En el mostrador: una venta mal cargada frena en silencio todo lo que se emita después.

**Lo que hay que distinguir**, y hoy no se distingue:

| respuesta | qué significa | qué hacer |
|---|---|---|
| sin red / timeout | reintentable | `return`, se reintenta después — **ya está bien** |
| 401 | falta sesión | `return`, pedir login — **ya está bien** |
| 4xx de regla (422, 400) | **nunca** va a entrar así | marcar esa venta como `RECHAZADA`, avisar cuál, y **seguir con el resto de la cola** |
| 5xx | del servidor | reintentable, con tope |

Es el mismo error de diseño que el poller del resumen diario en la ola 4: **no distinguir
"todavía no" de "nunca"**. Allá era un reintento infinito; acá es un bloqueo infinito.
