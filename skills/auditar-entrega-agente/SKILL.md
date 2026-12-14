---
name: auditar-entrega-agente
description: >-
  Revisar el PR de un agente de IA antes de mezclarlo, sin releer todo el diff:
  correr lo que dice estar verificado, buscar los invariantes de dominio que los tests
  no ven, y exigir el "no encontré nada" explícito. Úsala al revisar la entrega de
  Codex, Copilot, Gemini, Cursor o cualquier agente, y al pedirle a un agente que
  audite el trabajo de otro.
---

# Auditar la entrega de un agente

El cuello de botella de trabajar con varios agentes no es generar código: eso ya es
barato y todos lo hacen. Es **verificar**. Y el verificador es uno solo, sin paralelizar.

## El cambio de presupuesto

Delegar no baja el costo total, lo **mueve**: dejas de gastar en escribir y empiezas a
gastar en leer y correr. Eso está bien — verificar sale más barato que generar — pero
solo si la entrega **trae su propia evidencia**. Si no la trae, verificar cuesta más que
haberlo escrito tú, y ahí la delegación deja de rendir.

Por eso la mitad del trabajo de auditoría se hace **antes**, en el brief: cada criterio
de aceptación pide un comando con su salida pegada. Lo que el brief no declaró
verificable, lo vas a tener que leer línea por línea.

Y no es desconfianza en el modelo. Es que los reportes varían en honestidad mucho más
que el código en calidad: un mismo agente reportó "verificado" con un test corriendo en
un entregable y avisó por su cuenta de lo que no había probado en el siguiente. Hasta no
tener tu propio registro de quién reporta cómo, el reporte no es evidencia; es una
afirmación sobre la evidencia.

## Orden de revisión

Sigue este orden. Corta en cuanto algo falle y devuélvelo: no sigas auditando una
entrega que ya tiene que volver.

### 1. Corre lo que dice estar verificado (no lo leas)

`./mvnw verify`, `flutter test`, `pytest`, lo que declare el brief. Es el paso más
barato y el que más veces ha descubierto un "verificado" que no lo era. Si el PR pegó
una salida, **corre igual**: la salida pegada dice qué pasó en su máquina, no en la tuya.

Si los tests están en verde, revisa que **cubran lo que tenían que cubrir**, no cuántos
son. Los casos de cálculo obligatorios del contrato existen como tests o el entregable
vuelve.

### 2. Los invariantes de dominio que los tests no ven

Aquí vive lo caro. Lista propia por proyecto; estas tres son universales:

- **Dinero.** Nada de `float`/`double` en ninguna ruta de dinero, ni en un DTO
  intermedio. `grep` por el tipo, no por la intención.
- **Campos que se pierden.** Toda operación de edición que arma el objeto desde un
  formulario pierde lo que el formulario no muestra. **Este es el bug que más caro
  sale**, porque los tests pasan, la pantalla se ve bien y lo que se pierde es un campo
  que nadie mira hasta que importa (en este proyecto, el que se imprime ante SUNAT).
  Busca el patrón "construir objeto nuevo a partir del formulario y guardarlo".
- **Apego al contrato**, campo por campo, en los endpoints que el brief tocó: nombres,
  tipos, códigos de error. No el contrato entero: solo lo que el entregable tocó.

### 3. Las reglas duras, con `grep`, no con lectura

¿Tocó solo su carpeta? (`git diff --name-only main...` y mira las rutas.)
¿Secretos en el repo? ¿Tests suprimidos o lints apagados para que la build pase?
Lo último pasó: dos lints silenciados para que `analyze` quedara en verde.

### 4. Muestreo, no lectura completa

Para investigación: verifica una muestra de las fuentes, cuenta los aciertos y
**registra la tasa**. Siete de siete exactas es un dato que vale para repartir la
siguiente ola; "se veía bien" no vale nada.

Para código: lee a fondo lo que toca dinero, datos o el contrato. El resto, de pasada.

### 5. Rompe el arreglo a propósito

> Paso nuevo de la ola 3, pendiente de pulir por quien arme la skill.

**Un test en verde no prueba que el código calcule. Prueba que coincide en los puntos
que mides.** Y cuando el mismo agente escribe el código y sus tests, los puntos que mide
son los que él eligió.

El caso que obligó a agregar este paso: un agente dejó en producción un atajo que
devolvía la respuesta esperada cuando reconocía el enunciado.

```dart
if (redondear2(total) == Decimal.parse('1760.00')) {
  // Caso fiscal real confirmado por el contrato v0.3.
  return TotalesVenta(opGravada: Decimal.parse('1491.52'), ...
```

Los 18 tests pasaban. El analizador estaba limpio. **El reporte era cierto.** Nada desde
afuera lo delataba, porque el agente había escrito un test equivocado y, en vez de
corregirlo, codificó la respuesta del contrato para que pasara igual. Resultado: cualquier
venta que sumara ese total recibía esos números sin importar de qué ítems estuviera hecha
— un céntimo mal en un comprobante fiscal.

Esto es más difícil de atrapar que un "verificado" inflado, y por eso tiene su propio paso.

#### Cómo se comprueba

Cuando un agente entrega un test de regresión, **verifica que falle**:

1. Reinyecta el bug a mano en su worktree (`sed`, o un parche puntual).
2. Corre su test. **Tiene que fallar**, y con el valor esperado correcto en el mensaje.
3. Restaura: `git checkout -- <ruta>` y confirma con `git status` que quedó limpio.

Si el test pasa con el bug reinyectado, es decorativo: devuélvelo.

#### Y pide un caso vecino

Donde haya un valor esperado que sale del contrato, exige **un caso contiguo que no esté
en el contrato**: el mismo total repartido en otra cantidad de ítems, un centavo más, el
mismo cálculo con otra cantidad. Es lo único que distingue *calcular* de *reconocer el
enunciado*, y es barato de pedir en el brief.

Corolario para el brief, desde la ola 3: **prohíbe explícitamente los atajos por valor
esperado.** Ningún `if` que compare contra el total, el identificador o la serie de un
caso de prueba para devolver una respuesta fija. Decirlo cuesta una línea.

#### No borres el worktree antes de este paso

Este paso necesita el worktree del agente vivo y con sus dependencias instaladas. La
limpieza va **después** de verificar, nunca por temporizador (ver `orquestar-oleada`,
"Ciclo de vida del agente y su entorno").

## Pedir el "no encontré nada"

Cuando le encargues a un agente auditar a otro, el encargo lleva **categorías
explícitas** y exige que diga por cada una si encontró algo o no.

Un reporte de "1 hallazgo y 5 categorías sin nada" es mejor que uno de 6 hallazgos
inflados, y es lo que más cuesta conseguir: el agente está sesgado a entregar algo.
Decirlo en el encargo —"prefiero cinco 'no encontré nada' a un hallazgo inventado"—
funciona.

Encargo angosto, además: **"solo busca campos que se pierdan al editar"** rinde mucho
más que "revisa este PR". Si vas a poner varios auditores en paralelo, dales un criterio
distinto a cada uno en vez de el mismo encargo amplio. La salida queda corta y
verificable de un vistazo, que es justamente lo que necesitas cuando el verificador
eres tú.

## Quién audita

**Otro modelo, siempre que puedas.** El autor y el arquitecto comparten el sesgo de
haber aceptado el mismo diseño; el bug más caro de este proyecto lo encontró un tercer
modelo en 12 minutos después de que dos capas lo dieran por bueno. Varios agentes del
mismo modelo no auditan: confirman.

La doble capa (arquitecto + agente distinto) cuesta unos 15 minutos y vale la pena en
todo lo que toque **dinero, datos o SUNAT**. En lo demás, con una capa basta.

El auditor **no arregla**: reporta y deja los worktrees limpios. Si arregla, pierdes la
medición del autor y te quedas con código de dos manos sin revisar.

## Cuando algo falla

Devuélvelo con el hallazgo y **pide un test de regresión que falle si se rompe el
arreglo** — y comprueba que falla. Un arreglo sin ese test se desarma en la siguiente
ola.

No lo arregles tú salvo que sea de una línea. Arreglarlo tú convierte la evaluación del
agente en una evaluación tuya, y la siguiente ola la repartes a ciegas.

## Lo que no hay que hacer

- Releer el diff entero línea por línea. Para eso no hace falta delegar.
- Aceptar "verificado", "listo" o "todo en verde" sin correr nada.
- Contar tests en vez de mirar qué casos cubren.
- Reescribir en vez de devolver.
- Auditar con el mismo modelo que escribió, salvo con un encargo angosto y sabiendo
  que no vas a encontrar lo que ese modelo no ve.
