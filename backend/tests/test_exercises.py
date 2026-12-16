"""Pruebas de RF2, RF3 y RF4 (casos CP-11 a CP-20 y CP-45)."""
import pytest

NEW_EXERCISE = {
    "title": "Respiración cuadrada", "description": "Inhala, sostén, exhala y sostén en cuatro tiempos.",
    "category": "respiracion", "format": "guia_visual", "duration_min": 4,
    "steps": ["Inhala 4", "Sostén 4", "Exhala 4", "Sostén 4"], "breathing_pattern": "4-4-4-4",
}


def test_cp11_catalogo_inicial_tiene_diez_ejercicios(client):
    exercises = client.get("/api/exercises").json()
    assert len(exercises) == 10
    assert exercises[0]["featured"] is True


def test_cp12_busqueda_ignora_tildes_y_mayusculas(client):
    with_accent = client.get("/api/exercises", params={"q": "RESPIRACIÓN"}).json()
    without_accent = client.get("/api/exercises", params={"q": "respiracion"}).json()
    assert with_accent == without_accent
    assert len(with_accent) >= 3


@pytest.mark.parametrize("category", ["respiracion", "calma", "movimiento"])
def test_cp13_filtro_por_categoria(client, category):
    exercises = client.get("/api/exercises", params={"category": category}).json()
    assert exercises
    assert all(exercise["category"] == category for exercise in exercises)


def test_cp14_filtros_combinados_categoria_y_duracion(client):
    exercises = client.get("/api/exercises", params={"category": "calma", "max_duration": 5}).json()
    assert [exercise["title"] for exercise in exercises] == ["Vuelve al presente"]


def test_cp15_busqueda_sin_resultados(client):
    assert client.get("/api/exercises", params={"q": "zzzz"}).json() == []


def test_cp15b_categoria_invalida(client):
    assert client.get("/api/exercises", params={"category": "otra"}).status_code == 422


@pytest.mark.parametrize("mood,expected_category", [(1, "respiracion"), (2, "respiracion"), (3, "calma"), (4, "movimiento"), (5, "calma")])
def test_cp16_recomendacion_segun_estado_de_animo(client, mood, expected_category):
    body = client.get("/api/exercises/recommendations", params={"mood": mood}).json()
    assert body["reason"]
    assert len(body["exercises"]) == 3
    assert body["exercises"][0]["category"] == expected_category


def test_cp16b_recomendacion_prioriza_favoritos(client, user_headers):
    client.post("/api/favorites/8", headers=user_headers)
    body = client.get("/api/exercises/recommendations", params={"mood": 1}, headers=user_headers).json()
    assert body["exercises"][0]["id"] == 8


def test_cp17_estado_de_animo_fuera_de_rango(client):
    assert client.get("/api/exercises/recommendations", params={"mood": 7}).status_code == 422


def test_cp18_usuario_normal_no_puede_crear_ejercicios(client, user_headers):
    response = client.post("/api/exercises", json=NEW_EXERCISE, headers=user_headers)
    assert response.status_code == 403


def test_cp19_admin_crea_edita_y_elimina_ejercicio(client, admin_headers):
    created = client.post("/api/exercises", json=NEW_EXERCISE, headers=admin_headers)
    assert created.status_code == 201
    exercise_id = created.json()["id"]
    updated = client.put(
        f"/api/exercises/{exercise_id}", json={**NEW_EXERCISE, "duration_min": 6}, headers=admin_headers
    )
    assert updated.json()["duration_min"] == 6
    assert client.delete(f"/api/exercises/{exercise_id}", headers=admin_headers).status_code == 200
    assert client.get(f"/api/exercises/{exercise_id}").status_code == 404


def test_cp19b_ejercicio_inactivo_no_se_muestra_al_publico(client, admin_headers):
    client.put("/api/exercises/2", json={**NEW_EXERCISE, "active": False}, headers=admin_headers)
    public_ids = [exercise["id"] for exercise in client.get("/api/exercises").json()]
    admin_ids = [ex["id"] for ex in client.get("/api/exercises", params={"include_inactive": True}, headers=admin_headers).json()]
    assert 2 not in public_ids
    assert 2 in admin_ids


def test_cp20_patron_de_respiracion_invalido(client, admin_headers):
    response = client.post("/api/exercises", json={**NEW_EXERCISE, "breathing_pattern": "abc"}, headers=admin_headers)
    assert response.status_code == 422


def test_registrar_ejercicio_completado(client, user_headers):
    assert client.post("/api/exercises/2/complete", headers=user_headers).status_code == 201
    assert client.post("/api/exercises/999/complete", headers=user_headers).status_code == 404


def test_cp45_pasos_de_respiracion_indican_la_unidad():
    """Un paso como "Exhala 4" es ambiguo: los tiempos deben decir "durante N segundos"."""
    import re

    from app.seed import EXERCISES

    timed_breathing = re.compile(r"^(Inhala|Exhala|Sostén)\b.*\d")
    steps = [step for exercise in EXERCISES for step in exercise["steps"] if timed_breathing.search(step)]
    assert steps, "Debe haber pasos de respiración con tiempo"
    assert all("segundos" in step for step in steps), steps
    all_steps = [step for exercise in EXERCISES for step in exercise["steps"]]
    loose_times = [step for step in all_steps if re.search(r"(?<!durante )\b\d+ segundos", step)]
    assert not loose_times, f'Los tiempos deben decir "durante N segundos": {loose_times}'
