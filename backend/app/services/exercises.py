"""Lógica de negocio de ejercicios: búsqueda, conversión y recomendaciones."""
from __future__ import annotations

import json

from sqlalchemy import select
from sqlalchemy.orm import Session

from ..models import Exercise, Favorite
from ..schemas import ExerciseIn, ExerciseOut
from .text import matches

MOOD_LABELS = {1: "Agobio", 2: "Inquietud", 3: "Neutral", 4: "Bien", 5: "Calma"}

# Regla de recomendación por estado de ánimo: (categorías priorizadas, duración máx., motivo)
RECOMMENDATION_RULES: dict[int, tuple[list[str], int, str]] = {
    1: (["respiracion"], 5, "Cuando hay agobio, una respiración corta ayuda a bajar el ritmo."),
    2: (["respiracion", "calma"], 5, "La inquietud se suaviza llevando la atención a la respiración."),
    3: (["calma", "respiracion"], 10, "Un momento de calma puede ayudarte a conectar con el presente."),
    4: (["movimiento", "calma"], 15, "Aprovecha que te sientes bien para moverte con suavidad."),
    5: (["calma", "movimiento"], 15, "Mantén la calma con un paisaje sonoro o un paseo atento."),
}


def to_out(exercise: Exercise, favorite_ids: set[int] | None = None) -> ExerciseOut:
    return ExerciseOut(
        id=exercise.id,
        title=exercise.title,
        description=exercise.description,
        category=exercise.category,
        format=exercise.format,
        duration_min=exercise.duration_min,
        steps=json.loads(exercise.steps or "[]"),
        breathing_pattern=exercise.breathing_pattern,
        featured=exercise.featured,
        active=exercise.active,
        reviewed_at=exercise.reviewed_at,
        is_favorite=exercise.id in (favorite_ids or set()),
    )


def apply_input(exercise: Exercise, data: ExerciseIn) -> Exercise:
    values = data.model_dump()
    values["steps"] = json.dumps(values["steps"], ensure_ascii=False)
    for key, value in values.items():
        setattr(exercise, key, value)
    return exercise


def favorite_ids_for(db: Session, user_id: int | None) -> set[int]:
    if user_id is None:
        return set()
    rows = db.scalars(select(Favorite.exercise_id).where(Favorite.user_id == user_id))
    return set(rows)


def search(
    db: Session,
    query: str | None = None,
    category: str | None = None,
    max_duration: int | None = None,
    include_inactive: bool = False,
) -> list[Exercise]:
    """Filtra por categoría y duración en SQL, y por texto sin tildes en Python."""
    statement = select(Exercise).order_by(Exercise.featured.desc(), Exercise.id)
    if not include_inactive:
        statement = statement.where(Exercise.active.is_(True))
    if category:
        statement = statement.where(Exercise.category == category)
    if max_duration:
        statement = statement.where(Exercise.duration_min <= max_duration)
    exercises = list(db.scalars(statement))
    if query:
        exercises = [ex for ex in exercises if matches(query, ex.title, ex.description)]
    return exercises


def recommend(db: Session, mood: int, favorite_ids: set[int], limit: int = 3) -> tuple[str, list[Exercise]]:
    """Ordena los ejercicios según la regla del estado de ánimo y los favoritos."""
    categories, max_duration, reason = RECOMMENDATION_RULES[mood]

    def score(exercise: Exercise) -> tuple[int, int, int]:
        category_rank = categories.index(exercise.category) if exercise.category in categories else len(categories)
        fits_time = 0 if exercise.duration_min <= max_duration else 1
        not_favorite = 0 if exercise.id in favorite_ids else 1
        return category_rank, fits_time, not_favorite

    ranked = sorted(search(db), key=score)
    return reason, ranked[:limit]
