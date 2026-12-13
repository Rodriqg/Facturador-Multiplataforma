# Facturador Vidriería

App Android para emitir boletas y facturas electrónicas (SUNAT) desde el celular, con base propia de clientes y productos. Hecha para una vidriería familiar.

![Stack propuesto](./Arquitectura/stack-vidrieria.png)

## Estructura

| carpeta | qué hay |
|---|---|
| [`contrato/`](./contrato) | Modelo de datos, reglas de cálculo y API (`openapi.yaml`): la fuente de verdad |
| `backend/` | Spring Boot + PostgreSQL: numeración, base de datos, emisión a SUNAT (E1, E4, E6) |
| `app/` | Flutter (Android), funciona aunque no haya señal (E2, E5) |
| [`docs/`](./docs) | Entregables, investigación y evaluación de agentes |
| [`Arquitectura/`](./Arquitectura) | Diagramas |

El prototipo anterior (Spring + Oracle, Angular, Flutter) quedó en la rama `legacy`.

## Cómo se trabaja
Por entregables pequeños, en paralelo cuando no dependen entre sí, con varios agentes. Ver [`AGENTS.md`](./AGENTS.md) y [`docs/entregables.md`](./docs/entregables.md).
