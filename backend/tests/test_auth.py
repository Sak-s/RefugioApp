"""Pruebas de RF1 · Gestión de usuarios (casos CP-01 a CP-10)."""
import logging
import re

from tests.conftest import register


def test_cp01_registro_exitoso_devuelve_token(client):
    response = client.post("/api/auth/register", json={
        "name": "Ana", "email": "Ana@Correo.co", "password": "clave1234", "accept_terms": True,
    })
    assert response.status_code == 201
    body = response.json()
    assert body["access_token"]
    assert body["user"]["email"] == "ana@correo.co"
    assert body["user"]["role"] == "user"


def test_cp02_registro_rechaza_contrasena_debil(client):
    response = client.post("/api/auth/register", json={
        "name": "Ana", "email": "ana@correo.co", "password": "solotexto", "accept_terms": True,
    })
    assert response.status_code == 422
    assert "8 caracteres" in response.json()["detail"]


def test_cp03_registro_exige_aceptar_terminos(client):
    response = client.post("/api/auth/register", json={
        "name": "Ana", "email": "ana@correo.co", "password": "clave1234", "accept_terms": False,
    })
    assert response.status_code == 422
    assert "Términos" in response.json()["detail"]


def test_cp04_registro_rechaza_correo_duplicado(client):
    register(client)
    response = client.post("/api/auth/register", json={
        "name": "Otra", "email": "ana@correo.co", "password": "clave1234", "accept_terms": True,
    })
    assert response.status_code == 409


def test_cp05_login_correcto_y_perfil(client):
    register(client)
    response = client.post("/api/auth/login", json={"email": "ana@correo.co", "password": "clave1234"})
    assert response.status_code == 200
    headers = {"Authorization": f"Bearer {response.json()['access_token']}"}
    assert client.get("/api/auth/me", headers=headers).json()["name"] == "Ana"


def test_cp06_login_incorrecto_no_revela_cual_dato_fallo(client):
    register(client)
    wrong_password = client.post("/api/auth/login", json={"email": "ana@correo.co", "password": "x1234567"})
    unknown_user = client.post("/api/auth/login", json={"email": "nadie@correo.co", "password": "x1234567"})
    assert wrong_password.status_code == unknown_user.status_code == 401
    assert wrong_password.json() == unknown_user.json()


def test_cp07_bloqueo_tras_cinco_intentos_fallidos(client):
    register(client)
    for _ in range(5):
        client.post("/api/auth/login", json={"email": "ana@correo.co", "password": "mala1234"})
    response = client.post("/api/auth/login", json={"email": "ana@correo.co", "password": "clave1234"})
    assert response.status_code == 429


def test_cp08_rutas_privadas_exigen_token_valido(client):
    assert client.get("/api/auth/me").status_code == 401
    assert client.get("/api/auth/me", headers={"Authorization": "Bearer token-falso"}).status_code == 401


def test_cp09_recuperacion_de_contrasena(client, caplog):
    register(client)
    with caplog.at_level(logging.WARNING, logger="refugio.auth"):
        response = client.post("/api/auth/forgot-password", json={"email": "ana@correo.co"})
    assert response.status_code == 200
    token = re.search(r"token=(\S+)", caplog.text).group(1)
    reset = client.post("/api/auth/reset-password", json={"token": token, "new_password": "nueva1234"})
    assert reset.status_code == 200
    reused = client.post("/api/auth/reset-password", json={"token": token, "new_password": "otra12345"})
    assert reused.status_code == 400
    login = client.post("/api/auth/login", json={"email": "ana@correo.co", "password": "nueva1234"})
    assert login.status_code == 200


def test_cp09b_recuperacion_no_revela_si_el_correo_existe(client):
    response = client.post("/api/auth/forgot-password", json={"email": "nadie@correo.co"})
    assert response.status_code == 200


def test_cp10_eliminar_cuenta_borra_sus_datos(client, user_headers):
    client.post("/api/moods", headers=user_headers, json={"level": 2})
    assert client.delete("/api/auth/me", headers=user_headers).status_code == 200
    login = client.post("/api/auth/login", json={"email": "ana@correo.co", "password": "clave1234"})
    assert login.status_code == 401


def test_contrasena_guardada_con_hash(client, user_headers):
    from app.database import SessionLocal
    from app.models import User

    with SessionLocal() as db:
        user = db.query(User).filter_by(email="ana@correo.co").one()
        assert user.password_hash != "clave1234"
        assert user.password_hash.startswith("$2")
