"""Pruebas de visitantes anónimos con un ejercicio de prueba gratis (CP-48 a CP-54)."""
from uuid import uuid4

from tests.conftest import register

TRIAL_USED = "Ya usaste tu ejercicio de prueba. Crea una cuenta gratis para seguir."


def _visit(client, anon_id):
    return client.post("/api/anonymous/visit", json={"anon_id": anon_id})


def _trial(client, anon_id, exercise_id=1):
    return client.post("/api/anonymous/trial", json={"anon_id": anon_id, "exercise_id": exercise_id})


def test_cp48_visita_anonima_es_idempotente(client, admin_headers):
    anon_id = str(uuid4())
    for _ in range(3):
        response = _visit(client, anon_id)
        assert response.status_code == 200
        assert response.json() == {"trial_available": True}
    assert client.get("/api/admin/stats", headers=admin_headers).json()["anonymous_visitors"] == 1


def test_cp49_primera_prueba_se_permite_y_la_segunda_se_rechaza(client):
    anon_id = str(uuid4())
    first = _trial(client, anon_id, exercise_id=2)
    assert first.status_code == 201
    assert first.json() == {"trial_available": False}
    second = _trial(client, anon_id, exercise_id=3)
    assert second.status_code == 403
    assert second.json()["detail"] == TRIAL_USED
    assert _visit(client, anon_id).json() == {"trial_available": False}


def test_cp50_prueba_con_ejercicio_inexistente_o_id_invalido(client):
    assert _trial(client, str(uuid4()), exercise_id=9999).status_code == 404
    assert _visit(client, "no-es-un-uuid").status_code == 422
    assert _trial(client, str(uuid4()), exercise_id=0).status_code == 422


def test_cp51_registro_con_anon_id_cuenta_como_conversion(client, admin_headers):
    anon_id = str(uuid4())
    _trial(client, anon_id)
    response = client.post("/api/auth/register", json={
        "name": "Luis", "email": "luis@correo.co", "password": "clave1234", "accept_terms": True,
        "anon_id": anon_id})
    assert response.status_code == 201
    assert "anon_id" not in response.json()["user"]
    stats = client.get("/api/admin/stats", headers=admin_headers).json()
    assert stats["anonymous_converted"] == 1 and stats["anonymous_trial_converted"] == 1


def test_cp52_registro_sin_anon_id_o_con_id_desconocido_sigue_funcionando(client, admin_headers):
    register(client)  # Sin anon_id, como hoy lo hacen móvil y escritorio.
    response = client.post("/api/auth/register", json={
        "name": "Eva", "email": "eva@correo.co", "password": "clave1234", "accept_terms": True,
        "anon_id": str(uuid4())})
    assert response.status_code == 201
    stats = client.get("/api/admin/stats", headers=admin_headers).json()
    assert stats["anonymous_visitors"] == 0 and stats["anonymous_converted"] == 0


def test_cp53_estadisticas_anonimas_son_agregadas(client, admin_headers):
    ids = [str(uuid4()) for _ in range(4)]
    for anon_id in ids:
        _visit(client, anon_id)
    _trial(client, ids[0])
    _trial(client, ids[1])
    for number, anon_id in enumerate(ids[1:3]):  # Uno con prueba y otro sin prueba se registran.
        client.post("/api/auth/register", json={
            "name": "Persona", "email": f"p{number}@correo.co", "password": "clave1234",
            "accept_terms": True, "anon_id": anon_id})
    stats = client.get("/api/admin/stats", headers=admin_headers).json()
    assert stats["anonymous_visitors"] == 4
    assert stats["anonymous_trials"] == 2
    assert stats["anonymous_converted"] == 2
    assert stats["anonymous_trial_converted"] == 1
    assert stats["anonymous_conversion_rate"] == 50.0
    assert stats["anonymous_trial_conversion_rate"] == 50.0
    assert stats["total_users"] == 2  # Los campos anteriores siguen presentes.
    assert not any(anon_id in str(stats) for anon_id in ids)


def test_cp54_limite_de_solicitudes_anonimas(client, monkeypatch):
    from app.security import RequestRateLimiter
    from app.routers import anonymous

    monkeypatch.setattr(anonymous, "anonymous_limiter", RequestRateLimiter(2, block_minutes=1))
    anon_id = str(uuid4())
    assert _visit(client, anon_id).status_code == 200
    assert _visit(client, anon_id).status_code == 200
    blocked = _visit(client, anon_id)
    assert blocked.status_code == 429
    assert "Espera un minuto" in blocked.json()["detail"]
