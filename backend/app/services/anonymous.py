"""Visitantes anónimos: registro idempotente por UUID, prueba gratis y conversión."""
from datetime import datetime, timezone
from uuid import UUID

from sqlalchemy import func, select
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session

from ..models import AnonymousVisitor


def get_or_create(db: Session, anon_id: UUID) -> AnonymousVisitor:
    """Devuelve el visitante; si es la primera vez que se ve el id, lo crea."""
    key = str(anon_id)
    visitor = db.scalar(select(AnonymousVisitor).where(AnonymousVisitor.anon_id == key))
    if visitor is not None:
        return visitor
    visitor = AnonymousVisitor(anon_id=key)
    db.add(visitor)
    try:
        db.commit()
    except IntegrityError:  # Dos peticiones simultáneas con el mismo id: gana la primera.
        db.rollback()
        return db.scalar(select(AnonymousVisitor).where(AnonymousVisitor.anon_id == key))
    return visitor


def mark_converted(db: Session, anon_id: UUID | None) -> None:
    """Marca la conversión sin guardar a qué usuario corresponde. Ids desconocidos se ignoran."""
    if anon_id is None:
        return
    visitor = db.scalar(select(AnonymousVisitor).where(AnonymousVisitor.anon_id == str(anon_id)))
    if visitor is not None and visitor.converted_at is None:
        visitor.converted_at = datetime.now(timezone.utc)
        db.commit()


def _count(db: Session, *conditions) -> int:
    return db.scalar(select(func.count()).select_from(AnonymousVisitor).where(*conditions)) or 0


def _rate(part: int, whole: int) -> float:
    return round(part * 100 / whole, 1) if whole else 0.0


def anonymous_stats(db: Session) -> dict:
    """Conteos agregados para el panel de administración."""
    used_trial = AnonymousVisitor.trial_used_at.is_not(None)
    converted = AnonymousVisitor.converted_at.is_not(None)
    visitors, trials = _count(db), _count(db, used_trial)
    converted_total, trial_converted = _count(db, converted), _count(db, used_trial, converted)
    return {
        "anonymous_visitors": visitors,
        "anonymous_trials": trials,
        "anonymous_converted": converted_total,
        "anonymous_trial_converted": trial_converted,
        "anonymous_conversion_rate": _rate(converted_total, visitors),
        "anonymous_trial_conversion_rate": _rate(trial_converted, trials),
    }
