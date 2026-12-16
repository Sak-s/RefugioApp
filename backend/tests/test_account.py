"""Mi espacio: perfil, contraseña, correo con código y descarga de datos (CP-55..CP-72)."""
import logging
import re
import smtplib
from datetime import datetime, timedelta, timezone

import pytest
from sqlalchemy import create_engine, inspect, text, update

from app.database import SessionLocal
from app.migrations import upgrade_schema
from app.models import EmailCode
from app.services import mailer
from tests.conftest import register

ME = "/api/auth/me"
NEW_EMAIL = "nueva@correo.co"


def bearer(token_out: dict) -> dict:
    return {"Authorization": f"Bearer {token_out['access_token']}"}


def request_code(client, headers, caplog, email=NEW_EMAIL, password="clave1234"):
    """Pide el cambio de correo y devuelve (respuesta, código leído del log)."""
    caplog.clear()
    with caplog.at_level(logging.WARNING, logger="refugio.mail"):
        response = client.post(f"{ME}/email", headers=headers,
                               json={"new_email": email, "current_password": password})
    found = re.search(r"es: (\d{6})", caplog.text)
    return response, found.group(1) if found else None


def age_code(seconds: int) -> None:
    """Hace que el código vigente parezca creado y vencido hace ``seconds`` segundos."""
    past = datetime.now(timezone.utc) - timedelta(seconds=seconds)
    with SessionLocal() as db:
        db.execute(update(EmailCode).values(created_at=past, expires_at=past))
        db.commit()


# --- Perfil -----------------------------------------------------------------

def test_cp55_perfil_trae_campos_nuevos(client):
    token = client.post("/api/auth/register", json={
        "name": "Ana", "email": "ana@correo.co", "password": "clave1234", "accept_terms": True}).json()
    assert token["user"]["phone"] is None and token["user"]["pending_email"] is None
    me = client.get(ME, headers=bearer(token)).json()
    assert {"phone", "pending_email"} <= me.keys()


def test_cp56_editar_nombre_y_telefono(client, user_headers):
    response = client.patch(ME, headers=user_headers, json={"name": "  Ana María ", "phone": "+57 300-123 4567"})
    assert response.status_code == 200, response.text
    assert response.json()["name"] == "Ana María"
    assert response.json()["phone"] == "+573001234567"
    only_name = client.patch(ME, headers=user_headers, json={"name": "Ana"}).json()
    assert only_name["phone"] == "+573001234567"  # Lo que no se envía no cambia.
    assert client.patch(ME, headers=user_headers, json={"phone": ""}).json()["phone"] is None
    client.patch(ME, headers=user_headers, json={"phone": "+573001234567"})
    assert client.patch(ME, headers=user_headers, json={"phone": None}).json()["phone"] is None


@pytest.mark.parametrize("phone", ["3001234567", "+57 300", "+57300123456789012", "+57abc1234567"])
def test_cp57_telefono_invalido(client, user_headers, phone):
    response = client.patch(ME, headers=user_headers, json={"phone": phone})
    assert response.status_code == 422
    assert "indicativo" in response.json()["detail"]


def test_cp58_nombre_invalido(client, user_headers):
    response = client.patch(ME, headers=user_headers, json={"name": "  A  "})
    assert response.status_code == 422
    assert "entre 2 y 80" in response.json()["detail"]


# --- Contraseña --------------------------------------------------------------

def test_cp59_cambiar_contrasena_cierra_otras_sesiones(client, user_headers):
    response = client.post(f"{ME}/password", headers=user_headers,
                           json={"current_password": "clave1234", "new_password": "nueva1234"})
    assert response.status_code == 200, response.text
    assert client.get(ME, headers=user_headers).status_code == 401  # Token viejo.
    assert client.get(ME, headers=bearer(response.json())).status_code == 200
    login = client.post("/api/auth/login", json={"email": "ana@correo.co", "password": "nueva1234"})
    assert login.status_code == 200


def test_cp60_contrasena_actual_incorrecta_y_limite(client, user_headers):
    body = {"current_password": "mala12345", "new_password": "nueva1234"}
    for _ in range(5):
        wrong = client.post(f"{ME}/password", headers=user_headers, json=body)
        assert wrong.status_code == 400
        assert wrong.json()["detail"] == "La contraseña actual no es correcta"
    blocked = client.post(f"{ME}/password", headers=user_headers,
                          json={"current_password": "clave1234", "new_password": "nueva1234"})
    assert blocked.status_code == 429
    # El bloqueo es de Mi espacio: el inicio de sesión sigue funcionando.
    assert client.post("/api/auth/login", json={"email": "ana@correo.co", "password": "clave1234"}).status_code == 200


def test_cp61_contrasena_nueva_igual_o_debil(client, user_headers):
    same = client.post(f"{ME}/password", headers=user_headers,
                       json={"current_password": "clave1234", "new_password": "clave1234"})
    assert same.status_code == 400
    weak = client.post(f"{ME}/password", headers=user_headers,
                       json={"current_password": "clave1234", "new_password": "corta"})
    assert weak.status_code == 422


# --- Correo con código -------------------------------------------------------

def test_cp62_cambiar_correo_con_codigo(client, user_headers, caplog):
    response, code = request_code(client, user_headers, caplog)
    assert response.status_code == 200, response.text
    assert response.json()["message"].startswith("Te enviamos un código de 6 dígitos a n***@correo.co")
    me = client.get(ME, headers=user_headers).json()
    assert me["email"] == "ana@correo.co" and me["pending_email"] == NEW_EMAIL
    caplog.clear()
    with caplog.at_level(logging.WARNING, logger="refugio.mail"):
        verified = client.post(f"{ME}/email/verify", headers=user_headers, json={"code": code})
    assert verified.status_code == 200, verified.text
    assert verified.json()["user"]["email"] == NEW_EMAIL
    assert verified.json()["user"]["pending_email"] is None
    assert "Para: ana@correo.co" in caplog.text and "Tu correo de Refugio cambió" in caplog.text
    assert client.get(ME, headers=user_headers).status_code == 401  # Se cerraron las demás sesiones.
    assert client.post("/api/auth/login", json={"email": NEW_EMAIL, "password": "clave1234"}).status_code == 200


def test_cp63_cambio_de_correo_rechazos(client, user_headers, caplog):
    register(client, email="otra@correo.co")
    assert request_code(client, user_headers, caplog, password="mala12345")[0].status_code == 400
    assert request_code(client, user_headers, caplog, email="otra@correo.co")[0].status_code == 409
    assert request_code(client, user_headers, caplog, email="ANA@correo.co")[0].status_code == 400
    assert client.get(ME, headers=user_headers).json()["pending_email"] is None


def test_cp64_codigo_incorrecto_y_maximo_de_intentos(client, user_headers, caplog):
    _, code = request_code(client, user_headers, caplog)
    wrong = "000000" if code != "000000" else "111111"
    for _ in range(5):
        response = client.post(f"{ME}/email/verify", headers=user_headers, json={"code": wrong})
        assert response.status_code == 400
        assert response.json()["detail"] == "El código no es válido o ya venció"
    # Tras 5 fallos ni el código correcto sirve: hay que pedir otro.
    assert client.post(f"{ME}/email/verify", headers=user_headers, json={"code": code}).status_code == 400


def test_cp65_codigo_vencido(client, user_headers, caplog):
    _, code = request_code(client, user_headers, caplog)
    age_code(16 * 60)
    response = client.post(f"{ME}/email/verify", headers=user_headers, json={"code": code})
    assert response.status_code == 400
    assert client.get(ME, headers=user_headers).json()["email"] == "ana@correo.co"


def test_cp66_reenvio_una_vez_por_minuto(client, user_headers, caplog):
    no_pending = client.post(f"{ME}/email/resend", headers=user_headers)
    assert no_pending.status_code == 400
    _, first = request_code(client, user_headers, caplog)
    early = client.post(f"{ME}/email/resend", headers=user_headers)
    assert early.status_code == 429
    assert re.search(r"Espera \d+ segundos", early.json()["detail"])
    age_code(61)
    caplog.clear()
    with caplog.at_level(logging.WARNING, logger="refugio.mail"):
        resent = client.post(f"{ME}/email/resend", headers=user_headers)
    assert resent.status_code == 200
    second = re.search(r"es: (\d{6})", caplog.text).group(1)
    if first != second:  # El código anterior deja de servir.
        assert client.post(f"{ME}/email/verify", headers=user_headers, json={"code": first}).status_code == 400
    assert client.post(f"{ME}/email/verify", headers=user_headers, json={"code": second}).status_code == 200


def test_cp67_cancelar_cambio_pendiente(client, user_headers, caplog):
    _, code = request_code(client, user_headers, caplog)
    response = client.delete(f"{ME}/email/pending", headers=user_headers)
    assert response.status_code == 200
    assert client.get(ME, headers=user_headers).json()["pending_email"] is None
    assert client.post(f"{ME}/email/verify", headers=user_headers, json={"code": code}).status_code == 400


def test_cp68_correo_tomado_antes_de_confirmar(client, user_headers, caplog):
    _, code = request_code(client, user_headers, caplog)
    register(client, email=NEW_EMAIL)
    response = client.post(f"{ME}/email/verify", headers=user_headers, json={"code": code})
    assert response.status_code == 409


# --- Descargar mis datos ------------------------------------------------------

def test_cp69_exportar_solo_mis_datos(client, user_headers):
    other = register(client, email="otra@correo.co", name="Otra")
    client.post("/api/diary", headers=other, json={"title": "Ajeno", "mood": 1, "content": "secreto ajeno"})
    client.post("/api/moods", headers=other, json={"level": 1})
    client.post("/api/diary", headers=user_headers, json={"title": "Mío", "mood": 4, "content": "Hoy bien"})
    client.post("/api/moods", headers=user_headers, json={"level": 4})
    exercise_id = client.get("/api/exercises").json()[0]["id"]
    client.post(f"/api/favorites/{exercise_id}", headers=user_headers)
    client.post(f"/api/exercises/{exercise_id}/complete", headers=user_headers)

    response = client.get(f"{ME}/export", headers=user_headers)
    assert response.status_code == 200
    assert response.headers["Cache-Control"] == "no-store"
    data = response.json()
    assert data["profile"]["email"] == "ana@correo.co" and "consent_at" in data["profile"]
    assert [entry["content"] for entry in data["diary"]] == ["Hoy bien"]  # Descifrado.
    assert [mood["level"] for mood in data["moods"]] == [4]
    assert [fav["exercise_id"] for fav in data["favorites"]] == [exercise_id]
    assert [item["exercise_id"] for item in data["completions"]] == [exercise_id]
    assert "Otra" not in response.text and "ajeno" not in response.text


def test_cp70_rutas_de_mi_espacio_requieren_sesion(client):
    calls = [("patch", ME), ("post", f"{ME}/password"), ("post", f"{ME}/email"),
             ("post", f"{ME}/email/verify"), ("post", f"{ME}/email/resend"),
             ("delete", f"{ME}/email/pending"), ("get", f"{ME}/export")]
    for method, path in calls:
        assert getattr(client, method)(path).status_code == 401, path


# --- Correo (SMTP) y migración -----------------------------------------------

class FakeSmtp:
    sent: list = []
    fail = False

    def __init__(self, host, port, timeout=None, context=None):
        self.address = (host, port)

    def __enter__(self):
        return self

    def __exit__(self, *_):
        return False

    def starttls(self, context=None):
        self.tls = True

    def login(self, user, password):
        if FakeSmtp.fail:
            raise smtplib.SMTPAuthenticationError(535, b"bad credentials")

    def send_message(self, message):
        FakeSmtp.sent.append((self.address, message))


@pytest.fixture()
def smtp(monkeypatch):
    for name, value in zip(mailer.SMTP_VARIABLES, ("smtp.test", "587", "u", "p", "Refugio <no-reply@refugio.app>")):
        monkeypatch.setenv(name, value)
    monkeypatch.setattr(smtplib, "SMTP", FakeSmtp)
    monkeypatch.setattr(smtplib, "SMTP_SSL", FakeSmtp)
    FakeSmtp.sent, FakeSmtp.fail = [], False
    return FakeSmtp


def test_cp71_envio_por_smtp_y_falla_controlada(client, user_headers, smtp, monkeypatch):
    response = client.post(f"{ME}/email", headers=user_headers,
                           json={"new_email": NEW_EMAIL, "current_password": "clave1234"})
    assert response.status_code == 200
    address, message = smtp.sent[0]
    assert address == ("smtp.test", 587) and message["To"] == NEW_EMAIL
    monkeypatch.setenv("REFUGIO_SMTP_PORT", "465")
    client.post("/api/auth/forgot-password", json={"email": "ana@correo.co"})
    assert smtp.sent[1][0] == ("smtp.test", 465)
    assert "restablecer.html?token=" in smtp.sent[1][1].get_content()
    smtp.fail = True
    age_code(61)
    failed = client.post(f"{ME}/email/resend", headers=user_headers)
    assert failed.status_code == 503
    assert "No pudimos enviar el correo" in failed.json()["detail"]
    # forgot-password no cambia su respuesta aunque el SMTP falle.
    assert client.post("/api/auth/forgot-password", json={"email": "ana@correo.co"}).status_code == 200


def test_cp72_migracion_agrega_columnas_sin_perder_datos(tmp_path):
    engine = create_engine(f"sqlite:///{tmp_path / 'vieja.db'}")
    with engine.begin() as connection:  # Tabla users como estaba antes de Mi espacio.
        connection.execute(text("CREATE TABLE users (id INTEGER PRIMARY KEY, name VARCHAR(80), "
                                "email VARCHAR(120), password_hash VARCHAR(128), role VARCHAR(10), "
                                "consent_at DATETIME, created_at DATETIME)"))
        connection.execute(text("INSERT INTO users (name, email, password_hash, role) "
                                "VALUES ('Ana', 'ana@correo.co', 'x', 'user')"))
    assert upgrade_schema(engine) == ["users.phone", "users.pending_email", "users.token_version"]
    assert upgrade_schema(engine) == []  # Idempotente.
    columns = {column["name"] for column in inspect(engine).get_columns("users")}
    assert {"phone", "pending_email", "token_version"} <= columns
    with engine.connect() as connection:
        row = connection.execute(text("SELECT email, phone, token_version FROM users")).one()
    assert tuple(row) == ("ana@correo.co", None, 0)
    engine.dispose()
