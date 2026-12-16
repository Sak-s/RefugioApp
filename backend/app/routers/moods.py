"""RF4 · Registro del estado de ánimo."""
from typing import Annotated

from fastapi import APIRouter, Query, status
from sqlalchemy import select

from ..deps import CurrentUser, DbSession
from ..models import MoodLog
from ..schemas import MoodIn, MoodOut

router = APIRouter(prefix="/api/moods", tags=["Estado de ánimo"])


@router.post("", response_model=MoodOut, status_code=status.HTTP_201_CREATED)
def log_mood(data: MoodIn, db: DbSession, user: CurrentUser) -> MoodLog:
    mood = MoodLog(user_id=user.id, level=data.level)
    db.add(mood)
    db.commit()
    db.refresh(mood)
    return mood


@router.get("", response_model=list[MoodOut])
def mood_history(
    db: DbSession, user: CurrentUser, limit: Annotated[int, Query(ge=1, le=365)] = 30
) -> list[MoodLog]:
    statement = (
        select(MoodLog)
        .where(MoodLog.user_id == user.id)
        .order_by(MoodLog.created_at.desc(), MoodLog.id.desc())
        .limit(limit)
    )
    return list(db.scalars(statement))
