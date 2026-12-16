"""Pruebas de RF4 (ánimo), RF5 (diario y favoritos) y privacidad (CP-21 a CP-32 y CP-39 a CP-44)."""
from datetime import date, timedelta

from app.services.clock import local_today
from tests.conftest import register

ENTRY = {"entry_date": "2026-11-20", "title": "Una pausa entre pendientes", "mood": 5,
         "content": "Salir a caminar unos minutos me ayudó a ordenar mis ideas."}


def test_cp21_registrar_y_consultar_estado_de_animo(client, user_headers):
    for level in (2, 4):
        assert client.post("/api/moods", json={"level": level}, headers=user_headers).status_code == 201
    history = client.get("/api/moods", headers=user_headers).json()
    assert [item["level"] for item in history] == [4, 2]


def test_cp22_estado_de_animo_invalido(client, user_headers):
    assert client.post("/api/moods", json={"level": 0}, headers=user_headers).status_code == 422


def test_cp23_crear_y_leer_entrada_del_diario(client, user_headers):
    created = client.post("/api/diary", json=ENTRY, headers=user_headers)
    assert created.status_code == 201
    entry_id = created.json()["id"]
    assert client.get(f"/api/diary/{entry_id}", headers=user_headers).json()["title"] == ENTRY["title"]


def test_cp24_diario_se_guarda_cifrado(client, user_headers):
    from app.database import SessionLocal
    from app.models import DiaryEntry

    client.post("/api/diary", json=ENTRY, headers=user_headers)
    with SessionLocal() as db:
        stored = db.query(DiaryEntry).one()
        assert "caminar" not in stored.content_encrypted
        assert stored.title_encrypted != ENTRY["title"]


def test_cp25_usuario_no_puede_ver_entradas_ajenas(client, user_headers):
    entry_id = client.post("/api/diary", json=ENTRY, headers=user_headers).json()["id"]
    other = register(client, email="otro@correo.co")
    assert client.get(f"/api/diary/{entry_id}", headers=other).status_code == 404
    assert client.get("/api/diary", headers=other).json() == []
    assert client.delete(f"/api/diary/{entry_id}", headers=other).status_code == 404


def _set_entry_date(entry_id: int, value: str) -> None:
    """La API fecha las entradas con el día de hoy; las pruebas de historial las mueven en la base."""
    from app.database import SessionLocal
    from app.models import DiaryEntry

    with SessionLocal() as db:
        db.get(DiaryEntry, entry_id).entry_date = date.fromisoformat(value)
        db.commit()


def _create_entry(client, headers, entry_date: str | None = None, **changes) -> int:
    entry_id = client.post("/api/diary", json={**ENTRY, **changes}, headers=headers).json()["id"]
    if entry_date:
        _set_entry_date(entry_id, entry_date)
    return entry_id


def test_cp26_filtros_del_diario(client, user_headers):
    _create_entry(client, user_headers, "2026-11-20")
    _create_entry(client, user_headers, "2026-10-03", mood=2, title="Pensar en palabras",
                  content="Escribir me ayudó a reconocer lo que sentía.")
    assert len(client.get("/api/diary", params={"mood": 2}, headers=user_headers).json()) == 1
    assert len(client.get("/api/diary", params={"month": "2026-11"}, headers=user_headers).json()) == 1
    assert len(client.get("/api/diary", params={"q": "ESCRIBIR"}, headers=user_headers).json()) == 1
    assert client.get("/api/diary", params={"month": "2026-13"}, headers=user_headers).status_code == 422


def test_cp27_diario_ordenado_mas_recientes_primero(client, user_headers):
    _create_entry(client, user_headers, "2026-09-01")
    _create_entry(client, user_headers, "2026-11-20")
    _create_entry(client, user_headers)
    dates = [entry["entry_date"] for entry in client.get("/api/diary", headers=user_headers).json()]
    assert dates == sorted(dates, reverse=True)


def test_cp28_eliminar_entrada(client, user_headers):
    entry_id = client.post("/api/diary", json=ENTRY, headers=user_headers).json()["id"]
    assert client.delete(f"/api/diary/{entry_id}", headers=user_headers).status_code == 200
    assert client.get(f"/api/diary/{entry_id}", headers=user_headers).status_code == 404


def test_cp29_validaciones_del_diario(client, user_headers):
    assert client.post("/api/diary", json={**ENTRY, "content": "   "}, headers=user_headers).status_code == 422
    assert client.post("/api/diary", json={**ENTRY, "content": "x" * 5001}, headers=user_headers).status_code == 422


def test_cp30_texto_con_html_se_guarda_como_texto(client, user_headers):
    payload = {**ENTRY, "content": "<script>alert('x')</script>"}
    body = client.post("/api/diary", json=payload, headers=user_headers).json()
    assert body["content"] == payload["content"]  # La web lo pinta con textContent, nunca como HTML.


def test_cp31_favoritos_marcar_listar_y_quitar(client, user_headers):
    assert client.post("/api/favorites/3", headers=user_headers).status_code == 201
    client.post("/api/favorites/3", headers=user_headers)  # Repetir no duplica.
    favorites = client.get("/api/favorites", headers=user_headers).json()
    assert [fav["id"] for fav in favorites] == [3]
    assert client.get("/api/exercises/3", headers=user_headers).json()["is_favorite"] is True
    client.delete("/api/favorites/3", headers=user_headers)
    assert client.get("/api/favorites", headers=user_headers).json() == []


def test_cp31b_favorito_de_ejercicio_inexistente(client, user_headers):
    assert client.post("/api/favorites/999", headers=user_headers).status_code == 404


def test_cp32_recursos_y_lineas_de_ayuda_son_publicos(client):
    assert len(client.get("/api/resources").json()) == 5
    numbers = [line["number"] for line in client.get("/api/help-lines").json()]
    assert "106" in numbers and "123" in numbers


# --- Fecha automática y paginación del diario (CP-39 a CP-44) ---------------

def test_cp39_entrada_sin_fecha_usa_la_de_hoy_en_colombia(client, user_headers):
    payload = {key: value for key, value in ENTRY.items() if key != "entry_date"}
    created = client.post("/api/diary", json=payload, headers=user_headers)
    assert created.status_code == 201
    assert created.json()["entry_date"] == local_today().isoformat()


def test_cp40_fecha_enviada_por_el_cliente_se_ignora_al_crear(client, user_headers):
    for sent in ("2020-01-01", (local_today() + timedelta(days=2)).isoformat()):
        created = client.post("/api/diary", json={**ENTRY, "entry_date": sent}, headers=user_headers)
        assert created.status_code == 201
        assert created.json()["entry_date"] == local_today().isoformat()


def test_cp41_las_entradas_no_se_pueden_editar(client, user_headers):
    entry_id = _create_entry(client, user_headers, "2026-10-03")
    response = client.put(f"/api/diary/{entry_id}", json={**ENTRY, "title": "Otro"}, headers=user_headers)
    assert response.status_code == 405
    assert response.json()["detail"].startswith("Las entradas del diario no se pueden editar")
    assert response.headers["Allow"] == "GET, DELETE"
    stored = client.get(f"/api/diary/{entry_id}", headers=user_headers).json()
    assert stored["title"] == ENTRY["title"] and stored["entry_date"] == "2026-10-03"


def test_cp42_fecha_local_usa_hora_de_colombia(monkeypatch):
    from datetime import datetime, timezone

    from app.services import clock

    class FakeDatetime(datetime):
        @classmethod
        def now(cls, tz=None):  # 3 de enero a las 02:00 UTC = 2 de enero a las 21:00 en Bogotá
            return datetime(2027, 1, 3, 2, 0, tzinfo=timezone.utc).astimezone(tz)

    monkeypatch.setattr(clock, "datetime", FakeDatetime)
    assert clock.local_today() == date(2027, 1, 2)


def test_cp43_paginacion_del_diario_con_total(client, user_headers):
    for day in range(1, 8):
        _create_entry(client, user_headers, f"2026-11-{day:02d}", title=f"Entrada {day}")
    first = client.get("/api/diary", params={"limit": 3}, headers=user_headers)
    assert first.headers["X-Total-Count"] == "7"
    assert [entry["title"] for entry in first.json()] == ["Entrada 7", "Entrada 6", "Entrada 5"]
    last = client.get("/api/diary", params={"limit": 3, "offset": 6}, headers=user_headers).json()
    assert [entry["title"] for entry in last] == ["Entrada 1"]
    assert len(client.get("/api/diary", headers=user_headers).json()) == 7  # Sin limit: todas, como antes.
    assert client.get("/api/diary", params={"offset": 10}, headers=user_headers).json() == []


def test_cp44_paginacion_combina_con_busqueda_y_valida_limites(client, user_headers):
    for day in range(1, 6):
        _create_entry(client, user_headers, f"2026-11-{day:02d}", content=f"Caminé por el parque {day}")
    _create_entry(client, user_headers, "2026-11-10", content="Escribí una carta")
    page = client.get("/api/diary", params={"q": "parque", "limit": 2, "offset": 2}, headers=user_headers)
    assert page.headers["X-Total-Count"] == "5"
    assert [entry["content"][-1] for entry in page.json()] == ["3", "2"]
    for params in ({"limit": 0}, {"limit": 51}, {"offset": -1}):
        assert client.get("/api/diary", params=params, headers=user_headers).status_code == 422
