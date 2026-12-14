# Estado del proyecto

Dónde quedó todo, para que una sesión nueva arranque sin releer el historial.
**Última actualización: 2026-12-13**, al cerrar la ola 6.

## En una línea

Diez entregables mezclados, seis olas cerradas. **La app y el backend ya están conectados**
(E8a) y el backend **se puede desplegar con HTTPS** (E8b). Antes de la ola 6 eran dos
circuitos que nunca se habían tocado.

El circuito de emisión funciona contra el entorno de pruebas de SUNAT: se emite una factura, SUNAT la acepta y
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
| E8a | conectar la app al backend por HTTP | Codex | #8 |
| E8b | despliegue con Docker, Caddy y HTTPS | Copilot | #7 |

Contrato en **v0.3.2**. Los ocho PR están MERGED; no hay ninguno abierto.

## Lo siguiente

No hay ola en curso. Lo que queda, por orden:

1. **Levantar la VPS y probar de verdad.** Es lo único que falta para que la app funcione
   fuera de la máquina de desarrollo. Seguí `docs/despliegue.md`; las dos trampas conocidas
   (el firewall de dos capas de Oracle y el volumen con la contraseña vieja) están
   documentadas ahí. Después, compilar la app con
   `flutter build apk --dart-define=API_URL=https://<tu-subdominio>/api/v1`.
2. **Emitir una boleta real contra el beta.** Solo se probó una factura (E7a). La boleta va
   por resumen diario, con ticket asíncrono, y es **lo que la tienda emite casi siempre**:
   o sea que el camino probado es el menos frecuente.
3. **El CDT y el usuario SOL** — trámite del dueño, no hay código que escribir. El
   certificado es gratuito hasta el 31/12/2027.
4. **El dashboard de Inicio** (punto 3 de `pendientes-ui.md`). Ya se puede: `REQUIERE_ATENCION`
   existe en el contrato y la app lo lee.
5. **Notas de crédito**, y **corregir un documento mal tipeado** (punto 2 de
   `pendientes-tecnicos.md`).
6. **Impresión térmica real.** Los formatos están hechos y testeados; nadie los imprimió ni
   escaneó el QR con un lector.

## Trampas del entorno, agregadas en la ola 6

- **`orca orchestration send` exige `--subject`.** Sin él falla, y si parseás mal el JSON de
  salida parece que el mensaje llegó cuando el agente quedó esperando en el prompt vacío.
- **Mezclá `main` en el worktree *después* del último commit de briefs**, no antes. Si no,
  un `git diff main..HEAD` muestra el brief viejo y parece que el agente tocó archivos
  ajenos.
- **`gemini` no tiene CLI instalado** en esta máquina; E3 se hizo por Antigravity. Y **Grok
  agotó su cuota**. Verificá disponibilidad antes de prometer un reparto.
- **El backend monta todo bajo `/api/v1`.** Un `curl` a `/auth/login` devuelve 403 sin
  cuerpo, que no se parece a "ruta equivocada".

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
