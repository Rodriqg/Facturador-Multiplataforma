# Modelo de datos y reglas de negocio — v0.3.2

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
| `tipo_comprobante` | enum `BOLETA`(03) \| `FACTURA`(01) | código SUNAT catálogo 01 entre paréntesis |
| `serie` | string(4) | `B001`, `F001`. El portal SOL usa sus propias series (`EB01`, `E001`); el sistema nuevo usa series aparte y ambas conviven, cada una con su correlativo desde 1 **[E3: confirmado]** |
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
Una venta es una **cotización** (sin valor fiscal) o un **comprobante** (boleta/factura).

| campo | tipo | nota |
|---|---|---|
| `id` | uuid | generado por la app |
| `tipo` | enum `COTIZACION` \| `BOLETA` \| `FACTURA` | |
| `serie`, `correlativo` | string?, int? | `null` hasta que el servidor numera. Cotizaciones: serie `C001`, no fiscal. |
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
  CDR aceptado: pasado ese plazo ya no se anula, se necesita **nota de crédito** (fuera de v0).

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
