"""Rol administrador/orientador: reportes agregados y anónimos, y gestión de cuentas."""
from collections import Counter
from typing import Annotated, Literal

from fastapi import APIRouter, Query, status
from sqlalchemy import func, select

from ..deps import AdminUser, DbSession
from ..models import DiaryEntry, Exercise, ExerciseCompletion, MoodLog, User
from ..schemas import AdminUserEditIn, AdminUserIn, AdminUserOut, MessageOut, StatsOut, UsersPageOut
from ..services import users
from ..services.anonymous import anonymous_stats
from ..services.exercises import MOOD_LABELS

router = APIRouter(prefix="/api/admin", tags=["Administración"])


def _count(db, model) -> int:
    return db.scalar(select(func.count()).select_from(model)) or 0


@router.get("/stats", response_model=StatsOut)
def stats(db: DbSession, _admin: AdminUser) -> StatsOut:
    """No expone contenido del diario ni datos que identifiquen a una persona."""
    mood_counts = Counter(db.scalars(select(MoodLog.level)))
    months = Counter(day.strftime("%Y-%m") for day in db.scalars(select(DiaryEntry.entry_date)))
    top_rows = db.execute(
        select(Exercise.title, func.count(ExerciseCompletion.id).label("total"))
        .join(ExerciseCompletion, ExerciseCompletion.exercise_id == Exercise.id)
        .group_by(Exercise.id)
        .order_by(func.count(ExerciseCompletion.id).desc())
        .limit(5)
    ).all()
    return StatsOut(
        total_users=db.scalar(select(func.count()).select_from(User).where(User.role == "user")) or 0,
        total_entries=_count(db, DiaryEntry),
        total_mood_logs=_count(db, MoodLog),
        total_completions=_count(db, ExerciseCompletion),
        mood_distribution={label: mood_counts.get(level, 0) for level, label in MOOD_LABELS.items()},
        entries_by_month=dict(sorted(months.items())),
        top_exercises=[{"title": title, "total": total} for title, total in top_rows],
        **anonymous_stats(db),
    )


# --- Cuentas ----------------------------------------------------------------

Filter = Annotated[str, Query(max_length=120)]


@router.get("/users-page", response_model=UsersPageOut)
def users_page(
    db: DbSession,
    _admin: AdminUser,
    q: Filter = "",
    id_filter: Filter = "",
    name: Filter = "",
    email: Filter = "",
    role: Filter = "",
    sort: Literal["id", "name", "email", "role"] = "name",
    descending: bool = False,
    limit: Annotated[int, Query(ge=1, le=50)] = 50,
    offset: Annotated[int, Query(ge=0)] = 0,
) -> UsersPageOut:
    """Cuentas filtradas, ordenadas y paginadas, sin contenido privado."""
    column_filters = {"id": id_filter, "name": name, "email": email, "role": role}
    items, total = users.search_page(db, q, column_filters, sort, descending, limit, offset)
    return UsersPageOut(items=[AdminUserOut.model_validate(user) for user in items], total=total)


@router.post("/users", response_model=AdminUserOut, status_code=status.HTTP_201_CREATED,
             responses={409: {"description": "El correo ya está en uso"}})
def create_user(data: AdminUserIn, db: DbSession, _admin: AdminUser):
    return users.create(db, data.name, data.email.lower())


@router.put("/users/{user_id}", response_model=AdminUserOut,
            responses={403: {"description": "Cuenta administradora o intento de cambiar el correo"}})
def update_user(user_id: int, data: AdminUserEditIn, db: DbSession, _admin: AdminUser):
    return users.update(db, user_id, data.name, data.email.lower())


@router.delete("/users/{user_id}", response_model=MessageOut,
               responses={403: {"description": users.ADMIN_PROTECTED}})
def delete_user(user_id: int, db: DbSession, _admin: AdminUser) -> MessageOut:
    users.remove(db, user_id)
    return MessageOut(message="Usuario eliminado")
