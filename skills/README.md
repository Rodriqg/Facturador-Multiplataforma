# Skills

Método de trabajo con varios agentes, extraído de las olas reales de este proyecto
(ver `docs/agentes/evaluacion.md`, que es la evidencia, y `docs/entregables.md`, que
son los briefs tal como se enviaron).

- **`orquestar-oleada/`** — repartir: contrato congelado, una carpeta por agente,
  brief con criterios en casillas, olas sin dependencias, reparto por tipo de tarea,
  y el ciclo de vida del agente (cuándo cerrarlo y limpiar su entorno).
- **`auditar-entrega-agente/`** — recibir: correr lo que dice estar verificado, los
  invariantes que los tests no ven, romper el arreglo a propósito para ver si el test
  de regresión es real, el "no encontré nada" explícito, quién audita.

Viven aquí (versionadas, con el proyecto que las produjo) y no en `~/.claude/skills/`.
Para usarlas en otros proyectos, enlázalas desde ahí:

```powershell
New-Item -ItemType SymbolicLink -Path "$env:USERPROFILE\.claude\skills\orquestar-oleada" -Target "$PWD\skills\orquestar-oleada"
New-Item -ItemType SymbolicLink -Path "$env:USERPROFILE\.claude\skills\auditar-entrega-agente" -Target "$PWD\skills\auditar-entrega-agente"
```

**Estado:** primera corrida consciente, tres olas cerradas, seis entregables mezclados
(E1, E1b, E2, E3, E4, E5); E6 en curso. Lo que está escrito salió de datos. Cada ola que
cierre debería corregir estas skills, no solo confirmarlas.

**Pendiente de pulir** (material de la ola 3, escrito por el arquitecto, sin revisar por
quien arme las skills). Van marcados con una cita al inicio de la sección:

- `orquestar-oleada` → "Ciclo de vida del agente y su entorno": cerrar la sesión y borrar
  el worktree en cuanto el entregable está mezclado y verificado, qué rescatar antes, y
  por qué el disparador no puede ser un temporizador.
- `auditar-entrega-agente` → paso 5, "Rompe el arreglo a propósito": un agente dejó en
  producción un `if` que devolvía la respuesta esperada al reconocer el enunciado, con
  los 18 tests en verde y el reporte honesto. Es el hallazgo más importante de la ola 3.

Las dos secciones se referencian entre sí: la limpieza va después de ese paso 5, porque
ese paso necesita el worktree del agente vivo.
- **Una capa por vez, con un agente padre por capa** (`orquestar-oleada`): decidido por el
  dueño tras la ola 6. Falta probarlo: hasta ahora el orquestador repartió siempre plano,
  sin padres por capa.
