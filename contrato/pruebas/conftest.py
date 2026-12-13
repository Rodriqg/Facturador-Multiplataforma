import os

import pytest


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
