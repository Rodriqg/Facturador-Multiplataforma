# Estado del proyecto

Dónde quedó todo, para que una sesión nueva arranque sin releer el historial.
**Última actualización: 2026-12-13**, al cerrar la ola 5.

## En una línea

Ocho entregables mezclados, cinco olas cerradas. **El circuito completo funciona de punta
a punta contra el entorno de pruebas de SUNAT**: se emite una factura, SUNAT la acepta y
devuelve su CDR, se genera el PDF con QR y se comparte por WhatsApp desde el celular.
Verificado el 2026-12-13 emitiendo `F001-13127741` contra el beta.

**Nada está en producción todavía**: falta el certificado real (CDT) y el RUC de la tienda.

## Qué está mezclado

| # | entregable | agente | PR |
|---|---|---|---|
| E0 | contrato (`contrato/`) | Claude | — |
| E1 | backend: clientes y productos | Codex | — |
| E1b | pruebas de contrato | Copilot | — |
| E2 | app: base, clientes, productos | Codex | #1 |
| E3 | investigación SUNAT | Gemini | — |
| E4 | backend: ventas, numeración, auth | Codex | #2 |
| E5 | app: nueva venta y offline | Copilot | #3 |
| E6 | adaptador de emisión a SUNAT beta | Codex | #4 |
| E7a | PDF con QR, emisión real, tope del poller | Codex | #6 |
| E7b | ver el comprobante y enviarlo por WhatsApp | Copilot | #5 |

Contrato en **v0.3.2**. Los seis PR están MERGED; no hay ninguno abierto.

## Lo siguiente

No hay ola en curso. Lo que queda, por orden de valor:

1. **El dashboard de Inicio** (punto 3 de `docs/pendientes-ui.md`). Ya se puede: el dato que
   más vale mostrar — un comprobante en `REQUIERE_ATENCION`, o sea **no informado a SUNAT
   con el plazo corriendo** — existe en el contrato desde v0.3.2 y la app ya lo lee.
2. **Producción.** Requiere dos cosas del dueño, no más código:
   - Tramitar el **CDT gratuito** de SUNAT (prorrogado hasta 31/12/2027) y crear un
     **usuario SOL secundario**.
   - Decidir si sigue la emisión directa (**S/ 0/mes**) o contrata un intermediario. El
     análisis está en `docs/investigacion/sunat-emision.md` §6, con el matiz que costó
     entender: un **PSE** sobre la ruta Del Contribuyente arma el mismo resumen diario que
     armamos nosotros; solo un **OSE** da envío individual con CDR inmediato, y serlo exige
     300 UIT de capital y carta fianza, así que es un proveedor a contratar, no una opción.
   Ahora que el circuito anda contra el beta, esta decisión **ya se puede tomar con datos**:
   el flujo del ticket resultó llevadero.
3. **Notas de crédito.** Fuera de v0, pero es lo primero que va a hacer falta de verdad:
   pasados los 7 días de la comunicación de baja, anular exige nota de crédito y hoy no
   existe en `TipoVenta`.
4. **Impresión térmica real.** Los formatos `TICKET_80` y `TICKET_58` están hechos y
   testeados, pero **nadie los imprimió todavía** ni escaneó el QR con un lector.

## Pendientes anotados

- `docs/pendientes-tecnicos.md` — el poller de emisión reintenta sin tope y no avisa a
  nadie; `intentos` se incrementa y nunca se lee. Con el plazo legal de 7 días corriendo,
  un resumen trabado son boletas que la tienda cree informadas y no lo están. **Va en E7.**
- `docs/pendientes-ui.md` — los puntos 1 y 2 se resolvieron en E5. Queda el **3: el
  dashboard de Inicio**, que ya se puede plantear porque E4 y E5 están mezclados. El dato
  que más vale mostrar ahí es justo el del pendiente técnico: "hay un comprobante sin
  enviar a SUNAT".

## Dónde está cada cosa

- `contrato/` — fuente de verdad. **Solo el arquitecto lo toca.**
- `docs/entregables.md` — los briefs tal como se enviaron, y las olas.
- `docs/agentes/evaluacion.md` — la comparación de agentes entregable por entregable.
  Es el segundo objetivo del proyecto, no un anexo.
- `docs/agentes/reportes-finales.md` — lo que dijo cada agente al cerrar, rescatado antes
  de borrar su sesión. Es la evidencia que `evaluacion.md` contrasta.
- `docs/investigacion/sunat-emision.md` — la investigación de E3, con fuentes.
- `skills/` — el método extraído (`orquestar-oleada`, `auditar-entrega-agente`). Dos
  secciones están marcadas como pendientes de pulir; las armaría otro agente.

## Trampas del entorno (cuestan una ronda cada una si se olvidan)

- **`JAVA_HOME`**: el del sistema ya apunta a `C:/Program Files/Java/jdk-21.0.13.1`, pero
  los procesos hijos de Orca pueden heredar el JDK 11 viejo. Si aparece
  `UnsupportedClassVersionError ... class file version 61.0`, es esto. Verificar con
  `java -version` antes de compilar, no asumir.
- **Docker**: los tests de integración usan Testcontainers y se **omiten en silencio**
  si Docker Desktop está apagado. Un `BUILD SUCCESS` con tests omitidos no es un
  entregable verificado: mirar siempre el número de `Skipped`. Testcontainers 2.0.5
  funciona bien con Docker 29, ya se comprobó.
- **`flutter test` en `app/`**: si pide Developer Mode, correr `flutter pub get` primero.
  Lo necesita drift para los symlinks en Windows.
- **CLI de Copilot**: rechaza prompts multilínea. Dejar el brief en un archivo fuera del
  repo y pasarle un prompt de una línea que lo apunte.
- **Sesiones de agente que se mueren solas**: pasó en E6 a mitad del trabajo. Los archivos
  quedan en el worktree, así que no se pierde nada, pero conviene **exigir commits
  tempranos en el brief**, no solo al final.

## Cómo se cierra un entregable

Rescatar → cerrar → borrar, en ese orden (está en `skills/orquestar-oleada`):

```bash
# 1. el reporte final del agente va a docs/agentes/reportes-finales.md
# 2. comprobar que el worktree esté limpio
# 3. cerrar y borrar
orca terminal close --worktree "name:<wt>" --all
orca worktree rm --worktree "name:<wt>"
```

Nunca por temporizador: la verificación incluye romper el arreglo del agente dentro de su
worktree para ver si sus tests son reales, y eso necesita el worktree vivo.
