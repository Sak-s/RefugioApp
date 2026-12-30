"""Pruebas de la gestión de cuentas del panel de administración (CP-74 a CP-80)."""
import logging
import re

from .conftest import register

USERS = "/api/admin/users"
PAGE = "/api/admin/users-page"
NEW = {"name": "Beto Ruiz", "email": "beto@correo.co", "consent": True}


def _create(client, headers, **changes):
    response = client.post(USERS, headers=headers, json={**NEW, **changes})
    assert response.status_code == 201, response.text
    return response.json()


def test_cp74_gestion_de_cuentas_solo_para_admin(client, user_headers):
    calls = [("get", PAGE, None), ("post", USERS, NEW),
             ("put", f"{USERS}/1", {"name": "Otro", "email": "o@correo.co"}), ("delete", f"{USERS}/1", None)]
    for method, url, body in calls:
        assert client.request(method, url, json=body).status_code == 401
        assert client.request(method, url, json=body, headers=user_headers).status_code == 403


def test_cp75_listado_filtra_ordena_y_pagina(client, admin_headers):
    _create(client, admin_headers, name="Álvaro Díaz", email="alvaro@correo.co")
    _create(client, admin_headers)
    page = client.get(PAGE, headers=admin_headers, params={"sort": "name", "limit": 2}).json()
    assert page["total"] == 3
    assert [item["name"] for item in page["items"]] == ["Administración Refugio", "Álvaro Díaz"]
    assert set(page["items"][0]) == {"id", "name", "email", "role"}
    rest = client.get(PAGE, headers=admin_headers, params={"limit": 2, "offset": 2}).json()
    assert [item["name"] for item in rest["items"]] == ["Beto Ruiz"]
    found = client.get(PAGE, headers=admin_headers, params={"q": "alvaro"}).json()
    assert found["total"] == 1
    filtered = client.get(PAGE, headers=admin_headers, params={"role": "user", "email": "BETO"}).json()
    assert [item["email"] for item in filtered["items"]] == ["beto@correo.co"]
    assert client.get(PAGE, headers=admin_headers, params={"sort": "password_hash"}).status_code == 422


def _link_token(caplog):
    return re.findall(r"token=(\S+)", caplog.text)[-1]


def test_cp76_crear_usuario_exige_consentimiento_y_activa_por_enlace(client, admin_headers, caplog):
    for changes in ({"consent": False}, {"name": "B"}, {"email": "sin-arroba"}):
        assert client.post(USERS, headers=admin_headers, json={**NEW, **changes}).status_code == 422
    with caplog.at_level(logging.WARNING):
        created = _create(client, admin_headers, email="Beto@Correo.co", password="elegida123")
    assert created["role"] == "user" and created["email"] == "beto@correo.co"
    assert "http://localhost:8000/restablecer.html?token=" in caplog.text
    login = {"email": "beto@correo.co", "password": "elegida123"}
    assert client.post("/api/auth/login", json=login).status_code == 401  # el admin no fija la clave
    reset = {"token": _link_token(caplog), "new_password": "propia1234"}
    assert client.post("/api/auth/reset-password", json=reset).status_code == 200
    assert client.post("/api/auth/login", json={**login, "password": "propia1234"}).status_code == 200
    assert client.post(USERS, headers=admin_headers, json=NEW).status_code == 409


def test_cp77_admin_cambia_el_nombre_pero_no_el_correo(client, admin_headers):
    headers = register(client)
    url = f"{USERS}/{client.get('/api/auth/me', headers=headers).json()['id']}"
    renamed = client.put(url, headers=admin_headers, json={"name": "Ana María", "email": "ana@correo.co"})
    assert renamed.status_code == 200 and renamed.json()["name"] == "Ana María"
    moved = client.put(url, headers=admin_headers, json={"name": "Ana", "email": "admin2@correo.co"})
    assert moved.status_code == 403
    assert client.get("/api/auth/me", headers=headers).json()["email"] == "ana@correo.co"


def test_cp78_cuentas_admin_protegidas_e_inexistentes(client, admin_headers):
    admin_id = client.get("/api/auth/me", headers=admin_headers).json()["id"]
    body = {"name": "Otro nombre", "email": "otro@correo.co"}
    for user_id, expected in ((admin_id, 403), (9999, 404)):
        assert client.put(f"{USERS}/{user_id}", headers=admin_headers, json=body).status_code == expected
        assert client.delete(f"{USERS}/{user_id}", headers=admin_headers).status_code == expected


def test_cp79_eliminar_usuario_borra_cuenta_y_datos(client, admin_headers):
    headers = register(client)
    user_id = client.get("/api/auth/me", headers=headers).json()["id"]
    client.post("/api/moods", headers=headers, json={"level": 2})
    client.post("/api/auth/forgot-password", json={"email": "ana@correo.co"})
    assert client.delete(f"{USERS}/{user_id}", headers=admin_headers).status_code == 200
    assert client.get("/api/auth/me", headers=headers).status_code == 401
    assert client.get("/api/admin/stats", headers=admin_headers).json()["total_mood_logs"] == 0


def test_cp80_restablecer_cierra_sesiones_y_anula_otros_enlaces(client, caplog):
    headers = register(client)
    with caplog.at_level(logging.WARNING):
        client.post("/api/auth/forgot-password", json={"email": "ana@correo.co"})
        older = _link_token(caplog)
        client.post("/api/auth/forgot-password", json={"email": "ana@correo.co"})
        newer = _link_token(caplog)
    reset = client.post("/api/auth/reset-password", json={"token": newer, "new_password": "nueva1234"})
    assert reset.status_code == 200
    assert client.get("/api/auth/me", headers=headers).status_code == 401
    reused = client.post("/api/auth/reset-password", json={"token": older, "new_password": "otra12345"})
    assert reused.status_code == 400
