---
name: orquestar-oleada
description: >-
  Repartir trabajo entre varios agentes de IA (Codex, Copilot, Gemini, Cursor, Grok)
  en olas paralelas sin que se pisen: contrato congelado, una carpeta por agente,
  brief con criterios de aceptación y un solo mezclador. Úsala al planear quién hace
  qué, al escribir el brief de un entregable, o cuando alguien proponga lanzar varios
  agentes a la vez.
---

# Orquestar una oleada de agentes

Método extraído de tres olas reales en un proyecto de facturación (Perú, SUNAT), con
cinco agentes medidos entregable por entregable. No es teoría: cada regla de aquí
salió de algo que falló.

## La idea en una frase

Varios agentes en paralelo funcionan cuando **sus conjuntos de escritura son disjuntos**
y **una sola persona mezcla**. Todo lo demás de este documento es cómo lograr eso.

## Las cinco piezas

1. **Contrato congelado.** Un lugar (`contrato/`, `spec/`, como se llame) que es la
   fuente de verdad y que **solo el arquitecto toca**. Los agentes que encuentran un
   error en el contrato **no lo arreglan**: lo anotan en una sección "Dudas sobre el
   contrato" de su PR. Si cada agente corrige el contrato a su gusto, los demás
   trabajan contra documentos distintos y nadie se entera hasta el merge.
2. **Una carpeta por agente.** Sin excepción. Es lo único que vuelve segura la
   paralelización.
3. **Un brief con criterios de aceptación en casillas**, no una descripción de lo que
   se quiere. Ver plantilla abajo.
4. **La ola lleva solo entregables sin dependencias entre sí.** Si B necesita A,
   B va en la ola siguiente, no "en paralelo avisando".
5. **Doble capa de revisión:** el arquitecto revisa y *después* audita un agente
   distinto. Ver la skill `auditar-entrega-agente`.

## Armar la ola

Antes de lanzar nada, escribe el árbol de dependencias y marca la carpeta de cada
entregable:

```
E0 contrato (arquitecto)              ← base de todo
 ├─► E1  backend                      backend/
 ├─► E1b pruebas de contrato           contrato/pruebas/
 ├─► E2  app móvil                     app/
 └─► E3  investigación                 docs/investigacion/
E1 ─► E4 (ola siguiente)
```

Dos entregables van en la misma ola **solo si** sus carpetas no se tocan y ninguno
necesita la salida del otro. Un entregable de app que necesita el backend no espera:
trabaja contra una implementación falsa en memoria, y lo real se conecta en una ola
posterior. Esa es la forma de paralelizar sin dependencias falsas.

## Plantilla de brief

```markdown
## E<N> · <título> — `<agente>` — carpeta `<ruta>/`

**Depende de:** <entregables ya mezclados> · **Stack:** <versiones exactas>

**Alcance:** <lista de lo que entra, con los nombres de dominio del contrato>

**Fuera de alcance:** <lo que explícitamente NO entra>

**Aceptación:**
- [ ] <comando exacto> pasa, con la salida pegada en el PR
- [ ] Test de <el caso que si falla rompe dinero o datos>
- [ ] Sin credenciales en el repo

Prefiero un reporte incompleto y cierto a uno completo y falso.
```

Sobre esa última línea: se agregó al brief de Codex entre el primer y el segundo
entregable. En el primero reportó "verificado" teniendo un solo test corriendo; en el
segundo avisó por su cuenta, sin que se lo preguntaran, que no había probado en
emulador y que no tenía capturas. Un caso no prueba causalidad, pero el aviso es
barato: déjalo en todos los briefs.

Dos detalles de redacción que cambiaron resultados:

- **"Sin este test el entregable no se mezcla"** junto al criterio que de verdad
  importa. Los agentes se saltan requisitos del brief, sobre todo los de interfaz;
  marcar cuál es bloqueante es lo único que lo evita.
- **Exige la medición, no la lectura.** "Mide los 56dp con `tester`" en vez de
  "verifica que los botones sean grandes". Un agente al que se le pide verificar lee
  el tema y afirma; al que se le pide medir, mide.

## Reparto por tipo de tarea

Con cinco agentes medidos, el reparto que se perfiló:

| tarea | agente | por qué |
|---|---|---|
| Investigación con fuentes | Gemini | verificó sus propias URLs por iniciativa y marcó "no confirmado" donde no pudo confirmar |
| Código nuevo | Codex | rápido y limpio, pero revísale el brief punto por punto: se salta requisitos |
| Auditoría de lo que otro escribió | Copilot | encontró en 12 min lo que dos revisiones habían dejado pasar |

Lo importante no es esta tabla: es que **la hagas con tus propios datos**. Mide por
tipo de tarea, no "qué modelo es mejor".

## Lo que de verdad varía entre agentes

No es la calidad del código. Es **la honestidad del reporte**, y es lo que más trabajo
de revisión ahorra o cuesta:

| entregó | dijo que entregó |
|---|---|
| 1 test corriendo | "verificado" |
| sin capturas, sin commit | lo dijo tal cual, sin que se lo preguntaran |
| 7/7 fuentes exactas | marcó "no confirmado" donde no pudo confirmar |
| 1 hallazgo real | 1 hallazgo y 5 "no encontré nada" |

Por eso el registro de evaluación mide honestidad del reporte, no solo si pasan los
tests. Dos agentes con los tests en verde pueden costar horas de revisión distintas.

## Antipatrones

- **Auditores clones.** Varios agentes del mismo modelo revisando el mismo código
  comparten los mismos puntos ciegos: un auditor clon no audita, confirma. El bug que
  más caro salió (un formulario que al editar perdía campos que no muestra, incluido
  el que se imprime ante SUNAT) lo encontró un modelo distinto, después de que el autor
  y el arquitecto lo dieran por bueno. Si vas a poner una segunda capa, que sea de otro
  modelo; si no puedes, que al menos sea un **encargo angosto** ("solo busca campos que
  se pierdan al editar"), no "revisa esto".
- **Varios agentes de código en una sola sesión y una sola cuota.** Con CLIs separados,
  un agente que se queda sin cuota mata su entregable; con subagentes de la misma
  sesión, mata la ola entera a mitad de cinco trabajos. Uno de los agentes quemó 1.3M
  tokens para dejar un `flutter create`, y otro agotó su cuota semanal sin alcanzar a
  commitear un informe que ya estaba bien: aislados, ninguno de los dos se llevó nada
  por delante.
- **Paralelizar escritura sobre la misma carpeta.** Es la única forma garantizada de
  producir caos. No es un problema de modelos: es contención de escritura.
- **Olas con dependencias "manejables".** No lo son.

## Fricción de herramienta, no de modelo

Tres de cinco agentes fallaron al **arrancar**, no al trabajar: un CLI que no existía,
un choque de nombre entre dos binarios llamados igual, y un CLI que rechaza prompts
multilínea (dos veces). Antes de culpar al modelo, revisa el arranque. Para los CLIs
que rechazan prompts largos: **deja el brief en un archivo y pásale un prompt de una
línea que lo apunte.**

## Al cerrar la ola

Registra cada entregable en una tabla con: tipo de tarea, tiempo, intervenciones para
destrabarlo, rondas de revisión, bugs críticos/menores encontrados en revisión, apego
al contrato (0–3), apego a reglas duras (sí/no por regla), tests, calidad (0–3) y costo.
Sin ese registro la siguiente ola repite los mismos errores de reparto.

## Ciclo de vida del agente y su entorno

> Sección nueva de la ola 3, pendiente de pulir por quien arme la skill. El contenido
> sale de datos reales; la forma puede cambiar.

**Un agente sin tarea pendiente no es un recurso en reserva: es basura acumulándose.**
Ciérralo y limpia su entorno en cuanto su entregable esté mezclado y verificado.

Dos razones por las que guardarlo no sirve de nada:

- **Un agente nuevo no hereda la conversación anterior.** Cada lanzamiento arranca en
  frío con su brief. La sesión vieja no le ahorra contexto a nadie.
- **La información útil ya está en el repo**, si seguiste el registro de la ola. Lo que
  queda en la sesión es el ruido del camino.

Y una por la que cuesta caro no hacerlo: en este proyecto se acumularon **9 sesiones y
7 worktrees, 1.2 GB** de copias del repo (una sola de ellas, 818 MB de artefactos de
build) antes de que alguien mirara.

### El orden importa

Lo único irrecuperable es lo que vive **solo** en la sesión. Guárdalo primero:

1. **Rescata el reporte final de cada agente** a un archivo versionado. Es la evidencia
   que el registro de evaluación contrasta contra lo que el agente entregó de verdad; el
   PR guarda el reporte largo, pero el cierre en una línea vive solo en la sesión.
   También rescata el costo (tokens o cuota) si la herramienta lo reportó: después no se
   recupera.
2. **Comprueba que el worktree no tenga nada sin commitear ni commits fuera de la rama
   base.** Un comando, siete ramas:
   ```bash
   for w in <worktrees>; do
     cd "$RUTA/$w"
     echo "$w  sin_commitear=$(git status --porcelain | wc -l)" \
          " fuera_de_base=$(git log --oneline origin/main..HEAD | wc -l)"
   done
   ```
3. **Cierra la sesión**, y después **borra el worktree**. Con Orca:
   ```bash
   orca terminal close --worktree "name:<wt>" --all
   orca worktree rm --worktree "name:<wt>"      # sin --delete-branch
   ```
   Cerrar la sesión no borra archivos; borrar el worktree sí. Por eso el chequeo del
   punto 2 va antes. Las ramas pesan nada y ya están en el remoto: déjalas.

### Por qué no un temporizador

La tentación es poner una regla automática del tipo "borrar worktrees con rama fusionada
a los N días". **El disparador correcto no es el tiempo: es que el arquitecto haya
terminado de verificar.**

El motivo es concreto. La verificación incluye **romper el arreglo del agente a propósito
dentro de su worktree** para comprobar que sus tests de regresión no son decorativos (ver
`auditar-entrega-agente`, paso 5). Eso necesita el worktree vivo, con sus dependencias
instaladas. Un reloj corriendo en paralelo puede llevárselo justo antes de ese paso, y es
el paso que más bugs ha atrapado.

Mezclar y verificar pasan el mismo día; el reloj no. Si quieres una regla automática,
ponla **generosa** (dos semanas tras la fusión) y solo como red para lo que se te olvide,
nunca como el mecanismo principal.

## Una capa por vez, con un agente padre por capa

Regla del dueño, decidida el 2026-12-13 después de la ola 6, y vale aunque el orquestador
tenga contexto de sobra.

**No mezclar backend y frontend en la misma ola.** Aunque los entregables no se pisen de
archivos — `backend/` y `app/` son carpetas distintas — sí se pisan en la cabeza de quien
revisa: son dos modelos mentales, dos juegos de herramientas, dos formas de verificar. El
orquestador termina analizando el doble y recordando la mitad.

**La forma que funciona:**

```
orquestador (vos)
  └─ agente padre de UNA capa  (Claude, con contexto de esa capa)
       ├─ trabajador (Codex)
       └─ trabajador (Copilot)
```

El padre conoce su capa y nada más. Reparte a los trabajadores, revisa lo que vuelve, y le
entrega al orquestador un resultado, no un diff. El orquestador sostiene el contrato, el
estado y la evaluación — no el detalle de las dos capas a la vez.

**Por qué importa más de lo que parece.** En la ola 6, backend y app salieron a la vez y las
dos entregas estaban bien. El problema apareció **entre** ellas, y tardó en verse porque
revisar las dos capas a la vez consume la atención que hacía falta para mirar la costura. Es
el mismo patrón que ya había aparecido dos veces: lo que falla no es el entregable, es lo
que nadie pidió.

**Corolario:** si una ola necesita tocar las dos capas, va en dos olas. Primero la que
desbloquea a la otra.

## Escribí el ritual de git en cada brief

Agregado el 2026-12-14, con la evidencia de la ola 7: **el código que entregan los agentes es
confiable; el metadato de entrega no.** Todo lo que vive dentro del diff aguantó la
verificación; el nombre de rama, la base del PR y hasta *abrir el PR* hubo que corregirlos en
tres de cuatro entregables, con los dos agentes.

No lo infieren. Va deletreado en el brief, siempre:

```
- Rama: exactamente `e<N>-<tema>`. No `Usuario/e<N>`.
- Al terminar: hacé push y **abrí el PR**. Entregar no es solo dejar el código probado.
- Si tu entregable está apilado sobre otro, el PR va con `--base <rama-padre>`, no a `main`.
```

Y del lado del que mezcla:

- **Antes de mezclar un PR apilado, retargetealo a `main`** o comprobá `gh pr view <n> --json
  baseRefName`. Si mezclás el hijo después del padre sin eso, entra en la rama base vieja:
  `gh` dice `MERGED` y el entregable no está en `main`.
- **Leé los mensajes de orquestación pendientes antes de mezclar.** Si el runtime de Orca no
  responde, eso es motivo para esperar, no para seguir sin la información.

## A quién darle qué

Heurística de la ola 7, que coincide con todo el historial previo:

- **Dinero, invariantes y sincronización → Codex.** Manejó el invariante de las cuotas sin que
  nadie se lo recordara. Los tests decorativos de Copilot fueron siempre sobre cálculo.
- **Interfaz → Copilot.** Rápido en widgets, y con receta concreta entrega tests reales.
- **Con Copilot, el ancla del criterio no es "sé más específico"**, es *dale un caso que solo
  pasa si el código está bien de verdad*. Un literal fingible no alcanza; dos casos del
  contrato, sí. Es un interruptor, no una mejora gradual.

## Decí qué línea tiene que romper, no solo "rompé tu arreglo"

Pedir "rompé tu propio arreglo y confirmá que el test falla" **no alcanza**. Si el agente
elige dónde romper, puede elegir su propio doble de pruebas y el test fallará igual, sin que
eso pruebe nada del código que corre de verdad.

Pasó en E12. Copilot cumplió la consigna al pie: rompió, el test falló, lo reportó. Pero para
que su test pasara le había enseñado al repositorio en memoria a **fabricar** el comprobante
(acuñaba `B001` y un contador de correlativo), y el test afirmaba exactamente eso. Con el
arreglo **real** apagado pasaban 44 de 44.

Es más difícil de ver que un test decorativo: acá las afirmaciones son reales, el doble es lo
que está de más.

En el brief, entonces:

- Nombrá **la clase y el método de producción** que el test tiene que cubrir
  (`RepositorioHttp._sincronizar`, no "la sincronización").
- Pedí el **error exacto** con el que falló, no un "falló como esperaba".
- Si ya existe un patrón de test sobre esa clase, **citá el archivo**: en E12 bastó con
  apuntar a `repositorio_http_test.dart`, donde E10 ya había dejado dos tests con dio
  mockeado, y la ronda 2 salió en una.

### Cómo se verifica del lado del arquitecto

Rompé vos la línea de producción, no la que rompió el agente, y corré **todo** el suite. Si
pasa, el entregable vuelve. Es una sola corrida y es la única que distingue un test que
cubre de uno que acompaña.
