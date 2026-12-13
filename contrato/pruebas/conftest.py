import os
import secrets

import pytest


def generar_ruc_valido():
    """Genera un RUC válido y diferente para evitar duplicados entre corridas."""
    pesos = (5, 4, 3, 2, 7, 6, 5, 4, 3, 2)
    primeros = "".join(str(secrets.randbelow(10)) for _ in range(10))
    suma = sum(int(digito) * peso for digito, peso in zip(primeros, pesos))
    digito = 11 - (suma % 11)
    if digito == 10:
        digito = 0
    elif digito == 11:
        digito = 1
    return f"{primeros}{digito}"


def generar_dni_valido():
    """Genera un DNI sintético de 8 dígitos para pruebas aisladas."""
    return "".join(str(secrets.randbelow(10)) for _ in range(8))


@pytest.fixture
def ruc_valido():
    return generar_ruc_valido()


@pytest.fixture
def dni_valido():
    return generar_dni_valido()


def pytest_addoption(parser):
    parser.addoption(
        "--backend-real",
        action="store_true",
        default=False,
        help="Ejecuta escenarios que requieren un backend con estado real",
    )


def pytest_configure(config):
    config.addinivalue_line(
        "markers",
        "backend_real: escenario que necesita persistencia y validación de negocio real",
    )


def pytest_collection_modifyitems(config, items):
    if config.getoption("--backend-real"):
        return
    skip_real = pytest.mark.skip(
        reason="Requiere estado real; ejecutar con --backend-real"
    )
    for item in items:
        if "backend_real" in item.keywords:
            item.add_marker(skip_real)


@pytest.fixture(scope="session")
def base_url():
    return os.getenv("BASE_URL", "http://127.0.0.1:4010").rstrip("/")


@pytest.fixture(scope="session")
def headers():
    token = os.getenv("API_TOKEN", "prueba-local")
    return {"Authorization": f"Bearer {token}"}
