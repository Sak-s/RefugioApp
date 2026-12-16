"""CP-73 · El token nuevo de Mi espacio respeta "Recordar sesión" (opción b de CAMBIOS-WEB.md)."""
import logging
import re

from app.config import settings
from app.security import decode_access_token

ME = "/api/auth/me"
HOUR = 3600


def _lifetime_hours(token: str) -> float:
    payload = decode_access_token(token)
    return (payload["exp"] - payload["iat"]) / HOUR


def test_cp73_cambiar_contrasena_respeta_recordar_sesion(client, user_headers):
    remembered = client.post(f"{ME}/password", headers=user_headers, json={
        "current_password": "clave1234", "new_password": "clave5678", "remember": True})
    assert remembered.status_code == 200, remembered.text
    assert _lifetime_hours(remembered.json()["access_token"]) == settings.remember_token_minutes / 60

    headers = {"Authorization": f"Bearer {remembered.json()['access_token']}"}
    default = client.post(f"{ME}/password", headers=headers, json={
        "current_password": "clave5678", "new_password": "clave9012"})
    assert default.status_code == 200, default.text
    assert _lifetime_hours(default.json()["access_token"]) == settings.token_minutes / 60


def test_cp73_confirmar_correo_respeta_recordar_sesion(client, user_headers, caplog):
    with caplog.at_level(logging.WARNING, logger="refugio.mail"):
        client.post(f"{ME}/email", headers=user_headers,
                    json={"new_email": "nueva@correo.co", "current_password": "clave1234"})
    code = re.search(r"es: (\d{6})", caplog.text).group(1)
    response = client.post(f"{ME}/email/verify", headers=user_headers, json={"code": code, "remember": True})
    assert response.status_code == 200, response.text
    assert response.json()["user"]["email"] == "nueva@correo.co"
    assert _lifetime_hours(response.json()["access_token"]) == settings.remember_token_minutes / 60
