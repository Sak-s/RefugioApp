"""RF5 · Favoritos."""
from fastapi import APIRouter, HTTPException, status
from sqlalchemy import select

from ..deps import CurrentUser, DbSession
from ..models import Exercise, Favorite
from ..schemas import ExerciseOut, MessageOut
from ..services.exercises import to_out

router = APIRouter(prefix="/api/favorites", tags=["Favoritos"])


@router.get("", response_model=list[ExerciseOut])
def list_favorites(db: DbSession, user: CurrentUser) -> list[ExerciseOut]:
    statement = (
        select(Exercise)
        .join(Favorite, Favorite.exercise_id == Exercise.id)
        .where(Favorite.user_id == user.id, Exercise.active.is_(True))
        .order_by(Favorite.created_at.desc())
    )
    exercises = list(db.scalars(statement))
    ids = {exercise.id for exercise in exercises}
    return [to_out(exercise, ids) for exercise in exercises]


@router.post("/{exercise_id}", response_model=MessageOut, status_code=status.HTTP_201_CREATED)
def add_favorite(exercise_id: int, db: DbSession, user: CurrentUser) -> MessageOut:
    if db.get(Exercise, exercise_id) is None:
        raise HTTPException(status.HTTP_404_NOT_FOUND, "El ejercicio no existe")
    exists = db.scalar(
        select(Favorite.id).where(Favorite.user_id == user.id, Favorite.exercise_id == exercise_id)
    )
    if not exists:
        db.add(Favorite(user_id=user.id, exercise_id=exercise_id))
        db.commit()
    return MessageOut(message="Guardado en favoritos")


@router.delete("/{exercise_id}", response_model=MessageOut)
def remove_favorite(exercise_id: int, db: DbSession, user: CurrentUser) -> MessageOut:
    favorite = db.scalar(
        select(Favorite).where(Favorite.user_id == user.id, Favorite.exercise_id == exercise_id)
    )
    if favorite is not None:
        db.delete(favorite)
        db.commit()
    return MessageOut(message="Quitado de favoritos")
