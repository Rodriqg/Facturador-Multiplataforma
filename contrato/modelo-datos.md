# Modelo de datos y reglas de negocio — v0.4.0

> Fuente de verdad compartida por `backend/` y `app/`. Solo el `arquitecto` (Claude) la modifica.
> Las reglas marcadas **[E3]** quedaron confirmadas por la investigación de normativa SUNAT
> (entregable E3, `docs/investigacion/sunat-emision.md`, con muestra de fuentes verificada).

## Convenciones

| Tema | Regla |
|---|---|
| IDs | `UUID` v4, **generados por quien crea el registro** (la app los genera para poder trabajar sin señal). |
| JSON | `snake_case`. |
| Dinero | **string decimal con 2 decimales** (`"118.00"`). Nunca `float`/`double`. Moneda única: `PEN`. |
| Cantidades | string decimal hasta 4 decimales (`"2.5"`, `"12.9167"`). |
| Fechas | ISO-8601. `fecha_emision` es `date`; marcas de tiempo son `date-time` con zona (`-05:00`). |
| Idempotencia | `POST` con un `id` que ya existe y el mismo contenido → `200` con el registro existente (no duplica). Mismo `id` con contenido distinto → `409`. |
| Borrado | No se borra nada fiscal. Clientes y productos se **desactivan** (`activo=false`). |

## Entidades

### `emisor` (una sola fila: la tienda)
`ruc`, `razon_social`, `nombre_comercial`, `direccion`, `ubigeo`, `igv_porcentaje` (`"18.00"`),
`cuenta_detraccion` (string?), `redondeo_paso` (money, p. ej. `"1.00"`).
Los datos reales de la tienda van en variables de entorno / semilla local, **no en el repo**.

### `serie`
| campo | tipo | nota |
|---|---|---|
| `id` | uuid | |
| `tipo_comprobante` | enum `BOLETA`(03) \| `FACTURA`(01) \| `NOTA_CREDITO_BOLETA`(07) \| `NOTA_CREDITO_FACTURA`(07) | código SUNAT catálogo 01 entre paréntesis. Las dos notas comparten el código `07`: lo que las separa es la serie, no el tipo SUNAT |
| `serie` | string(4) | `B001`, `F001`, `BN01`, `FN01`. El portal SOL usa sus propias series (`EB01`, `E001`); el sistema nuevo usa series aparte y ambas conviven, cada una con su correlativo desde 1 **[E3: confirmado]** |
| `ultimo_correlativo` | int | se incrementa **solo en el servidor**, dentro de una transacción con bloqueo |

### `cliente`
| campo | tipo | nota |
|---|---|---|
| `id` | uuid | |
| `tipo_documento` | enum `DNI`(1) \| `RUC`(6) \| `CE`(4) \| `SIN_DOCUMENTO`(0) | catálogo 06 |
| `numero_documento` | string? | `null` solo para `SIN_DOCUMENTO`. DNI 8 dígitos, RUC 11 dígitos (con dígito verificador), CE hasta 12. Único por `tipo_documento`. |
| `nombre` | string(200) | nombre o razón social |
| `direccion` | string(250)? | opcional; con RUC se autocompleta de la consulta |
| `frecuente` | bool | cliente recurrente: el precio sugerido se redondea **hacia abajo**; nuevo: **hacia arriba** |
| `telefono` | string(15)? | para enviar el PDF por WhatsApp |
| `correo` | string(100)? | |
| `activo` | bool | |
| `creado_en`, `actualizado_en` | date-time | |

Boleta sin documento: `tipo_documento = SIN_DOCUMENTO` con un nombre libre (p. ej. "COLEGIO X").
Solo para BOLETA y solo si `total <= "700.00"` **[E3: confirmado]**. Desde `"700.01"` SUNAT exige
apellidos y nombres más tipo y número de documento (R.S. 007-99/SUNAT art. 8 num. 3.10, texto vigente
según R.S. 303-2018 y 114-2019): la app debe pedir `DNI`, `RUC` o `CE`. El tope de la tienda (S/ 500)
era interno y más conservador que la norma.
El umbral de **S/ 2,000.00** es otra cosa: es **bancarización** (D. Leg. 1529, vigente desde 01/04/2022),
no un tope de boleta. Una boleta puede pasar de S/ 2,000 si identifica al cliente y el pago va por medio
bancario; la app solo avisa, no bloquea.

### `producto`
| campo | tipo | nota |
|---|---|---|
| `id` | uuid | |
| `codigo` | string(30)? | interno, opcional |
| `nombre` | string(150) | |
| `tipo_precio` | enum `POR_UNIDAD` \| `POR_PIE2` | **cómo se calcula el precio**, no lo que sale en el comprobante. `POR_PIE2`: vidrios y espejos que se cortan a medida |
| `precio_con_igv` | money | `POR_UNIDAD`: precio de una unidad. `POR_PIE2`: **precio del pie² actual** (cambia según a cuánto se compró el cajón) |
| `unidad_sunat` | enum `UNIDAD`(NIU) \| `METRO`(MTR) \| `SERVICIO`(ZZ) | lo que sale en el comprobante; por defecto `UNIDAD`, que es lo que usa la tienda **[E3: códigos confirmados en el catálogo 03]** |
| `afectacion_igv` | enum `GRAVADO`(10) | v0 solo gravado |
| `activo` | bool | |
| `creado_en`, `actualizado_en` | date-time | la app sincroniza por `actualizado_en` |

Cada cambio de `precio_con_igv` se guarda en `producto_precio_historial` (`producto_id`, `precio_con_igv`, `vigente_desde`), para saber a cuánto se vendía antes.

### `venta`
Una venta es una **cotización** (sin valor fiscal), un **comprobante** (boleta/factura) o una
**nota de crédito** que modifica a uno de esos comprobantes. Las tres viven en la misma tabla
porque comparten ítems, numeración, cola de envío y máquina de estados; ver
"Notas de crédito" más abajo para por qué no es una tabla aparte.

| campo | tipo | nota |
|---|---|---|
| `id` | uuid | generado por la app |
| `tipo` | enum `COTIZACION` \| `BOLETA` \| `FACTURA` \| `NOTA_CREDITO_BOLETA` \| `NOTA_CREDITO_FACTURA` | |
| `serie`, `correlativo` | string?, int? | `null` hasta que el servidor numera. Cotizaciones: serie `C001`, no fiscal. Notas: `BN01` / `FN01`. |
| `documento_modificado_id` | uuid? | **obligatorio y solo** en los dos tipos `NOTA_CREDITO_*`; `null` en el resto. Apunta a la `venta` que la nota corrige |
| `motivo_codigo` | enum? | **obligatorio y solo** en los `NOTA_CREDITO_*`. Catálogo 09, ver abajo |
| `motivo_descripcion` | string(250)? | **obligatorio y solo** en los `NOTA_CREDITO_*`. Campo 10 del Anexo N.º 3: texto libre, no puede ir vacío |
| `cliente_id` | uuid | FACTURA exige cliente con `RUC` |
| `fecha_emision` | date | la del servidor al numerar; de ella cuelgan los plazos de envío **[E3: confirmado]** |
| `forma_pago` | enum `CONTADO` \| `CREDITO` | `CREDITO` exige `cuotas` |
| `items` | lista ≥ 1 | ver `venta_item` |
| `cuotas` | lista | solo `CREDITO` (raro: cuando la orden de compra lo pide). Suma = `total`. La app propone N cuotas iguales (el último ajusta los céntimos) |
| `usar_direccion` | enum `CLIENTE` \| `EMISOR` | qué dirección se imprime (como la opción del portal). Si el cliente no tiene dirección → `EMISOR` |
| `op_gravada`, `igv`, `total` | money | **los calcula el servidor**; la app muestra una vista previa con la misma regla |
| `estado` | enum | ver máquina de estados |
| `observacion` | string(250)? | texto libre; en FACTURA el servidor agrega `CTA. DETRACC: <cuenta_detraccion>` si está configurada |
| `sunat` | objeto? | `{codigo, mensaje, hash, enviado_en}` |
| `origen_cotizacion_id` | uuid? | si nació de una cotización |
| `creado_en`, `actualizado_en` | date-time | |

### `venta_item`
| campo | tipo | nota |
|---|---|---|
| `producto_id` | uuid? | `null` = ítem libre |
| `descripcion` | string(250) | se copia del producto y se puede editar (p. ej. "Vidrio templado 6mm 60×90") |
| `unidad_sunat` | enum | por defecto `UNIDAD` |
| `ancho_cm`, `alto_cm` | decimal?, decimal? | medidas del corte (solo productos `POR_PIE2`). Sirven para el **precio sugerido** y para la descripción ("ESPEJO 2MM 30 X 50"); **no** cambian la unidad del comprobante |
| `cantidad` | qty | número de piezas/unidades |
| `modo_precio` | enum `UNITARIO` \| `TOTAL` | `TOTAL`: el usuario escribe el importe y se deriva el precio unitario |
| `precio_unitario_con_igv` | money(6 decimales internos) | |
| `importe_con_igv`, `valor_venta`, `igv` | money | calculados |
| `valor_unitario` | decimal(10) | sin IGV, **hasta 10 decimales** (como la boleta real: `93.22033`); nunca se redondea a 2 |

### `cuota`
`numero` (1..n), `monto`, `fecha_vencimiento`, `pagada_en?` (cobranza interna, no SUNAT).

### `usuario`
`id`, `nombre`, `usuario`, `password_hash` (bcrypt), `rol` `ADMIN | VENDEDOR`, `activo`.

## Reglas de cálculo (idénticas en servidor y app)

Redondeo: `HALF_UP`. `IGV = igv_porcentaje / 100` (0.18).

1. **Precio sugerido** (solo `POR_PIE2` con medidas; lo calcula la app y el usuario puede cambiarlo):
   `pie2 = round4(ancho_cm × alto_cm / 900)` → `bruto = pie2 × precio_pie2` →
   redondeo al `redondeo_paso` del emisor, **hacia abajo si el cliente es frecuente, hacia arriba si es nuevo**.
   **El divisor es 900, no 929.0304.** Es la convención del rubro: la tienda calcula
   `(ancho_cm × alto_cm) / 900 = pies` y lo multiplica por el precio del pie de ese vidrio
   (confirmado por el emisor, 2026-12-12). El pie² exacto son 929.0304 cm², así que /900 cobra
   ~3.2% de más: esa diferencia **es la merma del corte** y está incluida a propósito.
   No hay mínimo por corte aparte.
2. **Modo `UNITARIO`**: `importe_con_igv = round2(cantidad × precio_unitario_con_igv)`.
3. **Modo `TOTAL`**: el usuario da `importe_con_igv`; `precio_unitario_con_igv = round6(importe / cantidad)`.
4. Por ítem: `valor_venta = round2(importe_con_igv / (1 + IGV))`; `igv = importe_con_igv − valor_venta`;
   `valor_unitario = round10(precio_unitario_con_igv / (1 + IGV))`.
   **Siempre se parte del precio CON IGV.** Partir del valor unitario sin IGV redondeado a 2 decimales
   (lo que obliga el portal) descuadra el total: la factura real de 1,760.00 salió por 1,760.04.
5. Totales: `total = Σ importe_con_igv`; `op_gravada = Σ valor_venta`; `igv = Σ igv_item`.

Casos de prueba obligatorios (ambos lados deben dar lo mismo):

| caso | entrada | esperado |
|---|---|---|
| unitario simple | 3 × `"10.00"` | importe `30.00`, valor `25.42`, igv `4.58` |
| pie² del corte | espejo 30×50 cm | `pie2 = 1.6667` (= 1500/900) |
| pie² del corte (real) | vidrio bronce 4mm 13×50 cm | `pie2 = 0.7222` (= 650/900); con precio de pie `"30.00"` → `bruto = 21.6660` (se multiplica el pie² **ya redondeado**) |
| total | cantidad `3`, importe `"100.00"` | p.u. `33.333333`, valor `84.75`, igv `15.25` |
| **boleta real** | 1 × `"110.00"` + 1 × `"13.00"` | op_gravada `104.24`, igv `18.76`, total `123.00` (igual a lo que emitió SUNAT) |
| **factura real** | 4 × `"155.00"` + 6 × `"190.00"` | op_gravada `1491.52`, igv `268.48`, total `1760.00` (el portal dio `1760.04` por redondear el valor unitario) |

## Máquina de estados de `venta`

```
COTIZACION ──convertir──► (nueva venta BOLETA/FACTURA)

PENDIENTE ──numerar──► NUMERADA ──enviar──► ENVIADA ─┬─► ACEPTADA ──baja──► ANULADA
   ▲  (creada en la app,                               ├─► OBSERVADA (aceptada con observaciones)
   │   aún sin número)                                 └─► RECHAZADA (no vale; se corrige con una nueva)
   └─ la app la crea online u offline
```

- Numerar y encolar el envío pasa en la misma transacción. El envío lo hace un proceso en segundo plano con reintentos; la venta **nunca** se bloquea esperando a SUNAT.
- `RECHAZADA` consume el número (SUNAT lo registra) **[E3: confirmado]**. El comprobante rechazado no tiene
  validez tributaria y se reemplaza con uno nuevo, pero el correlativo no se reutiliza.
- **Timeout no es rechazo.** Si SUNAT no responde, el worker **no** marca `RECHAZADA`: consulta el CDR
  (`getStatusCdr` o el equivalente del proveedor) antes de reintentar, para no duplicar comprobantes
  ni chocar con el error 1033 "comprobante ya informado" **[E3]**.
- **Plazos de envío [E3]:** factura y notas vinculadas, hasta **3 días calendario** contados desde el día
  siguiente a `fecha_emision` (R.S. 000003-2023/SUNAT). Boleta por resumen diario, hasta el **7º día
  calendario** siguiente. Comunicación de baja, hasta **7 días calendario** desde el día siguiente al
  CDR aceptado: pasado ese plazo ya no se anula, se necesita **nota de crédito** (ver abajo).

## Notas de crédito (entran en v0 — decidido el 18/12/2026)

Estaban fuera de v0. **Se revierte esa decisión**: sin notas de crédito, un comprobante mal
emitido no tiene arreglo posible, y eso pasa en las primeras semanas de uso real. Tiene que
estar antes de la primera emisión de verdad, no después.

### Una nota de crédito no borra nada
Es un **comprobante nuevo**: serie y correlativo propios, XML propio, firma propia, CDR propio.
El documento que modifica sigue existiendo, su correlativo no se libera y se sigue listando.
La nota **revierte importes**; no hace desaparecer al original. El cliente la recibe, igual que
recibió la factura.

Lo que sí anula de verdad es la **comunicación de baja** (hasta 7 días del CDR, y solo si el
comprobante no se entregó). Son dos funciones distintas y la tienda necesita las dos; la baja
queda fuera de este entregable (`GeneradorXmlSunat.comunicacionBaja()` ya existe sin usar).

### Motivos (catálogo 09, Anexo N.º 8; R.S. 193-2020 agregó el 13)
Solo estos seis aplican a la tienda. El resto del catálogo llega a 13 y no se implementa.

| Código | Motivo | Alcance |
|--------|--------|---------|
| `01` | Anulación de la operación | total |
| `02` | Anulación por error en el RUC | total |
| `03` | Corrección por error en la descripción | total |
| `06` | Devolución total | total |
| `07` | Devolución por ítem | **parcial** |
| `09` | Disminución en el valor | **parcial** |

«Total» = la nota lleva todos los ítems del original con sus mismas cantidades e importes.
«Parcial» = lleva un subconjunto, o los mismos ítems por menos cantidad/importe.

**Ojo con el `09`:** la nota lleva la **diferencia**, no el importe nuevo. Si un ítem baja de
`"155.00"` a `"140.00"`, la nota va por `"15.00"`, no por `"140.00"`. Confundirlos le devuelve
al cliente casi diez veces lo que se le debe, y el XML igual valida: SUNAT no sabe cuánto
bajó el precio, solo ve un importe que no supera al original.

### Reglas
- **Serie según lo que modifica, no según lo que es.** `FN01` si modifica una FACTURA, `BN01` si
  modifica una BOLETA. SUNAT exige 4 alfanuméricos que **empiecen en `F` o en `B`** según el
  documento modificado (Anexo N.º 3, R.S. 114-2019); los otros tres son libres. Ambas van con
  tipo SUNAT `07`. Correlativo propio desde 1, por serie, numerado por el servidor igual que
  boletas y facturas.
- **Una nota modifica exactamente un comprobante.** La norma vigente permite varios; la
  **R.S. 000048-2026/SUNAT, en vigor el 1/1/2027** (postergada desde el 1/8/2026 por la
  R.S. 000143-2026), lo prohíbe. Se implementa ya con la regla nueva.
- **Varias notas sobre el mismo comprobante sí se permiten.** La restricción es la otra
  dirección.
- **El total de la nota nunca supera al del documento modificado**, ni la suma de todas las
  notas de ese documento. Se valida en el servidor antes de numerar.
- **Sobre qué se puede emitir.** Si modifica una FACTURA, la factura debe estar `ACEPTADA`
  (art. 22.1: exige CDR aceptada). Si modifica una BOLETA, basta con que esté numerada y
  enviada. **Nunca** sobre una cotización, sobre otra nota, ni sobre una venta `RECHAZADA`
  (esa se reemplaza con un comprobante nuevo, no se corrige).
- **Cliente.** El mismo del documento modificado, siempre. No se puede cambiar; para un RUC
  mal tipeado el camino es motivo `02` y una factura nueva.
- **Importes.** Rige la decisión de E22: los importes van **ya redondeados por línea** desde el
  backend, y la librería se adapta. Mismo `HALF_UP`, misma validación de que las líneas sumen
  el total declarado.
- **Plazo y camino de envío.** Nota sobre FACTURA: ejemplar individual, **3 días calendario**
  (art. 12.1.a). Nota sobre BOLETA: la norma admite **los dos caminos** — ejemplar individual, o
  información por resumen diario, **7 días calendario** (art. 14.2, que habla de la nota
  "cuyo ejemplar se remitió a la SUNAT **o** cuya información se remitió mediante un resumen
  diario"). Se implementa **individual para las dos** porque el camino individual hay que
  construirlo igual para las facturas; si el beta rechaza la nota de boleta individual, el
  fallback es meterla en el resumen (OpenUBL lo soporta: `Comprobante.comprobanteAfectado`).
  **Esto se decide con la respuesta del beta, no discutiendo la norma.**

### Casos de cálculo que deben existir como test
Sobre la factura real del contrato (4 × `"155.00"` + 6 × `"190.00"` = op_gravada `1491.52`,
igv `268.48`, total `1760.00`):

| caso | nota | resultado esperado |
|---|---|---|
| anulación total (`01`) | los 10 ítems completos | op_gravada `1491.52`, igv `268.48`, total `1760.00` |
| devolución por ítem (`07`) | 2 × `"190.00"` | op_gravada `322.03`, igv `57.97`, total `380.00` |
| disminución en el valor (`09`) | la **rebaja**: el precio de 4 ítems baja de `"155.00"` a `"140.00"`, así que la nota lleva 4 × `"15.00"` | op_gravada `50.85`, igv `9.15`, total `60.00` |
| tope | nota por `"1760.01"` | **rechazada por el servidor**, no se numera |
| encadenada | dos notas de `"1000.00"` sobre la misma factura | la segunda **rechazada**: `1000 + 1000 > 1760` |

## Fuera de v0 (decidido)
- **Detracción real (SPOT):** sigue fuera de v0. La tienda solo imprime la cuenta en la observación de las
  facturas y en v0 se mantiene así. **[E3]** aclara el terreno:
  - **La venta de vidrio y espejo no está sujeta al SPOT.** No figura en los anexos 1 ni 2 de la
    R.S. 183-2004/SUNAT (solo los desperdicios y desechos de vidrio, subpartida 7001.00.10.00).
    Para una venta pura de bienes, imprimir la cuenta en `observacion` no causa problema: es solo
    el dato de la cuenta de detracciones del BN, no un marcado formal.
  - **La detracción nunca aplica a una boleta.** El SPOT exceptúa las operaciones con comprobante que
    no sustenta crédito fiscal, y la boleta no lo sustenta. En boleta no va la leyenda ni la cuenta.
  - **El riesgo real está en la instalación facturada.** Un servicio del anexo 3 con importe total
    **mayor a S/ 700.00** sí está sujeto: 12% en "demás servicios gravados" (num. 10) y en mantenimiento
    o reparación (num. 3), 4% en contratos de construcción (num. 9), 10% en fabricación por encargo (num. 7).
    Ahí `CTA. DETRACC:` en la observación **no** reemplaza el marcado formal (tipo de operación `1001` y
    leyenda `2006` en el XML); emitirla sin marcar es infracción del art. 174 num. 2 del Código Tributario.
  - Para v1, si se factura instalación: agregar a `venta` los campos `sujeta_detraccion`,
    `codigo_detraccion` (catálogo 54), `porcentaje_detraccion` y `monto_detraccion`.
- **Bien vs. servicio:** todo se emite como bien, aunque haya instalación, que es como trabaja la tienda hoy.
  **[E3: hay riesgo acotado]** Si la instalación es accesoria a la venta del vidrio, va bien como bien
  (art. 14 de la Ley del IGV: lo accesorio sigue al bien principal). El riesgo aparece cuando lo que
  predomina es el servicio —instalación de mamparas fijas, obra, reparación, o corte con insumos del
  cliente— y la factura pasa de S/ 700 (Informes SUNAT 029-2014, 151-2006 y 188-2009). Caso que se
  repita: facturar el servicio aparte.
- Unidades distintas de `UNIDAD` en el comprobante: opcionales, no se usan hoy.

---

## Cambios de v0.3.2 (2026-12-13)

- **`RespuestaSunat.estado`** documentado en `openapi.yaml`. E7a lo agregó a la respuesta de
  `GET /ventas/{id}` y lo anotó en su PR sin tocar el contrato, como corresponde; el
  arquitecto lo documenta acá.
  Valores: `POR_ENVIAR`, `ENVIADO`, `CONSULTANDO`, `ACEPTADA`, `RECHAZADA`,
  **`REQUIERE_ATENCION`**, o `null` si todavía no se intentó enviar.
  Para una factura sale de `emision_documento`; para una boleta, del `resumen_diario` que
  la contiene.
- **`REQUIERE_ATENCION` es terminal.** Se llega ahí de dos formas: el poller agotó sus 8
  intentos, o SUNAT devolvió una excepción del rango `1000-1999`, que no se arregla
  reconsultando sino corrigiendo el XML. Mientras un comprobante esté en ese estado **no
  está informado a SUNAT**, y el plazo legal sigue corriendo: 3 días calendario para la
  factura, 7º día para la boleta por resumen diario. Es el estado que la app muestra y el
  que tiene que saltar a la vista en el dashboard de Inicio.
