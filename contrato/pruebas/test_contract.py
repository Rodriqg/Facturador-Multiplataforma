from pathlib import Path

import schemathesis
from hypothesis import settings


SPEC_PATH = Path(__file__).resolve().parents[1] / "openapi.yaml"
schema = schemathesis.openapi.from_path(SPEC_PATH)
schema = schema.include(
    path_regex=r"^/(clientes|productos)($|/)",
    method="GET",
)
schema.config.generation.update(modes=["positive"])
schema.config.checks.update(excluded_check_names=["ignored_auth"])


@schema.parametrize()
@settings(max_examples=2, deadline=None)
def test_clientes_y_productos(case, base_url):
    case.call_and_validate(
        base_url=base_url,
        headers={"Authorization": "Bearer prueba-local"},
        timeout=10,
    )
