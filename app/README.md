# Facturador Vidriería

La app Flutter se conecta al backend HTTP definido en `../contrato/openapi.yaml`.
Configura la URL al compilar con `--dart-define=API_URL=https://<dominio>/api/v1`.
El valor de desarrollo por defecto usa un hostname HTTPS reservado y debe reemplazarse
por el dominio configurado para el backend.

```powershell
flutter pub get
flutter run --dart-define=API_URL=https://<dominio>/api/v1
```

La primera vez se inicia sesión con el usuario creado en el backend. El JWT se guarda
con `flutter_secure_storage`; al recibir un 401 la app borra la sesión y vuelve a pedir
credenciales. La app puede abrirse sin conexión desde la pantalla de inicio de sesión;
el catálogo sincronizado anteriormente queda disponible en caché local y las ventas
siguen guardándose en la cola Drift para enviarse al recuperar señal.

Verificación local:

```powershell
flutter analyze
flutter test
```
