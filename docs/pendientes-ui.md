# Pendientes de interfaz

Observaciones del dueño del negocio probando la app. No son hallazgos de revisión:
son de usar la app de verdad, que es la prueba que importa.

## De la primera prueba de E2 (2026-12-12)

### 1. No se puede retroceder — **bug, va en E5**
Desde Clientes o Productos no hay forma de volver a Inicio: no aparece la flecha de atrás.

**Causa:** `inicio_page.dart` navega con `context.go('/clientes')`. En go_router, `go`
**reemplaza** la pila de rutas en vez de apilar, así que no queda nada que desapilar y
la `AppBar` no dibuja la flecha.

**Por qué importa más de lo que parece:** en Windows solo molesta, pero el objetivo es
Android, y ahí el botón físico de atrás desde Clientes **cierra la app** en vez de volver
a Inicio. Para alguien no técnico eso se siente como que la app se rompió.

**Arreglo:** `context.push()` en vez de `context.go()` para las rutas que cuelgan de
Inicio, y un test que verifique que desde Clientes se puede volver.

### 2. Crear cliente / producto se ve apachurrado — va en E5
El formulario de "Nuevo cliente" y "Nuevo producto" sale en una hoja modal que en pantalla
de celular queda apretada. Se usa, pero incómodo.

**A evaluar en E5:** pantalla completa en vez de hoja modal cuando la pantalla es angosta,
o una hoja que ocupe toda la altura con scroll y el botón Guardar siempre visible.
Es el formulario que más se va a usar, así que conviene que respire.

### 3. Dashboard en Inicio — **más adelante, no en v0**
Hoy Inicio es solo botones. La idea es que muestre algo útil de un vistazo.

Sin definir todavía qué. Candidatos a conversar cuando haya ventas reales que mostrar:
cuánto se vendió hoy, cuántos comprobantes se emitieron, si alguno quedó sin enviar a
SUNAT (eso último es lo que más vale: es el que avisa de un problema).

Depende de E4 (ventas en el backend) y E5 (flujo de venta), así que no entra todavía.
