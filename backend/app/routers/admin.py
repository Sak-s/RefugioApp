"""Reportes agregados y anónimos para el rol administrador/orientador."""
from collections import Counter

from fastapi import APIRouter
from sqlalchemy import func, select

from ..deps import AdminUser, DbSession
from ..models import DiaryEntry, Exercise, ExerciseCompletion, MoodLog, User
from ..schemas import StatsOut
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
