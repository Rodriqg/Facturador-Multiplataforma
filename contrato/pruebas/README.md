# Pruebas de contrato E1b

Suite de pruebas con Python 3.12, pytest, requests y Schemathesis para verificar `/clientes` y `/productos` contra `openapi.yaml`.

## Instalación

Desde la raíz del repositorio:

```powershell
py -3.12 -m venv contrato\pruebas\.venv
contrato\pruebas\.venv\Scripts\python.exe -m pip install -r contrato\pruebas\requirements.txt
```

El entorno `.venv` está dentro de la carpeta permitida.

## Ejecutar contra el mock Prism

Terminal 1:

```powershell
npx @stoplight/prism-cli mock contrato/openapi.yaml --host 127.0.0.1 --port 4010
```

Terminal 2:

```powershell
$env:BASE_URL = "http://127.0.0.1:4010"
contrato\pruebas\.venv\Scripts\python.exe -m pytest contrato\pruebas -v
```

Las pruebas marcadas `backend_real` se omiten automáticamente contra Prism.

## Ejecutar contra un backend real

```powershell
$env:BASE_URL = "http://127.0.0.1:8080/api/v1"
# Opcional si el backend exige autorización:
$env:API_TOKEN = "<token-de-prueba>"
contrato\pruebas\.venv\Scripts\python.exe -m pytest contrato\pruebas -v --backend-real
```

El backend real debe tener datos de prueba aislados y aplicar el contrato sin alterar el repositorio.

## Cobertura

- Pruebas generadas por Schemathesis para operaciones de clientes y productos.
- Escenarios manuales de paginación y búsqueda.
- Crear → leer → editar → desactivar.
- Idempotencia por `id`: mismo contenido `200`, contenido distinto `409`.
- RUC con dígito verificador válido e incorrecto.
- Los RUC válidos se generan por corrida con dígito verificador; no usan datos personales reales.
