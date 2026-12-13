# Pendientes de interfaz

Observaciones del dueño del negocio probando la app. No son hallazgos de revisión:
son de usar la app de verdad, que es la prueba que importa.

## De la primera prueba de E2 (2026-12-12)

### 1. No se puede retroceder — **resuelto en E5** (`198774e`)
Desde Clientes o Productos no hay forma de volver a Inicio: no aparece la flecha de atrás.

**Causa:** `inicio_page.dart` navega con `context.go('/clientes')`. En go_router, `go`
**reemplaza** la pila de rutas en vez de apilar, así que no queda nada que desapilar y
la `AppBar` no dibuja la flecha.

**Por qué importa más de lo que parece:** en Windows solo molesta, pero el objetivo es
Android, y ahí el botón físico de atrás desde Clientes **cierra la app** en vez de volver
a Inicio. Para alguien no técnico eso se siente como que la app se rompió.

**Arreglo (hecho):** `context.push()` en vez de `context.go()` para las rutas que cuelgan
de Inicio, con el test "desde Clientes se puede volver a Inicio" que lo fija.
Falta todavia probarlo en Android de verdad: el test corre en el entorno de pruebas de
Flutter, no con el boton fisico de atras.

### 2. Crear cliente / producto se ve apachurrado — **resuelto en E5** (`198774e`)
El formulario de "Nuevo cliente" y "Nuevo producto" sale en una hoja modal que en pantalla
de celular queda apretada. Se usa, pero incómodo.

**Arreglo (hecho):** la hoja ahora ocupa el 92% de la altura (`isScrollControlled` +
`useSafeArea`), con el titulo fijo arriba, el cuerpo con scroll y Guardar siempre visible
abajo. Falta que el dueno lo pruebe en el celular y diga si ya respira.

### 3. Dashboard en Inicio — **más adelante, no en v0**
Hoy Inicio es solo botones. La idea es que muestre algo útil de un vistazo.

Sin definir todavía qué. Candidatos a conversar cuando haya ventas reales que mostrar:
cuánto se vendió hoy, cuántos comprobantes se emitieron, si alguno quedó sin enviar a
SUNAT (eso último es lo que más vale: es el que avisa de un problema).

Depende de E4 (ventas en el backend) y E5 (flujo de venta), **que ya estan mezclados**,
asi que a partir de ahora se puede plantear.
