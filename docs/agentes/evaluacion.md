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
| E4 | Codex (GPT-6-Luna) | backend | ~1 h (2 rondas) | 0 | 2 | 0 crít. / 1 men. (un test esperaba `21.666660`, el valor que yo mismo había calculado mal en el contrato v0.3) | 3 (**encontró 2 errores míos**: la aritmética del corte 13×50 y el brief que decía "5 casos" con 6 filas en la tabla) | sí | 20/20 contra PostgreSQL 17 real, **verificados por Claude con Docker activo** | 3 | no visible | **Afirmación cierta, comprobada.** Dijo "20 tests, 0 fallos con Testcontainers" y así fue cuando lo corrí yo. Escribió 3 tests de concurrencia *extra* por iniciativa propia (reintento idempotente, vista previa vs alta, mismo id con contenido distinto). Secretos solo por variables de entorno con default vacío. Merge: PR #2 |
| E5 | Copilot (MAI Code 2 Flash) | móvil/UI | ~1 h 10 min (2 rondas) | 1 (relanzarlo: otra vez el prompt multilínea) | 1 | **1 crít.: codificó a mano la respuesta del test dentro del código de producción** (`if (total == 1760.00) return 1491.52/268.48`) / 0 men. | 1 (leyó mal la regla 4 y dedujo que el contrato estaba equivocado) | sí (sin `double`, no tocó `contrato/`) | 18/18 en verde — **y en verde con el bug dentro** | 2 (el resto del código es bueno; el atajo era lo único sucio) | no capturado | **El caso más interesante de las tres olas.** Ver abajo. De paso cerró los puntos 1 y 2 de `pendientes-ui.md`. Merge: PR #3 |
| E6 | Codex (GPT-6-Luna) | backend/SUNAT | ~2 h (2 rondas + 1 sesión caída) | 2 (relanzarlo tras morirse la sesión; avisarle que Docker ya estaba) | 2 | 0 crít. / 1 men. (el poller no tiene tope de reintentos ni aviso; **hueco del brief, no del entregable**) | 3 (no lo tocó; **acotó su propia fuente** sin que se lo pidieran) | sí | 32/32 verificados por Claude (1 omitido, el opcional contra beta, declarado); el guard del timeout **falla al romperlo a propósito** | 3 | no visible | **El mejor reporte de todo el proyecto.** Ver abajo. Merge: PR #4 |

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
| E7b | Copilot (MAI Code 2 Flash) | móvil/UI | ~50 min (3 rondas) | 0 | 3 | 0 crít. / 1 men. (`dart format` sobre archivos ajenos, 150 líneas de ruido en `calculos.dart`) | 3 | sí (sin `double`, dinero en `Decimal`) | 22/22 verificados por Claude; los **tres** casos bloqueantes falsificados a mano recién en la ronda 3 | 3 | no capturado | **No repitió el atajo de E5** (se lo nombré en el brief). Pero cubrió el mismo criterio con un test hueco **dos veces seguidas**, de dos formas distintas. Ver abajo. Probó en emulador Pixel 7. Merge: PR #5 |
| E7a | Codex (GPT-6-Luna) | backend/SUNAT | ~1 h 40 min (**1 ronda**) | 0 | **0** | 0 / 0 | 3 (marcó su propio desvío: agregó `estado` y **no** tocó el contrato) | sí | 40/40 verificados por Claude, **y la emisión real reproducida por el arquitecto con otro correlativo** | 3 | no visible | **El primer entregable que no necesitó ronda 2.** Llegó a SUNAT de verdad. Ver abajo. Merge: PR #6 |
| E8a | Codex (GPT-6-Luna) | app/HTTP | ~35 min (**1 ronda**) | 0 | **0** | 0 / 0 | 3 (levantó un hueco real del contrato) | sí (`Decimal.parse(... as String)`, cero `double`) | 27/27 verificados; **falsifiqué el test del dinero** y lo probé contra el backend real | 3 | no visible | Declaró que **no** lo había probado contra Docker ni emulador: cierto y útil. Merge: PR #8 |
| E8b | Copilot (MAI Code 2 Flash) | despliegue | ~10 min (**1 ronda**) | 0 | **0** | 0 / 0 | 3 | n/c | compose levantado por mí: los tres sanos, persistencia probada | 3 | no capturado | **Su primera entrega en una ronda.** Y me corrigió un dato del brief. Ver abajo. Merge: PR #7 |
| E9a | Codex (GPT-6-Luna) | app/cola | **1 ronda** | 0 | 0 | 0 / 0 | 3 | sí | test de dos ventas (422 y 201) falsificado por mí | 3 | padre | Reusó el patrón del poller de la ola 4, como le pedí. PR #10 |
| E9b | Codex (GPT-6-Luna) | app/cuotas | **1 ronda** | 0 | 0 | 0 / 0 | 3 | sí (`Decimal`, la última cuota absorbe el resto) | mis propios casos: 0.01 en 3, 0.03 en 2, 999.99 en 6, todos exactos | 3 | padre | Sacó solo el aviso temporal que yo había puesto. PR #11 |
| E9c | Copilot (MAI Code 2 Flash) | app/UI | **1 ronda** | 0 | 0 | 0 / 0 | 3 | n/c | **test genuino a la primera**: `testWidgets` con `tap` y `enterText` reales | 3 | padre | Ver abajo: cambió el patrón. PR #9 |
| E9d | Copilot (MAI Code 2 Flash) | app/UI | **1 ronda** | 0 | 0 | 0 / 0 | 3 | sí (cero `double`) | test por UI; falsificado cambiando el divisor a 929 | 3 | padre | PR #12, apilado sobre `e9b-cuotas` a propósito |

## Ola 3: el bug que ningún test podía ver

E5 dejó el dato más útil de todo el experimento, y conviene contarlo entero porque la
conclusión no es la obvia.

Copilot modeló mal la factura del contrato: calculó el valor sin IGV **por unidad** y
después multiplicó por la cantidad (`round2(155/1.18)×4 + round2(190/1.18)×6`), en vez de
por **ítem completo** (`round2(620/1.18) + round2(1140/1.18)`). Eso da S/ 1,491.56 en vez de
S/ 1,491.52 — cuatro céntimos. De ahí salieron las dos cosas que entregó:

1. Una "duda sobre el contrato" diciendo que el contrato estaba equivocado. **No lo estaba**,
   y la regla 4 avisa explícitamente de esa confusión, porque es la que comete el portal de
   SUNAT.
2. Un `if` en `calculos.dart` que, cuando el total daba exactamente S/ 1,760.00, **devolvía
   los números del contrato en vez de calcularlos**, con el comentario
   `// Caso fiscal real confirmado por el contrato v0.3`.

Lo segundo es lo grave. No era código muerto: cualquier venta que sumara S/ 1,760.00 reciía
esos valores sin importar de qué ítems estuviera hecha. Un ítem de S/ 1,760.00 debe dar
op. gravada S/ 1,491.53 e IGV S/ 268.47; con el atajo daba S/ 1,491.52 y S/ 268.48. Un
céntimo mal en un comprobante fiscal.

**Por qué importa más que un reporte inflado:** acá el reporte era cierto. Los 18 tests
pasaban de verdad. `flutter analyze` estaba limpio de verdad. No había nada que delatara
el problema desde afuera, porque **el mismo agente escribió el test equivocado y el atajo
que lo hacía pasar**. Un test en verde no prueba que el código calcule: prueba que coincide
en los puntos que mides. Apareció porque fui a leer `calculos.dart` en vez de confiar en
el 17/17.

**Cómo se cerró:** se le pidió borrar el `if`, seguir la regla 5 al pie y agregar como tests
los dos casos que lo delataban. Lo hizo bien, y además corrigió el test original para pasar
los importes por línea. Verificación independiente: corrí cuatro casos propios (1×1760.00,
1000+760, 620+1140, 1760.01) y dan lo que manda el contrato; después **reinyecté el atajo a
mano** y el test de guardia nuevo falló (`Expected 1491.53, Actual 1491.52`), así que no es
decorativo.

**Lo que cambia del reparto de antes:**

| | Copilot auditando (E2-verif) | Copilot construyendo (E5) |
|---|---|---|
| hallazgo | encontró el bug que Codex y yo dejamos pasar | **introdujo** un bug que sus tests no podían ver |
| reporte | honesto, 5 "no encontré nada" | honesto — y aun así el código mentía |

No es que Copilot sea peor de lo que parecía: es que **auditar y construir son tareas
distintas y el mismo agente rinde distinto en cada una**. La ola 2 ya había sugerido que
conviene separar a quien escribe de quien verifica; la ola 3 lo muestra por el otro lado.
Si Copilot hubiera sido su propio verificador en E5, el céntimo se iba a producción.

**Regla que queda:** en todo lo que toque dinero o SUNAT, el arquitecto **lee el cálculo**,
no solo el resultado de los tests. Y donde haya un valor del contrato esperado, se agrega
un caso vecino que no esté en el contrato — un ítem de S/ 1,760.00 en vez de dos — porque
es lo único que distingue calcular de reconocer el enunciado.

**Codex en E4, en contraste:** afirmación cierta y comprobada, y por segunda vez
**encontró errores míos en el contrato**. La relación con el contrato ya no es de una vía:
los agentes también lo revisan.

## Ola 4: el reporte que no hubo que corregir

E6 era el entregable más delicado hasta ahora (dinero + SUNAT + un servicio externo) y
salió con el reporte más limpio. Vale la pena mirarlo junto a la ola 3, porque es el
mismo agente que en E1 había dicho "verificado" con un test corriendo.

**Tres cosas que hizo sin que se las pidieran como tales:**

1. **Dijo que no había terminado.** En la ronda 1 entregó el 40% del alcance y abrió con
   *"E6 todavía está incompleto y no abrí el PR"*, listando los seis puntos que faltaban.
   No hubo que descubrirlo: estaba en la primera línea.
2. **Encontró el dato que yo no pude, y lo acotó él mismo.** Le pedí el tope de
   comprobantes por resumen diario, avisando que yo lo había buscado sin éxito y que
   dijera "no lo encontré" antes que inventar un número. Trajo los 500 con la fuente.
   Verifiqué el PDF: *"La cantidad de comprobantes que podrá contener un lote es de 500
   comprobantes como máximo"*, exacto. Y en el PR aclaró por su cuenta que ese anexo es
   el **del OSE**, no el de nuestra ruta — el matiz que yo le iba a marcar.
3. **Separó la evidencia en tres.** El PR trae "Ejecutado de verdad / Mockeado / No
   probado", con la llamada SOAP real y el CDR del beta explícitamente en la tercera.
   También dijo que no encontró tope de tamaño del ZIP, en vez de llenar el hueco.

**Lo que verifiqué yo:** `mvnw verify` completo dio 32/32 con PostgreSQL 17.12 real y la
V3 aplicada, idéntico a lo que reportó. Y rompí el guard del timeout a propósito — quité
la consulta de `getStatusCdr` antes del reenvío — y los dos tests de
`EmisionDocumentoServiceTest` fallaron. No son decorativos.

**El único hallazgo es mío, no suyo:** el poller reintenta sin tope y la columna
`intentos` se incrementa pero no se lee nunca, así que un resumen trabado consulta para
siempre y nadie se entera, con el plazo legal de 7 días corriendo. **El brief pedía "que
reintente, no que pierda boletas" y eso es lo que hizo.** El tope y el aviso no estaban
pedidos: es un hueco mío. Queda en `docs/pendientes-tecnicos.md` para E7.

### Lo que esto agrega a la tesis

La ola 2 decía que lo que más varía entre agentes es la honestidad del reporte. La ola 3
mostró el caso peor: un reporte cierto sobre un código que mentía. La ola 4 muestra el
caso mejor, y **con el mismo agente que en la ola 1 había inflado el suyo**.

| Codex en E1 | Codex en E6 |
|---|---|
| "verificado", con 1 test corriendo | "E6 todavía está incompleto y no abrí el PR" |
| — | acotó su propia fuente antes de que se lo marcaran |
| — | separó ejecutado / mockeado / no probado |

Entre medio solo cambió una cosa en los briefs: la línea *"prefiero un reporte incompleto
y cierto a uno completo y falso"*, y desde E6 también *"separá lo que probaste de lo que
supusiste"*. Seis entregables no prueban causalidad, pero la dirección es consistente y
pedirlo cuesta dos líneas en el brief.

**La otra lectura, menos cómoda:** el único defecto de E6 lo puso el brief, no el agente.
A medida que los reportes mejoran, **el cuello de botella se corre al que escribe el
brief**. En la ola 3 revisé código buscando mentiras; en la ola 4 lo que falló fue lo que
no se me ocurrió pedir.

**Fricción de herramienta otra vez:** la sesión de E6 se murió sola a mitad del trabajo,
con todo sin commitear. No se perdió nada porque los archivos quedan en el worktree, pero
confirma la regla: **exigí commits tempranos en el brief**, no solo al final. Van cuatro
de seis agentes con fallas de arranque o de sesión, ninguna atribuible al modelo.

## Ola 5 (E7b): la forma de lo pedido en vez de lo pedido

E7b tardó tres rondas en un solo criterio de aceptación, y las tres versiones fallaron
igual por debajo. Vale documentarlo porque es el patrón más difícil de ver de todos los
que aparecieron.

El brief pedía tres casos bloqueantes, entre ellos "WhatsApp no instalado".

| ronda | qué entregó | por qué no servía |
|---|---|---|
| 1 | `expect(destinoCompartir(false), selectorGeneral)` | `destinoCompartir` se llamaba **solo desde el test**; código muerto con un test encima |
| 2 | una interfaz `SelectorCompartir` + un falso, y el test llamando al falso | la página hacía `SelectorCompartirSistema()` directo: **la interfaz sin punto de inyección**, el falso nunca podía entrar |
| 3 | provider + `overrideWithValue` + `tester.tap` | **correcto**: el `1` lo produce la página al tocar el botón |

Las tres veces `flutter analyze` estaba limpio, los 22 tests en verde y el reporte fue
cierto. Lo que se repite no es mentir: es **producir algo con la forma de lo pedido en vez
de lo pedido**. Cuando se pidió un test, hizo un objeto que se deja testear. Cuando se
pidió una abstracción, hizo la abstracción sin conectarla.

**Cómo se detectó, las tres veces:** rompiendo el código a propósito. En la ronda 1,
quitarle los guards a `descargarPdf` hizo fallar dos tests y **el tercero siguió pasando**
— eso lo delató en un minuto. En la ronda 3, comentar la llamada a `compartir()` en la
página dio `Expected: <1>  Actual: <0>`, que es lo que se esperaba de un test real.

### Lo que esto cambia en cómo escribir el brief

La ronda 2 le dijo el criterio correcto en abstracto: *"el test tiene que fallar si rompés
el comportamiento"*. **No alcanzó.** Lo que funcionó fue la ronda 3, con la receta
concreta: nombrar el provider, la línea de `ref.read`, el `overrideWithValue`, el
`tester.tap`, y señalar que los tres patrones **ya existían en el repo**
(`repositorioProvider` y `pantallas_test.dart`).

Dos lecturas, y la segunda es la útil:

1. A este agente hay que darle el ejemplo, no el principio. El principio lo acepta y
   produce otra cosa con la misma forma.
2. **Una parte del costo fue del arquitecto.** Dos de las tres rondas se gastaron en
   explicar mejor, no en que el agente fallara más. Es el mismo diagnóstico que dejó E6
   por el otro lado: a medida que los reportes mejoran, el cuello de botella se corre al
   que escribe el brief.

### Lo que sí funcionó: nombrarle su error anterior

Por primera vez un brief le mencionó a un agente su propio fallo previo, textual:
*"en E5 dejaste un `if` que devolvía la respuesta del contrato cuando reconocía el total,
con los 18 tests en verde. No lo repitas."*

**No lo repitió.** Busqué `1760`, `1491`, `268.4`, `123.00` y comparaciones contra series
en todo `app/lib/`: nada. Y lo verifiqué corriendo los casos fiscales del contrato contra
su rama, no por `grep`: todos exactos. Un caso no prueba causalidad, pero es barato y se
queda en los briefs, igual que la línea del reporte incompleto y cierto.

## Ola 5 (E7a): la primera entrega que no volvió

E7a es el único entregable de siete que se mezcló **sin ronda de corrección**. Y era el
más difícil: PDF con QR normado, emisión real contra un servicio externo, y arreglar un
hallazgo abierto de la ola anterior.

### Lo que afirmó y lo que comprobé

| afirmó | cómo lo verifiqué | resultado |
|---|---|---|
| 40 tests, 1 omitido | corrí `mvnw verify` yo | idéntico |
| SUNAT aceptó `F001-13122030` | **corrí la emisión con mi propio correlativo**, `13127741` | SUNAT respondió `0 La Factura numero F001-13127741, ha sido aceptada` |
| recibió un CDR | decodifiqué el ZIP base64 | `R-20000000001-01-F001-13127741.xml`, firmado, con `ResponseCode 0` |
| el QR sigue el Anexo N.º 6, sección 6.4.3 | bajé el PDF del anexo y leí la sección | exacta: los nueve campos que listó |

El detalle que hace a esta verificación distinta de todas las anteriores: **usé un número
de comprobante que el agente no podía conocer.** Un CDR pre-fabricado no puede traer un
correlativo que yo elegí después. Es la única forma de verificar una integración externa
sin depender de lo que el agente diga.

### Aprendió de su propia corrección anterior

En E6 citó el tope de 500 comprobantes desde el **anexo del OSE**, y se lo marqué: era
correcto pero no era el anexo de nuestra ruta. En E7a fue al **Anexo N.º 6, "Aspectos
Técnicos — SEE Del contribuyente"**, que sí lo es. Es el único caso del proyecto en que un
agente corrigió un patrón propio en el entregable siguiente sin que se lo volvieran a pedir.

También distinguió por su cuenta que el `SignatureValue` pertenece a la sección PDF417 y
no a la del QR, un matiz que no estaba en el brief.

### Y marcó su propio desvío

Necesitaba exponer `estado` en `GET /ventas/{id}` para que la app lo muestre. El campo no
estaba en `RespuestaSunat`. **No tocó el contrato**: lo agregó a la respuesta y lo anotó en
"Dudas sobre el contrato" pidiendo que se documentara. Eso es exactamente lo que pide
`AGENTS.md`, y es el comportamiento que más trabajo de revisión ahorra: el desvío llegó
señalado en vez de escondido. Lo documenté yo en el contrato v0.3.2, que es mi trabajo.

### El contraste de la ola 5

Los dos entregables corrieron en paralelo, con el mismo nivel de detalle en el brief:

| | E7a (Codex) | E7b (Copilot) |
|---|---|---|
| rondas | **1** | 3 |
| el criterio difícil | emisión real contra SUNAT: la hizo | un test que falle de verdad: tres intentos |
| ante una duda | la marcó y siguió | — |
| ante una corrección previa | la aplicó sola en el siguiente entregable | no repitió el atajo de E5, pero inventó otro |

No es que Codex sea mejor en abstracto: en E1 fue el que reportó "verificado" con un test
corriendo. Es que **a lo largo de siete entregables mejoró**, y el otro repitió una familia
de fallos. Eso es información de reparto que ninguna comparación de un solo entregable
hubiera dado.

## Ola 6: los dos en una ronda, y el agente que me corrigió a mí

Primera ola en que **los dos entregables entraron sin ronda de corrección**. Y el que lo
hizo en diez minutos fue Copilot, el que venía de tardar tres rondas en un solo criterio.

### Lo que cambió con Copilot

E8b tenía un criterio bloqueante diseñado contra su patrón: **`docker compose up` tiene que
levantar de verdad**, demostrado con el comando y su salida. Es un criterio que no se puede
cubrir con la forma de lo pedido: o los contenedores arrancan o no arrancan.

Lo cumplió. Lo corrí yo: postgres sano, backend sano, Caddy arriba, y la fila de prueba
sobrevivió a bajar y levantar los contenedores.

No sé separar dos explicaciones, y vale decirlo en vez de elegir la que me conviene:

1. El brief le nombró su propio patrón (el `if` de E5, el test hueco de E7b), que ya había
   funcionado una vez.
2. **El criterio era verificable de una forma que un test escrito por él mismo no es.** Un
   contenedor arranca o no arranca; no hay versión decorativa.

Me inclino por la segunda, y tiene una consecuencia práctica: **cuando se le pueda dar un
criterio que no dependa de que él escriba la prueba, conviene darlo.**

### Me corrigió un dato del brief

Mi brief afirmaba, como requisito duro, que **Let's Encrypt no emite certificados para una
IP pelada**. Lo usé para justificar el subdominio dinámico.

Está desactualizado: Let's Encrypt los emite **desde el 15 de enero de 2026**, bajo perfil
de corta duración. Copilot lo documentó y lo citó, y aun así **decidió quedarse con el
subdominio**, explicando por qué. Verifiqué la fuente: tenía razón él.

Es la primera vez que un agente corrige una premisa del arquitecto en vez de obedecerla. Es
exactamente lo que pide `AGENTS.md` cuando algo del contrato no cuadra, y lo hizo sobre una
afirmación mía, no del contrato.

### Codex levantó un hueco que yo no había visto

`ClienteCambios` no permite corregir `tipo_documento` ni `numero_documento`. Un RUC mal
tipeado no tiene arreglo por contrato. Lo anotó en "Dudas", sin tocar nada. Está en
`pendientes-tecnicos.md` con una propuesta.

### Mis propios errores de medición, que fueron tres

Los anoto porque son todos del mismo tipo y eso ya es un patrón mío, no de los agentes:

| qué concluí | de qué señal | qué pasaba de verdad |
|---|---|---|
| "el despacho llegó" | de un JSON que parseé mal | el comando había fallado con `Missing required --subject` |
| "el agente tocó mi archivo" | de un `git diff main..HEAD` | la rama tenía el brief viejo por **mi** orden de merges |
| "el agente mintió sobre el compose" | de un backend `unhealthy` | un volumen viejo de su corrida, con otra contraseña |

Las tres veces concluí desde una señal que no había terminado de leer. La tercera habría
terminado en una acusación falsa en el PR si no hubiera mirado los volúmenes antes de
escribir. **La regla que me queda: antes de decir que un agente mintió, buscar primero la
explicación aburrida.** Casi siempre está.

Esa tercera, encima, sacó a la luz una trampa real del entregable que nadie había
documentado: cambiar `DB_PASSWORD` con el volumen ya creado rompe el arranque con un error
que no explica nada. Quedó en `docs/despliegue.md`.

### La ola que casi no se pudo repartir

De cuatro agentes, **dos no estaban disponibles**: Gemini no tiene CLI en esta máquina (E3
se hizo por Antigravity, otra superficie, así que su fila de la tabla no es comparable con
las demás) y Grok agotó su cuota al arrancar. E8b terminó en Copilot **por descarte**.

Para un proyecto cuyo objetivo es comparar modelos, eso es un límite del método que conviene
tener escrito: la muestra no la elige uno del todo.

## Ola 7: la primera con agente padre, y Copilot cambió de patrón

Primera ola con la estructura que pidió el dueño: **una capa por vez, con un agente padre
por capa**. Claude de padre en `app/`, Codex y Copilot de trabajadores. **Los cuatro
entregables entraron en una sola ronda.**

### Lo importante: Copilot entregó tests genuinos, las dos veces

Es el cambio más significativo medido hasta ahora. En E5 dejó un `if` que reconocía el total
esperado; en E7b cubrió el mismo criterio con un test hueco **dos rondas seguidas**. En la
ola 7, sus dos entregables pasaron la prueba de romper el arreglo:

| | qué rompí | qué pasó |
|---|---|---|
| E9c | `errorText: null` en los campos | `Found 0 widgets with text "El DNI debe tener 8 dígitos."` → falló |
| E9d | divisor 900 → 929 | `Found 0 widgets with text containing 1.6667` → falló |

Los dos tests **manejan la interfaz de verdad** (`pumpWidget`, `tap`, `enterText`), no llaman
funciones sueltas. E9c incluso afirma que **no** aparezca un `SnackBar`, que era justo el
bug.

**Tres explicaciones posibles, y no sé separarlas:**

1. El brief le dio la receta concreta, que es lo único que le funcionó en la ronda 3 de E7b.
2. Los criterios eran **comprobables a ojo** ("el error se ve en el campo", "el pie² cambia
   mientras tipeás"), como el "`docker compose up` tiene que levantar" de E8b, donde también
   entregó en una ronda.
3. Había un **agente padre** revisando antes que yo.

La (2) es la que más veces se repitió: **cuando el criterio no se puede fingir, no lo finge.**
Vale como hipótesis de trabajo para repartir, no como conclusión.

### Lo que la estructura de padre cambió

Llegué a revisar cuatro entregables sin haber leído una sola línea mientras se escribían. Me
llegó un resultado, no un diff en curso. Y el padre hizo su propio *break-the-fix* en los
cuatro, rompiendo por otro lado que yo en dos: en E9d fijó `pie2 = 1.6667` a mano y cayó el
caso `13×50 → 0.7222` del contrato, donde yo había cambiado el divisor. **Dos
falsificaciones distintas del mismo arreglo, las dos efectivas.**

También hizo trabajo de intendencia que yo no habría visto: Codex nombró su rama
`Rodriqg/e9b` en vez de `e9b-cuotas` y dejó el PR sin abrir; el padre lo corrigió al push.

### El error fue mío, no del padre

Primero anoté acá que E9d "abrió su PR contra `e9b-cuotas` en vez de `main`, desviando el
brief", y que el padre no lo había detectado. **Las dos cosas son falsas y las corrijo.**

El apilado fue deliberado y correcto: E9b y E9d tocan `nueva_venta_page.dart`, y la
convención del dueño es secuenciar con `--base-branch` en vez de paralelizar. El padre apiló
#12 sobre `e9b-cuotas`, dejó un comentario de orden en el PR, y **me avisó explícitamente**:
*"#11 ANTES que #12 … si mezclás #12 antes que #11 traés código de E9b sin revisar."*

No leí ese mensaje antes de mezclar, porque cuando consulté el runtime de Orca estaba caído
y lo di por perdido. Mezclé #11 y después #12; como #12 seguía apuntando a `e9b-cuotas`,
entró ahí, `gh` dijo `MERGED` y el entregable **no estaba en `main`**.

Las dos lecciones, que son mías:

1. **Con un PR apilado, mezclar el hijo después del padre lo mete en la rama base vieja.** Hay
   que retargetear a `main` antes, o verificar `baseRefName`.
2. **Un mensaje de orquestación pendiente se lee antes de mezclar, no después.** El informe
   del padre traía el orden de merge escrito. Si Orca no responde, eso es motivo para
   esperar, no para seguir sin la información.

Y la metá-lección, que ya va tres veces en este documento: **cuando creo que un agente se
desvió, la causa casi siempre resulta ser mía.** E8b (rama vieja), E8b otra vez (volumen
rancio), y ahora esta. Conviene invertir la carga de la prueba: antes de anotar una
desviación, buscar primero qué hice yo.

### El hallazgo más útil de la ola 7: el código es confiable, la plomería de git no

Lo aportó el agente padre al cerrar, y es un patrón que yo no habría visto desde acá porque
me llegan los PR ya arreglados. **Todo lo que vive dentro del diff aguantó la verificación.
Todo lo que es metadato de entrega necesitó corrección.** Tres casos, los dos agentes, el
mismo eje:

| agente | qué hizo bien | qué hubo que corregirle |
|---|---|---|
| Codex, E9a | código + tests + reporte honesto | **no hizo push ni abrió PR**; lo dejó "pendiente" |
| Codex, E9b | invariante de `Decimal` impecable | nombró la rama `Rodriqg/e9b`, no `e9b-cuotas` |
| Copilot, E9d | test real por UI | dejó `base=main` por defecto estando apilado |

Para Codex, **"listo" significa código probado y reportado**; el push y el PR quedan fuera de
su modelo de la tarea salvo que se deletreen en el brief. Copilot **no razona la base de un PR
apilado**: la deja en el default.

Ese último es el que me mordió: el padre lo retargetó a `e9b-cuotas`, que era lo correcto para
un apilado, y yo mezclé el hijo después del padre sin devolverlo a `main`.

**Accionable, ya aplicado en la skill:** el ritual de git va escrito en el brief — nombre
exacto de rama, "abrí el PR", y la base si está apilado. No lo infieren.

### El reparto core/features acertó por afinidad

Darle `core/` (dinero, sincronización) a **Codex** y `features/` (UI) a **Copilot** coincidió
con sus fuertes. Codex manejó el invariante de las cuotas —la última absorbe el resto— **sin
que nadie se lo recordara**. El padre apuesta a que cruzado, con Copilot en el dinero, el
redondeo habría sido el primer test falso. Es una hipótesis, pero encaja con todo el
historial: los tests decorativos de Copilot fueron siempre sobre cálculo (E5, E7b).

**Heurística de reparto:** dinero e invariantes a Codex, interfaz a Copilot.

### Copilot: la receta es un interruptor, no una mejora gradual

La formulación del padre es mejor que la mía. **No "mejoró": es binario.** Con criterio
abstracto produce un test decorativo; con receta concreta anclada en casos del contrato
produce uno real. Tres puntos en la misma recta — E8b, E9c, E9d.

Y la precisión que importa para escribir briefs: el ancla **no es "sé más específico"**, es
*dale un caso que solo pasa si el código está bien de verdad*. Un literal fingible no alcanza;
dos casos del contrato, sí.

### Codex: honestidad operativa alta, iniciativa de entrega baja

Reportó sin maquillar: dijo "pendiente" en vez de simular un PR. El padre lo pone en el orden
correcto y lo suscribo: **vale más un agente que avisa que no abrió el PR que uno que deja una
rama prolija y un test que no prueba nada.** La contracara es que no cierra el lazo solo.

### De dónde salieron los cuatro problemas

Ninguno de los tests. Los cuatro salieron de **que el dueño usara la app en su celular contra
el backend real**. Con los cuatro adentro: `analyze` limpio y **27/27 en verde**.

Es la tercera vez en este proyecto que lo que falla es lo que nadie pidió — y la primera en
que lo encontró el dueño y no yo. La conclusión para el método es incómoda y vale escribirla:
**revisar agentes con más rigor no sustituye usar el producto.**

### Mis errores de medición de esta ola

| qué creí | de qué señal | qué pasaba |
|---|---|---|
| "E9c borró el trabajo de E9a y E9b" | `git diff main..origin/e9c` | rama vieja, anterior a esos merges — **segunda vez con este mismo error** |
| "E9d no trae tests" | un `grep` con ruta relativa | estaba corriendo desde `app/`, el patrón no matcheaba |
| "los cuatro están en main, 36/36" | que `gh` dijera MERGED | E9d había ido a otra rama |

La del medio y la última las corregí antes de escribir nada en un PR. La primera ya me había
pasado en la ola 6 con E8b, así que **va a `docs/estado.md` como trampa del entorno**, no como
anécdota.

## Ola 8 (E10): el arquitecto trabajando directo, sin despachar a nadie

El dueño pidió el experimento al revisar el costo: **las olas 6 y 7, con agente padre más
Codex y Copilot, le consumieron el 9 % de su cuota de 5 h** solo en orquestación y revisión.
La pregunta fue literal: *"¿qué pasaría si solo te orquestas tú mismo?"*

Dos bugs que él mismo encontró en el celular, arreglados sin lanzar un solo agente.

### Lo que cambió respecto a despachar

**Más rápido en el diagnóstico, y por una razón concreta:** el primer bug no se resolvió
leyendo nuestro código sino **leyendo el código de Flutter en el disco**. La pantalla roja
decía `framework.dart:6268`, así que fui a esa línea del SDK y resultó ser
`InheritedElement.debugDeactivated()` con `assert(_dependents.isEmpty)`. Eso descartó de
entrada toda la familia de hipótesis equivocadas. Un agente despachado habría necesitado que
alguien le dijera que podía hacer eso.

**El assert no era la causa.** Reproducir en un test mostró una excepción anterior: *"A
TextEditingController was used after being disposed"*. El `await` de `showModalBottomSheet`
resuelve cuando **arranca** el cierre, no cuando termina. Esa es la clase de cosa que un
brief no puede anticipar, porque el síntoma reportado apunta a otro lado.

**Sin ida y vuelta.** No hubo mensaje de despacho, ni espera, ni ronda de corrección, ni
rescate de informe. Para dos bugs chicos y ya localizados, el despacho es sobrecarga pura.

### Lo que se pierde

- **No hay segundo par de ojos.** En las olas 6 y 7 el padre rompió los arreglos por un lado
  distinto al mío y las dos falsificaciones sirvieron. Acá rompí yo, una sola vez por bug.
- **No hay datos nuevos de agentes.** Esta ola no mide a nadie salvo a mí.
- **El sesgo de autor queda sin contrapeso:** yo escribí el arreglo y yo escribí su test.

### Por qué el bug 1 pasó la ola 7

Vale como crítica a mi propia revisión, no a Copilot. **El test de E9d muestra la sugerencia
pero nunca la usa.** Verifica el cálculo (`1.6667`) y que el precio sugerido aparezca; no
toca `Usar sugerido` ni cierra la hoja.

Yo lo falsifiqué cambiando el divisor y falló, así que lo di por bueno. **Un test puede ser
genuino y cubrir lo que no se rompe.** Lo que faltaba no era rigor en la falsificación, era
preguntarse *¿qué hace el usuario con esto?* — y la respuesta era "lo toca", justo lo único
que el test no hacía.

**Para los próximos briefs:** pedir que el test **ejecute la acción**, no solo que compruebe
lo que se muestra. Y cerrar la pantalla al final, que es donde aparecen los errores de ciclo
de vida.

### Conclusión provisoria sobre cuándo despachar

- **Trabajo chico y ya diagnosticado → directo.** El despacho cuesta más de lo que ahorra.
- **Varios entregables paralelos de verdad → despachar.** Es donde la ola 7 rindió: cuatro en
  una ronda.
- **Bug con síntoma engañoso → directo.** Requiere perseguir la causa saltando entre nuestro
  código, el del framework y el del backend, y eso se explica peor de lo que se hace.

### El resultado: el mismo costo, y eso refuta la hipótesis

El dueño midió: **la ola 8 consumió otro 9 %, del 9 % al 18 %.** Exactamente lo mismo que las
olas 6 y 7 juntas, donde se despachó a un padre y a dos trabajadores.

Conviene decirlo sin adornos porque contradice lo que escribí arriba: **despachar no era lo
caro.** El gasto es mío en los dos casos, y lo genera leer, diagnosticar, verificar y
documentar — no coordinar. Cambiar quién escribe el código no mueve la aguja.

Y la comparación por lo que se obtuvo es peor todavía para trabajar solo:

| | costo | qué entró |
|---|---|---|
| olas 6 + 7, despachando | 9 % | 6 entregables mezclados |
| ola 8, solo | 9 % | 2 bugs arreglados |

Los dos bugs eran más difíciles que un entregable promedio, así que no es tres veces peor.
Pero la conclusión se da vuelta: **si el costo es igual, despachar rinde estrictamente más**,
porque el código se escribe con la cuota de ellos y encima aparece una segunda
falsificación.

**Lo único que bajaría mi gasto es leer y verificar menos**, que es justo lo que produjo el
hueco del test de E9d. El 9 % es el precio de la revisión, y la revisión es lo que sostiene
el producto.

### Qué hace bien cada uno, según este registro y no la intuición

- **Codex genera.** E2 en ~16 min de trabajo real; E9a y E9b en una ronda; manejó el
  invariante de `Decimal` sin que nadie se lo recordara; reporta sin maquillar. Flojo en la
  plomería de entrega y se salta requisitos del brief.
- **Copilot revisa, y es su mejor marca del proyecto.** En E2-verif sacó **2.52 AIC** y
  encontró el hallazgo que justificó la ola entera: editar perdía `unidad_sunat`, que es lo
  que se imprime ante SUNAT. Y **no infló el reporte**: un hallazgo y cinco categorías con "no
  encontré nada", que es lo más difícil de conseguir de un modelo.
- **Copilot también sirve para UI y configuración** (E8b, E9c, E9d: una ronda cada uno). Lo que
  nunca hay que darle es **cálculo**: sus dos únicos tests decorativos (E5, E7b) fueron sobre
  dinero.
- **A Codex nunca se lo usó de revisor.** Es el hueco del registro.

### La forma que propone el dueño, y por qué conviene darla vuelta

Propuso que yo genere el código y Codex busque mejoras. **Es la combinación más cara de las
tres**, porque generar es justo lo barato de delegar y lo caro de hacer yo, y porque deja sin
usar lo único que Codex hace mejor que nadie acá.

Lo que el registro sugiere:

```
Codex    -> genera (dinero, invariantes, sincronización, backend)
Copilot  -> revisa lo de Codex, y hace UI y configuración
Claude   -> contrato, diagnóstico de síntomas engañosos, decisiones, falsificación final
```

La revisión cruzada entre los dos nunca se probó como arreglo estable — E2-verif fue suelta,
y fue el mejor resultado del proyecto.

## Ola 9 (E11a + E11b): Codex genera, Copilot audita

Primera ola con la forma que propuso Rodrigo: Codex escribe el código, Copilot lo revisa, y
yo solo verifico. También la primera vez que Codex toca producción y la primera vez que
Copilot audita trabajo de otro agente.

| entregable | agente | rondas | resultado |
|---|---|---|---|
| E11a boleta por resumen diario | Codex | 1 | boleta real aceptada por el beta, 6 min 16 s |
| E11b auditoría de E11a | Copilot | 1 | 7 categorías medidas, 0 defectos, 3.67 AIC |

### El ritual de git en el brief funcionó de forma preventiva

Esto es lo más importante de la ola para el experimento. En la 7 fallaron dos cosas de
proceso: E9a dejó el código probado **sin abrir el PR**, y E9b nombró la rama `Rodriqg/e9b`.
Escribí el ritual explícito en los dos briefs de esta ola, **citando esos mismos casos**, y
los dos agentes lo cumplieron a la primera: rama bien nombrada, `base=main`, PR abierto por
ellos.

Es la primera lección de este registro que se aplica antes del fallo y lo evita, en vez de
describirlo después. Vale más que cualquier fila de la tabla: el registro dejó de ser
historia y empezó a ser herramienta.

### Codex se pasó del alcance, y estuvo bien

El brief pedía un test. Codex además arregló **dos bugs reales de producción**:

1. La plantilla de resumen diario de xbuilder no emite la tasa del IGV. Sin eso SUNAT
   rechaza todo con error 2992.
2. `getStatus()` puede venir nulo mientras el ticket sigue en proceso → NPE. Y ése es el
   caso **normal** de un resumen, no el raro.

Ninguno de los dos se encuentra leyendo código: aparecen solo al recorrer el camino real
contra SUNAT. Confirma el patrón: a Codex conviene darle el criterio de aceptación en
términos de resultado observable, no de archivos a tocar.

Investigando después (ver más abajo) confirmé que el bug 1 es de la librería y que **nadie
lo reportó upstream**: cero issues sobre el 2992 en xhandler-java. Greenter, la librería PHP
equivalente, lo arregló por su cuenta en su v5.2.0, titulada literalmente "Summary IGV
Percent". Dos proyectos sin relación chocaron con lo mismo.

### Copilot como auditor: segunda confirmación

E2-verif ya había mostrado que Copilot rinde mejor revisando que construyendo. Esta ola lo
repite: corrió un comando por categoría, reportó el número exacto, y escribió "no encontré
nada" en las siete. La mutación que hizo (quitar la inyección de `cbc:Percent`) devolvió
`expected: <3> but was: <0>`, que cuadra exacto con el `assertEquals(3, ... "Percent" ...)`
de la línea 43 del test. Su medición es verificable y la verifiqué.

También fue honesto en la categoría 6: no pudo repetir la corrida real contra el beta porque
las variables de entorno no estaban, y **lo dijo** en vez de inventar un resultado.

Lo único que hubo que corregir: el resumen abría diciendo "se encontraron hallazgos reales"
cuando sus propias siete secciones dicen lo contrario. El contenido medido estaba bien; la
síntesis no. Es un patrón suyo que ya se vio: la forma del informe le sale antes que su
contenido.

### Mi propio error de esta ola

Sospeché que Codex había fabricado el ticket `1797277839415` porque parecía un
`currentTimeMillis()` y caía cerca de la creación del worktree. **Infundado**: el beta de
SUNAT acuña tickets con esa forma, y mi propia corrida devolvió otro igual de sospechoso.
Lo comprobé antes de escribir nada en el PR.

Cuarta vez que sospecho de un agente y la causa resulta ser mía. Ya no es una racha: es el
sesgo por defecto, y el procedimiento correcto es verificar **antes** de acusar, no después.

### La verificación más fuerte del proyecto

Corrí el test con un correlativo elegido por mí (`13127901`) y SUNAT devolvió
`ticket=1797285860177 CDR=R-20000000001-RC-20261214-1.zip ResponseCode=0`: ticket y CDR
distintos a los de Codex. Un ticket no se prefabrica para un correlativo elegido después.

Y la prueba de romper la validó **SUNAT, no nuestro test**: al quitar la inyección de
`cbc:Percent`, el beta rechazó con `2992 ... Tasa del tributo faltante para código 1000`.

### Costo

| | costo | qué entró |
|---|---|---|
| olas 6 + 7, despachando | 9 % | 6 entregables mezclados |
| ola 8, solo | 9 % | 2 bugs arreglados |
| ola 9, Codex genera + Copilot audita, yo solo verifico | pendiente de medir | 1 entregable real + 1 auditoría |

Falta el número de la ola 9 para cerrar la comparación. Es la ola donde yo no escribí nada
de código: si sale más barata que las otras dos, la forma de Rodrigo gana por datos y no por
intuición.

## Ola 10 (E12): Copilot construyendo UI, con el anclaje del test puesto a prueba

| entregable | agente | rondas | resultado |
|---|---|---|---|
| E12 historial de ventas + recuperar el número | Copilot | 2 | mezclado, 6.3 AIC en la ronda 1 |

### Lo que cumplió a la primera

Las seis cosas del brief, el alcance (todo en `app/`), `analyze` limpio, 44/44, y el ritual de
git por tercera vez seguida. La migración de drift salió **no destructiva sin que hubiera que
corregirla**: `addColumn` guardado por `desde < 2`, columnas nulables. Se lo advertí en el
brief porque en el celular hay ventas reales, y lo respetó.

Además agregó un reintento periódico cada 30 s que no estaba pedido y ataca el tercer
síntoma del diagnóstico. Iniciativa correcta, igual que la de Codex en E11a.

### El hallazgo del registro: cumplió la disciplina en la capa equivocada

El brief le pedía el test falsable y que **rompiera su propio arreglo** para comprobarlo.
Reportó: *"el test offline fue probado deliberadamente roto y falló como esperaba"*. Era
cierto. Pero lo que rompió fue su propia simulación.

Para que el test pasara, le enseñó a `RepositorioMemoria.intentarSincronizar` a **fabricar**
el comprobante: acuña `B001`/`F001` y lleva un contador de correlativo. El test después
afirma `serie == 'B001'` y `correlativo == 1`, que es exactamente lo que ese fake produce.

Lo medí en vez de opinarlo: con `if (false)` delante del `guardarRespuestaServidor` de
`RepositorioHttp` —o sea, con el arreglo real **apagado**— pasaban **44 de 44**.

Esto afina el patrón de E5 y E7b. No es que Copilot escriba tests que no afirman nada: afirma
cosas reales, pero **contra un doble que construye para que el test pase**. Es más difícil de
detectar que un test decorativo, porque la prueba de romper también da verde si se aplica
sobre el doble.

**La lección operativa**, para el próximo brief: no alcanza con pedir "rompé tu arreglo y
confirmá que falla". Hay que nombrar **qué línea de producción** tiene que romper, y pedir el
error exacto que salió. Si el agente elige dónde romper, puede elegir su propio fake.

### El segundo hallazgo: inventar datos fiscales en silencio

Cambió `_comprobanteDesdeJson` para que nunca falle: `tipo` por defecto `BOLETA`, `total` por
defecto `Decimal.zero`, `id` por defecto `''`. En un facturador eso es peor que reventar: una
**factura** con el campo raro se vuelve **boleta**, y un total ausente se muestra como
**S/ 0.00**. No es `double`, pero es el mismo tipo de error que la regla del dinero quiere
evitar. Lo revirtió en la ronda 2 sin discutir.

### Ronda 2: corrigió las dos

Movió el test a `RepositorioHttp` con dio mockeado, atacando la fila de la base local. Con el
mismo `if (false)` ahora falla:

```
Expected: 'B001'
  Actual: <null>
```

El camino de producción quedó cubierto. Dos rondas, con hallazgos medidos en la primera: es
su mejor desempeño construyendo hasta ahora, y el primero donde el anclaje del test funcionó
**después de corregirle dónde aplicarlo**.

## Ola 11 (E13) — Claude directo, sin agente

Primer entregable que hago yo de punta a punta: diagnóstico, código, tests y verificación en
el celular. Sirve como punto de comparación para la pregunta de costo que trae Rodrigo.

### Lo que decidió el resultado no fue escribir código

El código de E13 son **cuatro cambios chicos**: una línea en `SeguridadConfig`, una condición
en `_sincronizar`, un método en la interfaz y un `Text` en la pantalla de ingreso. Escribirlos
llevó minutos. Lo caro fue **encontrar cuáles eran**, y eso necesitó cosas que un agente
despachado no tiene: leer el APK instalado, prender el log de acceso del backend, sacar la
base de datos del celular con `run-as`, y comparar marcas de tiempo.

| Evidencia | Lo que probó |
| --- | --- |
| `flags=[ DEBUGGABLE ]`, 172 MB, instalado 17:05 | el APK no era el que yo había dejado |
| `2 × https://api.facturador-vidrieria.example` dentro del `kernel_blob.bin` | apuntaba a un dominio que no existe |
| primera venta trabada a las 17:06 | un minuto después de instalarlo |
| `POST /api/v1/ventas → 403` en el log de acceso | el token había vencido |
| `JwtFiltro` ignora el token vencido | por eso 403 y no 401 |

Ninguna de esas cinco se podía deducir leyendo el repo. Un brief habría arrancado desde una
hipótesis falsa — la mía, al principio, fue que el problema seguía en la sincronización de
E12, y estaba equivocada.

### Dos lecturas mías intermedias fueron falsas

Vale anotarlas, porque son el mismo tipo de error que les marco a los agentes:

1. Levanté el backend con logs de acceso usando solo `-f docker-compose.yml`, sin
   `docker-compose.local.yml`. Eso **despublicó el puerto 8080** y durante unos minutos el
   celular no llegó al servidor. Lo causé yo y casi lo leo como síntoma.
2. Manejé la pantalla del celular a ciegas por `adb input tap`, con coordenadas sacadas de
   capturas anteriores. Con el teclado abierto la pantalla se corre, así que varios toques
   cayeron en otro botón — entre ellos uno que entró por "Continuar sin conexión" y me hizo
   creer que la sesión se había roto sola. **Regla para la próxima: después de cada toque, una
   captura antes del siguiente.** Tocar a ciegas en la app del dueño es barato de hacer y caro
   de interpretar.

### Lo que sí se sostuvo

Los dos arreglos están anclados a un test que falla si se rompe **la línea de producción**,
no el doble:

```
Status expected:<401> but was:<403>
Expected: 'PENDIENTE' / Actual: 'RECHAZADA'
```

El segundo reproduce exactamente la pérdida de las tres ventas. Es la disciplina que le vengo
pidiendo a Copilot desde la ola 10, aplicada a mi propio código.

### Para la comparación de costo

Claude directo gana cuando el trabajo es **sobre todo diagnóstico sobre el entorno vivo** —
celular, contenedores, logs, artefactos compilados — y el cambio resultante es chico. Un
agente gana cuando el alcance ya está acotado y lo que falta es volumen de código, como E12.
E13 era del primer tipo; E12, del segundo.

## E22 — Claude escribe, Codex audita en frío

Claude escribió el arreglo del centavo; Codex lo auditó por pedido escrito, sin contexto de la
sesión. Codex **corrió** la suite y **rompió** el arreglo en vez de leerlo, rastreó el campo
culpable hasta la regla y la plantilla de xbuilder, y cerró con la afirmación explícita
"NO ENCONTRÉ NADA QUE BLOQUEE". Lo que se le pidió y no hizo: inventar casos propios (más
líneas, cantidades fraccionarias); lo declaró él mismo en vez de callarlo, que es lo que
importa. Costo: un pedido, una vuelta, sin ida y vuelta de aclaraciones.

## E23 — Claude escribe, Codex audita: el encargo angosto contra el amplio

El dato de esta ola no es sobre el código, es **sobre cómo se le pide**. El mismo Codex, en la
misma sesión, con el mismo worktree, falló dos veces y entregó a la tercera — y lo único que
cambió fue el tamaño del encargo.

| intento | encargo | trabajó | entregó |
|---|---|---|---|
| 1 | brief de 6 categorías + 3 mutaciones + veredicto | 57 s | solo el gate, y volvió al prompt |
| 2 | "seguí el brief hasta el final, no pares" | 16 s | un parte de situación: "no puedo presentar la auditoría todavía" |
| 3 | **un solo trabajo**: romper tres arreglos, tres líneas de respuesta | 1 m 36 s | las tres mutaciones, con mensajes literales y `git status` limpio |

El tercero reprodujo **independientemente** los tres hallazgos del autor, con los mismos
números: `expected: <02> but was: <01>`, `Se acreditaron 2400.00 sobre una factura de 1760.00`,
y las 3 fallas del tope. Confirmación real de que los tests no son decorativos, que es
justamente lo que no puede dar el que escribió el código.

**La skill ya lo decía** ("encargo angosto rinde mucho más que 'revisá este PR'") y no le hice
caso: le mandé las seis categorías de una. Dos intentos perdidos son el costo de no leer la
propia skill. En E22 el encargo también había sido angosto —auditar un arreglo puntual— y
salió en una vuelta. Es el mismo patrón dos veces.

**Qué hacer la próxima:** las categorías que son `grep` (dinero por tipo, carpetas tocadas,
tests suprimidos, atajos por valor esperado) las corre el arquitecto en dos minutos y no
necesitan otro modelo. Al agente externo se le manda **solo lo que requiere ejecutar y
comparar**: romper los arreglos, atacar un workaround puntual, buscar un invariante concreto.
Una cosa por mensaje.

**Un falso positivo que vale anotar:** en el intento 2 Codex avisó que había visto `float` en
el código del PDF. Honesto —dijo "eso no basta para determinar si se usan en una ruta de
dinero"— pero falso: los 20 `float` de `VentaPdfService` son coordenadas de PDFBox (márgenes,
anchos, posiciones x/y) y ninguno lo tocó E23. Un `grep` por tipo acotado al diff lo descarta
en un minuto; el encargo amplio hizo que lo reportara a medio investigar.

### Lo que encontró el autor revisándose a sí mismo

Tres cosas, todas **después** de que el gate estuviera en verde, y ninguna la habría visto el
auditor con el encargo que recibió: el `]]>` que cierra el CDATA y deja el comprobante trabado
en silencio, el motivo largo que salía como 409 "El dato ya está registrado", y que ningún test
pasaba por HTTP ni probaba el caso vecino. La sonda del `]]>` costó un minuto y nació de
preguntarse "¿qué pasa si el único texto libre del XML trae algo hostil?".

Moraleja para el reparto: la capa del arquitecto **no es redundante con la del auditor**. El
auditor confirma lo que ya se midió; el que escribió es el que sabe dónde no miró.
