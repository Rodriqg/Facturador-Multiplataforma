# Probar el flujo completo desde el celular, en la red local

Para usar la app de verdad desde un celular **antes** de tener la VPS. El backend corre en
la PC de desarrollo y el celular le pega por IP, los dos en la misma red.

No reemplaza al despliegue de `docs/despliegue.md`: es el paso previo.

---

## Por qué hace falta una excepción de red

Android **no bloquea HTTP**: bloquea **HTTP en claro** (`http://`, sin cifrar), desde
Android 9, para apps que apuntan a API 28 o superior. Un `https://` nunca estuvo bloqueado
— por eso cualquier app que consume una API pública funciona sin configurar nada.

Acá el backend vive en la red local, sin dominio, así que no hay certificado posible y el
tráfico va en claro. La excepción está en:

    app/android/app/src/debug/res/xml/network_security_config.xml

y permite claro **solo** hacia la IP de la PC de desarrollo. Vive en `src/debug/` a
propósito: **la build de release no lo incluye**, así que un APK publicado no puede hablar
en claro con nada.

> No usar `android:usesCleartextTraffic="true"`. Eso lo habilita contra todo Internet, y por
> esta app viajan el token de sesión y datos de clientes.

---

## Pasos

### 1. Averiguar la IP de la PC en la red

```powershell
Get-NetIPAddress -AddressFamily IPv4 | Where-Object {
  $_.IPAddress -notlike '127.*' -and $_.IPAddress -notlike '169.254.*'
} | Select-Object IPAddress, InterfaceAlias, PrefixOrigin
```

Hay que elegir la del adaptador real (Ethernet o Wi-Fi). **Las de VirtualBox
(`192.168.56.x`), WSL (`172.19.x`) y Hyper-V (`172.29.x`) no sirven**: son redes virtuales
que el celular no ve.

Si esa IP no coincide con la que está en `network_security_config.xml`, hay que cambiarla
ahí y recompilar. Como la da el DHCP, puede cambiar al reiniciar el router; si el router
permite reservarla por MAC, conviene.

### 2. Levantar el backend, publicado en la red

```bash
docker compose --env-file despliegue/.env \
  -f despliegue/docker-compose.yml \
  -f despliegue/docker-compose.local.yml up -d
```

El override `docker-compose.local.yml` hace dos cosas: publica el backend en el `8080` de la
PC, y **apaga Caddy**, que en una red local no aporta nada.

`despliegue/.env` está ignorado por git. Hay que crearlo a partir de `.env.example`.

### 3. Abrir el puerto en el firewall de Windows

En PowerShell **como administrador**:

```powershell
New-NetFirewallRule -DisplayName "Facturador backend LAN (8080)" `
  -Direction Inbound -Action Allow -Protocol TCP -LocalPort 8080 `
  -Profile Private -RemoteAddress LocalSubnet
```

`-Profile Private -RemoteAddress LocalSubnet` lo limita a la red local. **Esto es lo que más
veces falla**, y falla en silencio: el backend responde bien desde la PC y el celular no
recibe nada.

Para comprobar que escucha hacia afuera, desde la PC:

```bash
curl -o /dev/null -w "%{http_code}\n" http://<IP-DE-LA-PC>:8080/api/v1/clientes
```

Un **401** es el resultado correcto: significa que llegó y pidió autenticación.
Hasta E13 devolvía **403**, que es el código de "te conozco y no te alcanza el
permiso" — y por eso la app marcaba la venta como rechazada en vez de reintentar.
Si hoy ves un 403 acá, algo volvió atrás.

### 4. Compilar el APK apuntando a esa IP

```bash
cd app
flutter build apk --release --dart-define=API_URL=http://<IP-DE-LA-PC>:8080/api/v1
```

Queda en `app/build/app/outputs/flutter-apk/app-release.apk` (~57 MB).

### Va en `--release`, y esto cuesta una hora si no se sabe

**`--dart-define` no se aplica al kernel de una compilación de `--debug`.** El APK de debug
sale con el `defaultValue` de `String.fromEnvironment`, o sea apuntando a la URL de ejemplo,
que no resuelve. La app entonces muestra **"sin conexión"** y no carga nada, y parece un
problema de red, de firewall o de permisos — cuando en realidad nunca intentó hablar con la
PC.

Se comprueba mirando si la URL quedó dentro del binario:

```bash
# en release el codigo Dart esta en libapp.so
unzip -o -j app-release.apk "lib/arm64-v8a/libapp.so" -d L
grep -a -c "192.168" L/libapp.so      # tiene que dar 1 o mas
```

Si da **0**, el define no entró y no hay que buscar el problema en la red.

Por eso la excepción de red vive en `src/main/` y no en `src/debug/`: release no incluye el
source set de debug. Ver el pendiente 3 de `docs/pendientes-tecnicos.md`.

> Si falla con *"Building with plugins requires symlink support"*, falta activar el **Modo de
> desarrollador** de Windows (`start ms-settings:developers`). Pasa porque el proyecto usa
> plugins (`flutter_secure_storage`, `share_plus`, `sqlite3_flutter_libs`).

### 5. Instalarlo

Con el cable y depuración USB activada:

```bash
adb install -r app/build/app/outputs/flutter-apk/app-release.apk
```

O copiando el `.apk` al celular y abriéndolo desde el explorador de archivos, con
"instalar de fuentes desconocidas" habilitado para esa app.

---

## Datos de prueba

El backend arranca con el usuario admin de `ADMIN_USER` / `ADMIN_PASSWORD`. La base queda
vacía de productos y clientes; se cargan contra la API con el token del login
(`POST /api/v1/auth/login`).

Conviene cargar al menos un producto **por pie²** y uno **por unidad**, y un cliente con
**RUC** y otro con **DNI**, para poder probar factura y boleta.

---

## Qué se puede probar así, y qué no

**Sí:** el flujo entero de la app contra un backend real — login, clientes, productos, armar
una venta, los totales calculados por el backend, el PDF con QR y compartirlo por WhatsApp.

**No:** la emisión real a SUNAT, si `SUNAT_EMISION_ADAPTER=falsa`. Para eso hay que ponerlo
en `sunat` y tener el certificado. Con `falsa` no sale nada hacia afuera, que es lo que se
quiere mientras se prueba la interfaz.

**Tampoco:** nada que dependa de la IP pública, porque no hay. Eso es `docs/despliegue.md`.

---

## Diagnosticar cuando el celular "no tiene conexión"

En orden, de lo más barato a lo más caro. Los dos primeros descartan la red entera:

```bash
# 1. el celular llega a la PC?
adb shell "ping -c 2 192.168.0.203"

# 2. el puerto responde? (Android no trae curl; nc -z tampoco funciona)
adb shell "printf 'GET /api/v1/clientes HTTP/1.0\r\n\r\n' | nc -w 4 192.168.0.203 8080"
#    un 401 es CORRECTO: llegó y pidió autenticación

# 3. el APK tiene permiso de red?
adb shell "dumpsys package pe.vidrieria.facturador | grep -i internet"

# 4. la URL correcta quedo adentro del APK?
grep -a -c "192.168" libapp.so
```

**Nota sobre el paso 2:** `nc -z` no existe en el `nc` de Android y devuelve un error de
opción que se parece a "puerto cerrado". No sirve como prueba.

**Nota sobre el firewall:** si la red de Windows está catalogada como `Public`, una regla
creada con `-Profile Private` **no aplica**. Se ve con `Get-NetConnectionProfile`. Aun así,
convien comprobar con el paso 2 antes de tocar nada: en esta máquina la red figuraba como
`Public` y el tráfico pasaba igual.
