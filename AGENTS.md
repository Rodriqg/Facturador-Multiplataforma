# Reglas para agentes (Claude, Codex, Cursor, Gemini, Copilot)

Facturador para una vidriería familiar en Perú: app Android (Flutter) + backend (Spring Boot + PostgreSQL) que emite boletas y facturas electrónicas a SUNAT.

## Antes de escribir código
1. Lee `contrato/modelo-datos.md` y `contrato/openapi.yaml`. Son la fuente de verdad.
2. Lee tu brief en `docs/entregables.md`: alcance, criterios de aceptación y carpeta permitida.

## Reglas duras
- **Toca solo tu carpeta** (`backend/`, `app/`, `contrato/pruebas/` o `docs/investigacion/`, según el brief). Si algo del contrato no te cuadra, **no lo cambies**: anótalo en la sección "Dudas sobre el contrato" de tu PR.
- **Dinero nunca en `float`/`double`.** Java: `BigDecimal`. Dart: paquete `decimal`. Redondeo `HALF_UP`.
- Los casos de cálculo de `modelo-datos.md` deben existir como tests en tu lado.
- Nada de secretos en el repo: credenciales por variables de entorno; `.env` está ignorado. Usa `.env.example`.
- Textos de la interfaz y mensajes de error en **español**. Nombres de dominio en español (`venta`, `cliente`), como en el contrato.
- Un entregable = una rama `e<N>-<tema>` = un PR hacia `main`. No mezcles entregables.
- No hagas merge tú mismo. Revisa el arquitecto (Claude).

## Al terminar, en la descripción del PR
1. Qué hiciste y qué quedó fuera.
2. Cómo probarlo (comandos exactos).
3. Resultado de los tests.
4. Dudas sobre el contrato.
5. Decisiones que tomaste por tu cuenta.
