# Evaluación de agentes

Objetivo: comparar a Codex, Cursor, Gemini, Copilot (y Claude como referencia) **por tipo de tarea**, con datos de entregables reales, para decidir a quién asignar qué y quizá convertirlo en una skill.

## Métricas por entregable

| métrica | cómo se mide |
|---|---|
| Tipo de tarea | backend, móvil/UI, investigación, pruebas, revisión |
| Tiempo | desde el envío del brief hasta el PR listo para revisión |
| Intervenciones | mensajes que hubo que enviarle para destrabarlo o corregir el rumbo |
| Rondas de revisión | veces que el PR volvió con cambios pedidos |
| Bugs en revisión | encontrados por Claude o en las pruebas: **críticos** (dinero, datos, SUNAT) / **menores** |
| Apego al contrato | 0 = lo ignoró · 1 = desvíos importantes · 2 = desvíos menores · 3 = exacto |
| Apego a reglas | ¿tocó solo su carpeta? ¿sin secretos? ¿sin float para dinero? (sí/no por regla) |
| Tests | ¿pasan? ¿cubren los casos obligatorios? |
| Calidad | 0–3: legibilidad, estructura, nada sobrante |
| Investigación: precisión | % de afirmaciones con fuente correcta en una muestra verificada |
| Costo | cuota o tokens consumidos (lo que reporte cada herramienta) |

## Registro

| entregable | agente | tipo | tiempo | interv. | rondas | bugs (crít/men) | contrato | reglas | tests | calidad | costo | notas |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| E0 | Claude | arquitectura | — | — | — | — | — | — | n/a | — | — | contrato v0 |
| E1 | Codex | backend | | | | | | | | | | |
| E1b | Copilot | pruebas | | | | | | | | | | |
| E2 | Cursor | móvil/UI | | | | | | | | | | |
| E3 | Gemini | investigación | | | | | | | | | | |
