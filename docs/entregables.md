# Entregables

```
E0 contrato + limpieza (Claude)                         ✅ base de todo
 ├─► E1  backend: clientes + productos       (Codex)    backend/
 ├─► E1b pruebas de contrato                 (Copilot)  contrato/pruebas/
 ├─► E2  app: base + clientes + productos    (Cursor)   app/
 └─► E3  investigación SUNAT                 (Gemini)   docs/investigacion/
E1 ─► E4  backend: ventas + numeración + auth
E2 ─► E5  app: flujo "Nueva venta" + offline
E3+E4 ─► E6  adaptador de emisión (entorno de pruebas)
E4+E5+E6 ─► E7  integración real + PDF por WhatsApp
```

Ola 1 (en paralelo): **E1, E1b, E2, E3**. Ninguno depende de otro.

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

## E2 · App: base, clientes y productos — `Cursor` — carpeta `app/`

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
