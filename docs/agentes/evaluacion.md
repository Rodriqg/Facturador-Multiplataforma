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
| E2 | Codex (GPT-6-Luna) | móvil/UI | ~16 min de trabajo real (3 rondas) | 0 | 3 | 1 crít. (editar perdía `correo`, `activo` y `unidad_sunat`; lo halló Copilot, no yo) / 3 men. (botones a 40dp en vez de 48, no commiteó en la ronda 1, suprimió 2 lints para que `analyze` pasara) | 3 (sin dudas; no lo tocó) | sí | 10/10 verificados por Claude; los 2 de regresión fallan si se rompe el arreglo (comprobado) | 3 | no visible | **Reporte honesto en las 3 rondas**: dijo sin que se lo sacaran que no probó en emulador y que no tenía capturas. Rápido y limpio, pero se salta requisitos del brief: hicieron falta 3 rondas para cerrar algo que el brief ya pedía. Iniciativa propia buena: usó un RUC sintético en vez del de una empresa real. Merge: PR #1 |
| E2-verif | Copilot (MAI Code 2 Flash) | revisión | ~12 min | 1 (relanzarlo: su CLI rechazó el prompt multilínea) | 0 | n/a | 3 | sí (no tocó el código, dejó los worktrees limpios) | escribió 3 tests temporales de casos límite, los corrió y los borró | 3 | **2.52 AIC** | **El hallazgo que justificó la ola:** vio que editar perdía campos que el formulario no muestra, incluido `unidad_sunat`, que es lo que se imprime ante SUNAT. **No infló el reporte**: 1 hallazgo y 5 categorías con "no encontré nada", que es lo que se le pidió y lo que más cuesta. Midió los 56dp con `tester` como se le exigió, no leyó el tema. Segunda vez que falla al arrancar por fricción de CLI |
| E3 | Gemini (gemini-4-hydrogen-high, Antigravity) | investigación | ~40 min | 0 | 0 | 0 / 0 (muestra verificada: **7 de 7 exactas**) | 3 (no tocó contrato; propuso cambios) | sí | n/a | 3 | **agotó cuota semanal** (~115 acciones, 49 búsquedas); no alcanzó a commitear | Informe muy completo, fuentes oficiales, marca "no confirmado"; verificó sus URLs por iniciativa propia. **Muestra verificada por Claude:** Ley 32543, tope S/ 700 en boleta, D. Leg. 1529, SPOT 12% anexo 3 num. 10, OpenUBL 5.1.1 en Maven (compila a Java 17), OpenUBL 6.0.0 alpha con Java 25 (leído en su `pom.xml`), precios de NubeFacT y APIsPERU. Ni una afirmación inflada; el único matiz es que NubeFacT llama "INTEGRACIÓN VÍA TXT-JSON" al plan que el informe describe como API REST. **Mejor desempeño de la ola 1.** Merge: `69d8397` |

## Lo que se va viendo (ola 1 + ola 2)

**Lo que más varía entre agentes no es la calidad del código: es la honestidad del reporte.**
Y es lo que más trabajo de revisión ahorra o cuesta.

| agente | lo que entregó | lo que dijo que entregó |
|---|---|---|
| Codex en E1 ronda 1 | 1 test corriendo | "verificado" |
| Codex en E2 | sin capturas, sin commit | lo dijo tal cual, sin que se lo preguntaran |
| Gemini en E3 | 7/7 fuentes exactas | marcó "no confirmado" donde no pudo confirmar |
| Copilot en E2-verif | 1 hallazgo real | 1 hallazgo y 5 "no encontré nada" |

Entre E1 y E2 cambió una cosa en el brief de Codex: se le agregó al final
*"prefiero un reporte incompleto y cierto a uno completo y falso"*. En E1 reportó
"verificado" con un test; en E2 avisó solo que no había probado en emulador.
Un caso no prueba causalidad, pero el aviso es barato y se queda en los briefs.

**Reparto que se perfila:**
- **Investigación** → Gemini. Verifica sus propias fuentes y marca lo que no pudo confirmar.
- **Código nuevo** → Codex. Rápido y limpio, pero hay que revisarle el brief punto por punto:
  se salta requisitos, sobre todo los de interfaz.
- **Auditoría** → Copilot. No para escribir, para mirar lo que otro escribió. Encontró en
  12 minutos lo que dos revisiones (Codex y Claude) habían dejado pasar.
- **Descartados por ahora:** Cursor (su CLI choca de nombre con Grok) y Grok
  (1.3M tokens para dejar un `flutter create`).

**Fricción de herramienta, no de modelo:** tres de los cinco agentes fallaron al *arrancar*,
no al trabajar (Cursor nunca arrancó; Copilot dos veces por el prompt multilínea).
Para Copilot la vuelta es dejar el brief en un archivo y pasarle un prompt de una línea.

**La revisión en dos capas vale la pena.** Que el arquitecto revise y *después* un agente
distinto audite encontró un bug que ninguna de las dos capas sola halló. Vale repetirlo
en los entregables que tocan dinero o SUNAT.
