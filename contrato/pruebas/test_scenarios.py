import uuid

import pytest
import requests


def crear_cliente(base_url, headers, numero_documento="20481234567", nombre="Vidriería Prueba"):
    payload = {
        "id": str(uuid.uuid4()),
        "tipo_documento": "RUC",
        "numero_documento": numero_documento,
        "nombre": nombre,
        "direccion": "Av. Prueba 123",
        "telefono": "999999999",
        "correo": "prueba@example.com",
        "frecuente": False,
    }
    return requests.post(
        f"{base_url}/clientes",
        json=payload,
        headers=headers,
        timeout=10,
    )


def crear_producto(base_url, headers, nombre="Vidrio incoloro 4 mm"):
    payload = {
        "id": str(uuid.uuid4()),
        "codigo": "VIC-4",
        "nombre": nombre,
        "tipo_precio": "POR_PIE2",
        "precio_con_igv": "118.00",
        "unidad_sunat": "UNIDAD",
    }
    return requests.post(
        f"{base_url}/productos",
        json=payload,
        headers=headers,
        timeout=10,
    )


def test_paginacion_clientes_mock(base_url, headers):
    response = requests.get(
        f"{base_url}/clientes",
        params={"page": 0, "size": 10, "incluir_inactivos": "false"},
        headers=headers,
        timeout=10,
    )
    assert response.status_code == 200
    body = response.json()
    assert set(("items", "total", "page", "size")).issubset(body)
    assert isinstance(body["items"], list)


def test_paginacion_productos_mock(base_url, headers):
    response = requests.get(
        f"{base_url}/productos",
        params={"page": 0, "size": 10, "incluir_inactivos": "false"},
        headers=headers,
        timeout=10,
    )
    assert response.status_code == 200
    body = response.json()
    assert set(("items", "total", "page", "size")).issubset(body)
    assert isinstance(body["items"], list)


def test_busqueda_clientes_mock(base_url, headers):
    response = requests.get(
        f"{base_url}/clientes",
        params={"q": "vidrieria", "page": 0, "size": 10},
        headers=headers,
        timeout=10,
    )
    assert response.status_code == 200
    body = response.json()
    assert isinstance(body["items"], list)


def test_busqueda_productos_mock(base_url, headers):
    response = requests.get(
        f"{base_url}/productos",
        params={"q": "vidrio", "page": 0, "size": 10},
        headers=headers,
        timeout=10,
    )
    assert response.status_code == 200
    body = response.json()
    assert isinstance(body["items"], list)


@pytest.mark.backend_real
def test_cliente_crear_leer_editar_desactivar(base_url, headers):
    creada = crear_cliente(base_url, headers)
    assert creada.status_code in (200, 201)
    cliente = creada.json()
    cliente_id = cliente["id"]

    leido = requests.get(f"{base_url}/clientes/{cliente_id}", headers=headers, timeout=10)
    assert leido.status_code == 200

    editado = requests.patch(
        f"{base_url}/clientes/{cliente_id}",
        json={"nombre": "Vidriería Prueba Editada", "frecuente": True},
        headers=headers,
        timeout=10,
    )
    assert editado.status_code == 200
    assert editado.json()["nombre"] == "Vidriería Prueba Editada"

    desactivado = requests.patch(
        f"{base_url}/clientes/{cliente_id}",
        json={"activo": False},
        headers=headers,
        timeout=10,
    )
    assert desactivado.status_code == 200
    assert desactivado.json()["activo"] is False


@pytest.mark.backend_real
def test_producto_crear_leer_editar_desactivar(base_url, headers):
    creado = crear_producto(base_url, headers)
    assert creado.status_code in (200, 201)
    producto = creado.json()
    producto_id = producto["id"]

    leido = requests.get(f"{base_url}/productos/{producto_id}", headers=headers, timeout=10)
    assert leido.status_code == 200

    editado = requests.patch(
        f"{base_url}/productos/{producto_id}",
        json={"nombre": "Vidrio incoloro 4 mm editado", "precio_con_igv": "125.50"},
        headers=headers,
        timeout=10,
    )
    assert editado.status_code == 200
    assert editado.json()["precio_con_igv"] == "125.50"

    desactivado = requests.patch(
        f"{base_url}/productos/{producto_id}",
        json={"activo": False},
        headers=headers,
        timeout=10,
    )
    assert desactivado.status_code == 200
    assert desactivado.json()["activo"] is False


@pytest.mark.backend_real
@pytest.mark.parametrize("numero", ["20481234568", "20123456789"])
def test_ruc_con_digito_verificador_malo(base_url, headers, numero):
    response = crear_cliente(base_url, headers, numero_documento=numero)
    assert response.status_code == 400


@pytest.mark.backend_real
def test_ruc_con_digito_verificador_valido(base_url, headers):
    response = crear_cliente(base_url, headers, numero_documento="20100113610")
    assert response.status_code in (200, 201)


@pytest.mark.backend_real
def test_idempotencia_cliente(base_url, headers):
    payload = {
        "id": str(uuid.uuid4()),
        "tipo_documento": "DNI",
        "numero_documento": "12345678",
        "nombre": "Cliente Idempotente",
    }
    primera = requests.post(f"{base_url}/clientes", json=payload, headers=headers, timeout=10)
    segunda = requests.post(f"{base_url}/clientes", json=payload, headers=headers, timeout=10)
    assert primera.status_code in (200, 201)
    assert segunda.status_code == 200

    distinta = dict(payload, nombre="Contenido distinto")
    conflicto = requests.post(f"{base_url}/clientes", json=distinta, headers=headers, timeout=10)
    assert conflicto.status_code == 409


@pytest.mark.backend_real
def test_idempotencia_producto(base_url, headers):
    payload = {
        "id": str(uuid.uuid4()),
        "nombre": "Silicona neutra",
        "tipo_precio": "POR_UNIDAD",
        "precio_con_igv": "25.00",
    }
    primera = requests.post(f"{base_url}/productos", json=payload, headers=headers, timeout=10)
    segunda = requests.post(f"{base_url}/productos", json=payload, headers=headers, timeout=10)
    assert primera.status_code in (200, 201)
    assert segunda.status_code == 200

    distinta = dict(payload, nombre="Silicona diferente")
    conflicto = requests.post(
        f"{base_url}/productos",
        json=distinta,
        headers=headers,
        timeout=10,
    )
    assert conflicto.status_code == 409
