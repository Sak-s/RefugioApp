"""RF2 · Contenidos saludables, RF3 · búsqueda y RF4 · recomendaciones."""
from typing import Annotated

from fastapi import APIRouter, HTTPException, Query, status

from ..deps import AdminUser, CurrentUser, DbSession, OptionalUser
from ..models import Exercise, ExerciseCompletion
from ..schemas import Category, ExerciseIn, ExerciseOut, MessageOut, RecommendationOut
from ..services import exercises as service

router = APIRouter(prefix="/api/exercises", tags=["Ejercicios"])


def _get_or_404(db, exercise_id: int) -> Exercise:
    exercise = db.get(Exercise, exercise_id)
    if exercise is None:
        raise HTTPException(status.HTTP_404_NOT_FOUND, "El ejercicio no existe")
    return exercise


@router.get("", response_model=list[ExerciseOut])
def list_exercises(
    db: DbSession,
    user: OptionalUser,
    q: Annotated[str | None, Query(max_length=80)] = None,
    category: Category | None = None,
    max_duration: Annotated[int | None, Query(ge=1, le=60)] = None,
    include_inactive: bool = False,
) -> list[ExerciseOut]:
    show_inactive = include_inactive and user is not None and user.role == "admin"
    found = service.search(db, q, category, max_duration, show_inactive)
    favorites = service.favorite_ids_for(db, user.id if user else None)
    return [service.to_out(exercise, favorites) for exercise in found]


@router.get("/recommendations", response_model=RecommendationOut)
def recommendations(
    db: DbSession, user: OptionalUser, mood: Annotated[int, Query(ge=1, le=5)]
) -> RecommendationOut:
    favorites = service.favorite_ids_for(db, user.id if user else None)
    reason, chosen = service.recommend(db, mood, favorites)
    return RecommendationOut(
        mood=mood, reason=reason, exercises=[service.to_out(ex, favorites) for ex in chosen]
    )


@router.get("/{exercise_id}", response_model=ExerciseOut)
def get_exercise(exercise_id: int, db: DbSession, user: OptionalUser) -> ExerciseOut:
    favorites = service.favorite_ids_for(db, user.id if user else None)
    return service.to_out(_get_or_404(db, exercise_id), favorites)


@router.post("/{exercise_id}/complete", response_model=MessageOut, status_code=status.HTTP_201_CREATED)
def complete_exercise(exercise_id: int, db: DbSession, user: CurrentUser) -> MessageOut:
    _get_or_404(db, exercise_id)
    db.add(ExerciseCompletion(user_id=user.id, exercise_id=exercise_id))
    db.commit()
    return MessageOut(message="¡Bien hecho! Ejercicio registrado")


@router.post("", response_model=ExerciseOut, status_code=status.HTTP_201_CREATED)
def create_exercise(data: ExerciseIn, db: DbSession, _admin: AdminUser) -> ExerciseOut:
    exercise = service.apply_input(Exercise(), data)
    db.add(exercise)
    db.commit()
    return service.to_out(exercise)


@router.put("/{exercise_id}", response_model=ExerciseOut)
def update_exercise(exercise_id: int, data: ExerciseIn, db: DbSession, _admin: AdminUser) -> ExerciseOut:
    exercise = service.apply_input(_get_or_404(db, exercise_id), data)
    db.commit()
    return service.to_out(exercise)


@router.delete("/{exercise_id}", response_model=MessageOut)
def delete_exercise(exercise_id: int, db: DbSession, _admin: AdminUser) -> MessageOut:
    db.delete(_get_or_404(db, exercise_id))
    db.commit()
    return MessageOut(message="Ejercicio eliminado")
