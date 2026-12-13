# Modelo de datos y reglas de negocio — v0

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
`ruc`, `razon_social`, `nombre_comercial`, `direccion`, `ubigeo`, `igv_porcentaje` (`"18.00"`).

### `serie`
| campo | tipo | nota |
|---|---|---|
| `id` | uuid | |
| `tipo_comprobante` | enum `BOLETA`(03) \| `FACTURA`(01) | código SUNAT catálogo 01 entre paréntesis |
| `serie` | string(4) | `B001`, `F001` |
| `ultimo_correlativo` | int | se incrementa **solo en el servidor**, dentro de una transacción con bloqueo |

### `cliente`
| campo | tipo | nota |
|---|---|---|
| `id` | uuid | |
| `tipo_documento` | enum `DNI`(1) \| `RUC`(6) \| `CE`(4) \| `SIN_DOCUMENTO`(0) | catálogo 06 |
| `numero_documento` | string | DNI 8 dígitos, RUC 11 dígitos (con dígito verificador), CE hasta 12. Único por `tipo_documento`. |
| `nombre` | string(200) | nombre o razón social |
| `direccion` | string(250)? | obligatoria para FACTURA **[E3]** |
| `telefono` | string(15)? | para enviar el PDF por WhatsApp |
| `correo` | string(100)? | |
| `activo` | bool | |
| `creado_en`, `actualizado_en` | date-time | |

Existe un cliente fijo `SIN_DOCUMENTO` "CLIENTES VARIOS" para boletas de monto bajo **[E3: tope sin identificar]**.

### `producto`
| campo | tipo | nota |
|---|---|---|
| `id` | uuid | |
| `codigo` | string(30)? | interno, opcional |
| `nombre` | string(150) | |
| `unidad` | enum `UNIDAD`(NIU) \| `PIE2`(FTK) \| `METRO`(MTR) \| `SERVICIO`(ZZ) | código SUNAT/UN-ECE entre paréntesis **[E3]** |
| `precio_con_igv` | money | precio actual por unidad, IGV incluido |
| `afectacion_igv` | enum `GRAVADO`(10) | v0 solo gravado |
| `activo` | bool | |
| `creado_en`, `actualizado_en` | date-time | la app sincroniza por `actualizado_en` |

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
| `cuotas` | lista | solo `CREDITO`; suma de montos = `total` (o neto de detracción **[E3]**) |
| `detraccion` | objeto? | `{codigo_bien_servicio, porcentaje, monto, cuenta_banco_nacion}` **[E3]** |
| `op_gravada`, `igv`, `total` | money | **los calcula el servidor**; la app muestra una vista previa con la misma regla |
| `estado` | enum | ver máquina de estados |
| `sunat` | objeto? | `{codigo, mensaje, hash, enviado_en}` |
| `origen_cotizacion_id` | uuid? | si nació de una cotización |
| `creado_en`, `actualizado_en` | date-time | |

### `venta_item`
| campo | tipo | nota |
|---|---|---|
| `producto_id` | uuid? | `null` = ítem libre |
| `descripcion` | string(250) | se copia del producto y se puede editar (p. ej. "Vidrio templado 6mm 60×90") |
| `unidad` | enum unidad | |
| `ancho_cm`, `alto_cm`, `piezas` | decimal?, decimal?, int? | solo `PIE2`: si vienen, la cantidad se calcula |
| `cantidad` | qty | |
| `modo_precio` | enum `UNITARIO` \| `TOTAL` | `TOTAL`: el usuario escribe el importe y se deriva el precio unitario |
| `precio_unitario_con_igv` | money(6 decimales internos) | |
| `importe_con_igv`, `valor_venta`, `igv` | money | calculados |

### `cuota`
`numero` (1..n), `monto`, `fecha_vencimiento`, `pagada_en?` (cobranza interna, no SUNAT).

### `usuario`
`id`, `nombre`, `usuario`, `password_hash` (bcrypt), `rol` `ADMIN | VENDEDOR`, `activo`.

## Reglas de cálculo (idénticas en servidor y app)

Redondeo: `HALF_UP`. `IGV = igv_porcentaje / 100` (0.18).

1. **Pies²** (solo `PIE2` con medidas): `cantidad = round4(ancho_cm × alto_cm / 929.0304) × piezas`.
2. **Modo `UNITARIO`**: `importe_con_igv = round2(cantidad × precio_unitario_con_igv)`.
3. **Modo `TOTAL`**: el usuario da `importe_con_igv`; `precio_unitario_con_igv = round6(importe / cantidad)`.
4. Por ítem: `valor_venta = round2(importe_con_igv / (1 + IGV))`; `igv = importe_con_igv − valor_venta`.
5. Totales: `total = Σ importe_con_igv`; `op_gravada = Σ valor_venta`; `igv = Σ igv_item`.

Casos de prueba obligatorios (ambos lados deben dar lo mismo):

| caso | entrada | esperado |
|---|---|---|
| unitario simple | 3 × `"10.00"` | importe `30.00`, valor `25.42`, igv `4.58` |
| pie² | 60×90 cm, 2 piezas, `"8.50"`/pie² | cantidad `11.6250` (5.8125×2), importe `98.81`, valor `83.74`, igv `15.07` |
| total | cantidad `3`, importe `"100.00"` | p.u. `33.333333`, valor `84.75`, igv `15.25` |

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
