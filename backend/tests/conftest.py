"""Configuración de pruebas: base de datos temporal y cliente HTTP.

Por defecto usa SQLite temporal (rápido y sin servidor). Para correr la misma suite contra
PostgreSQL se define REFUGIO_TEST_DATABASE_URL apuntando a una base de datos de pruebas vacía:
sus tablas se borran en cada prueba.
"""
import os
import tempfile
from pathlib import Path

import pytest

_TMP = Path(tempfile.mkdtemp(prefix="refugio-test-"))
os.environ["REFUGIO_DATA_DIR"] = str(_TMP)
os.environ["REFUGIO_DATABASE_URL"] = os.getenv("REFUGIO_TEST_DATABASE_URL", f"sqlite:///{_TMP / 'test.db'}")

from fastapi.testclient import TestClient  # noqa: E402

from app.database import Base, engine  # noqa: E402
from app.main import app  # noqa: E402
from app.security import anonymous_limiter, login_limiter  # noqa: E402

ADMIN = {"email": "admin@refugio.app", "password": "Admin1234"}


@pytest.fixture()
def client():
    Base.metadata.drop_all(bind=engine)
    login_limiter._failures.clear()
    anonymous_limiter._failures.clear()
    with TestClient(app) as test_client:
        yield test_client


def register(client, email="ana@correo.co", password="clave1234", name="Ana"):
    response = client.post(
        "/api/auth/register",
        json={"name": name, "email": email, "password": password, "accept_terms": True},
    )
    assert response.status_code == 201, response.text
    return {"Authorization": f"Bearer {response.json()['access_token']}"}


def login_admin(client):
    response = client.post("/api/auth/login", json=ADMIN)
    assert response.status_code == 200, response.text
    return {"Authorization": f"Bearer {response.json()['access_token']}"}


@pytest.fixture()
def user_headers(client):
    return register(client)


@pytest.fixture()
def admin_headers(client):
    return login_admin(client)
