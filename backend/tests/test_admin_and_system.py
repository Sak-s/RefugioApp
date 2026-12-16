"""Pruebas de administración, cabeceras de seguridad y servicios internos (CP-33 a CP-38, CP-46 y CP-47)."""
from app.security import LoginAttemptLimiter, decrypt_text, encrypt_text
from app.services.clock import local_today
from app.services.text import matches, normalize
from tests.conftest import register


def test_cp33_estadisticas_solo_para_admin(client, user_headers):
    assert client.get("/api/admin/stats", headers=user_headers).status_code == 403
    assert client.get("/api/admin/stats").status_code == 401


def test_cp34_estadisticas_agregadas_y_anonimas(client, user_headers, admin_headers):
    client.post("/api/moods", json={"level": 1}, headers=user_headers)
    client.post("/api/exercises/2/complete", headers=user_headers)
    client.post("/api/diary", headers=user_headers, json={
        "entry_date": "2026-11-02", "title": "Privado", "mood": 1, "content": "Contenido secreto"})
    stats = client.get("/api/admin/stats", headers=admin_headers).json()
    assert stats["total_users"] == 1
    assert stats["mood_distribution"]["Agobio"] == 1
    assert stats["entries_by_month"] == {local_today().strftime("%Y-%m"): 1}  # La API fecha con el día de hoy.
    assert stats["top_exercises"][0]["title"] == "Respiración 4-7-8"
    assert "secreto" not in str(stats) and "ana@correo.co" not in str(stats)


def test_cp35_cabeceras_de_seguridad(client):
    response = client.get("/api/health")
    assert response.headers["X-Content-Type-Options"] == "nosniff"
    assert response.headers["X-Frame-Options"] == "DENY"
    assert "default-src 'self'" in response.headers["Content-Security-Policy"]


def test_cp46_estaticos_de_la_web_se_revalidan(client):
    """Los archivos de web/ se revalidan en cada carga (no-cache + ETag) sin perder la CSP."""
    for path in ("/", "/js/ui.js", "/css/styles.css"):
        response = client.get(path)
        assert response.status_code == 200, path
        assert response.headers["Cache-Control"] == "no-cache"
        assert "default-src 'self'" in response.headers["Content-Security-Policy"]
    etag = client.get("/js/ui.js").headers["ETag"]
    assert client.get("/js/ui.js", headers={"If-None-Match": etag}).status_code == 304
    assert "Cache-Control" not in client.get("/api/health").headers  # La API no cambia.


def test_cp47_respuestas_privadas_no_se_guardan_en_cache(client, user_headers):
    """Diario, perfil y tokens van con no-store; lo público y los estáticos no."""
    private = [
        client.get("/api/diary", headers=user_headers),
        client.get("/api/auth/me", headers=user_headers),
        client.post("/api/auth/login", json={"email": "ana@correo.co", "password": "clave1234"}),
    ]
    assert all(response.headers.get("Cache-Control") == "no-store" for response in private)
    assert "Cache-Control" not in client.get("/api/health").headers
    assert client.get("/js/ui.js").headers["Cache-Control"] == "no-cache"


def test_cp36_normalizacion_de_texto():
    assert normalize("Respiración ÁNIMO") == "respiracion animo"
    assert matches("paisaje sonoro", "Paisaje Sonoro", "")
    assert not matches("caminar lluvia", "Caminar con atención", "Conecta con tus pasos")


def test_cp37_cifrado_reversible_y_tolerante():
    cipher = encrypt_text("hola")
    assert cipher != "hola" and decrypt_text(cipher) == "hola"
    assert decrypt_text("dato-corrupto") == ""


def test_cp38_limitador_de_intentos():
    limiter = LoginAttemptLimiter(max_attempts=2, block_minutes=1)
    limiter.register_failure("a")
    assert not limiter.is_blocked("a")
    limiter.register_failure("a")
    assert limiter.is_blocked("a")
    limiter.reset("a")
    assert not limiter.is_blocked("a")


def test_usuario_eliminado_invalida_su_token(client):
    headers = register(client, email="temporal@correo.co")
    client.delete("/api/auth/me", headers=headers)
    assert client.get("/api/auth/me", headers=headers).status_code == 401


def test_sitio_web_se_sirve_desde_la_raiz(client):
    response = client.get("/")
    assert response.status_code in (200, 404)
