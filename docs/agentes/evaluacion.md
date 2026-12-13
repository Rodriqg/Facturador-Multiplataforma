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
| E1 | Codex (gpt-6-luna) | backend | ~2 h (2 rondas) | 3 (Docker, revisión, aviso Docker activo) | 2 | 2 crít. (reportó "verificado" con 1 test; dinero/tipos sin enums) + 2 reales hallados por sus tests en ronda 2 / 3 men. (código comprimido, mojibake, Boot 3.5) | 2 (detectó error real del contrato) | sí | 10/10 en verde, verificado por Claude | 2 (pom.xml sigue comprimido) | no visible | Ronda 1 floja y con reporte engañoso; ronda 2 excelente: diagnosticó Testcontainers vs Docker 29 por su cuenta |
| E1b | Copilot (mai-code-2-flash) | pruebas | ~1 h 40 min (2 rondas + 1 reinicio) | ~20 aprobaciones manuales + 2 mensajes para destrabarlo + 1 reinicio | 1 | 1 crít. (RUC de prueba con dígito verificador malo) / 2 men. (ruta mal escrita `e1b-prueces`, ciclo de reinicios de Prism) | 3 (detectó 401 no documentado; no tocó el contrato) | sí | 15/15 contra backend real, verificado por Claude | 2 | ~0.93 AIC en la sesión relanzada | Exploró de más antes de escribir; muy dependiente de supervisión. El cruce con E1 halló 2 huecos del contrato |
| E2 | Cursor | móvil/UI | — | — | — | — | — | — | — | — | — | No se pudo lanzar: falta el CLI de Cursor (choque de nombre `agent` con Grok) |
| E2 | Grok (Grok 4.7, Grok Build 2.0.21) | móvil/UI | ~25 min | 1 (confianza de carpeta) | — | entrega casi nula | — | sí | ninguno | 0 | **~1.3M tokens hasta agotar el límite** | Solo dejó `flutter create` + dependencias; detenido |
| E2 | Codex (2.º intento de E2) | móvil/UI | en curso desde 2026-12-12 | 0 | — | — | — | — | — | — | — | Relanzado tras los fallos de Cursor y Grok. Arranca con el andamio de `flutter create` que dejó Grok (dependencias ya resueltas), avisado de que está sin revisar. Verificación posterior a cargo de Copilot |
| E3 | Gemini (gemini-4-hydrogen-high, Antigravity) | investigación | ~40 min | 0 | 0 | 0 / 0 (muestra verificada: **7 de 7 exactas**) | 3 (no tocó contrato; propuso cambios) | sí | n/a | 3 | **agotó cuota semanal** (~115 acciones, 49 búsquedas); no alcanzó a commitear | Informe muy completo, fuentes oficiales, marca "no confirmado"; verificó sus URLs por iniciativa propia. **Muestra verificada por Claude:** Ley 32543, tope S/ 700 en boleta, D. Leg. 1529, SPOT 12% anexo 3 num. 10, OpenUBL 5.1.1 en Maven (compila a Java 17), OpenUBL 6.0.0 alpha con Java 25 (leído en su `pom.xml`), precios de NubeFacT y APIsPERU. Ni una afirmación inflada; el único matiz es que NubeFacT llama "INTEGRACIÓN VÍA TXT-JSON" al plan que el informe describe como API REST. **Mejor desempeño de la ola 1.** Merge: `69d8397` |
