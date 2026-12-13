# Modelo de datos y reglas de negocio — v0.2

> Fuente de verdad compartida por `backend/` y `app/`. Solo el `arquitecto` (Claude) la modifica.
> Las reglas marcadas **[E3]** se confirman con la investigación de normativa SUNAT (entregable E3).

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
| `serie` | string(4) | `B001`, `F001`. El portal SOL usa sus propias series (`EB01`, `E001`); el sistema nuevo usa series aparte y ambas conviven **[E3]** |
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

Boleta sin documento: `tipo_documento = SIN_DOCUMENTO` con un nombre libre (p. ej. "COLEGIO X"). Solo para BOLETA y por debajo del tope en que SUNAT exige identificar al cliente **[E3: tope; en la tienda se ha hecho hasta S/ 500]**.

### `producto`
| campo | tipo | nota |
|---|---|---|
| `id` | uuid | |
| `codigo` | string(30)? | interno, opcional |
| `nombre` | string(150) | |
| `tipo_precio` | enum `POR_UNIDAD` \| `POR_PIE2` | **cómo se calcula el precio**, no lo que sale en el comprobante. `POR_PIE2`: vidrios y espejos que se cortan a medida |
| `precio_con_igv` | money | `POR_UNIDAD`: precio de una unidad. `POR_PIE2`: **precio del pie² actual** (cambia según a cuánto se compró el cajón) |
| `unidad_sunat` | enum `UNIDAD`(NIU) \| `METRO`(MTR) \| `SERVICIO`(ZZ) | lo que sale en el comprobante; por defecto `UNIDAD`, que es lo que usa la tienda **[E3: códigos]** |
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
| `fecha_emision` | date | la del servidor al numerar **[E3: plazos de envío]** |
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
   `pie2 = round4(ancho_cm × alto_cm / 929.0304)` → `bruto = pie2 × precio_pie2` →
   redondeo al `redondeo_paso` del emisor, **hacia abajo si el cliente es frecuente, hacia arriba si es nuevo**.
   **[PENDIENTE: confirmar la fórmula exacta que usa el papá (¿mínimo por corte? ¿merma?)]**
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
| pie² del corte | espejo 30×50 cm | `pie2 = 1.6146` (el precio sugerido se prueba cuando se confirme la fórmula) |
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
- `RECHAZADA` consume el número (SUNAT lo registra) **[E3]**.

## Fuera de v0 (decidido)
- **Detracción real (SPOT):** la tienda no la usa como operación sujeta; solo imprime la cuenta en la observación de las facturas. Si E3 muestra que alguna venta (p. ej. con instalación) **debe** ir como operación sujeta a detracción, se agrega en una versión siguiente.
- **Bien vs. servicio:** todo se emite como bien, aunque haya instalación, que es como trabaja la tienda hoy **[E3: confirmar que no hay riesgo]**.
- Unidades distintas de `UNIDAD` en el comprobante: opcionales, no se usan hoy.
