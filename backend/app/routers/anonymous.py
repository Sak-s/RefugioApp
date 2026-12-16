"""Visitantes sin cuenta: pueden ver el catálogo y hacer UN ejercicio de prueba.

El identificador es un UUID aleatorio que guarda el cliente. Si se borra, la prueba
puede repetirse: es una cortesía de producto, no un control de seguridad.
"""
from datetime import datetime, timezone

from fastapi import APIRouter, Depends, HTTPException, Request, status

from ..config import settings
from ..deps import DbSession
from ..models import Exercise
from ..schemas import AnonymousStatusOut, AnonymousTrialIn, AnonymousVisitIn
from ..security import anonymous_limiter
from ..services.anonymous import get_or_create

TRIAL_USED = "Ya usaste tu ejercicio de prueba. Crea una cuenta gratis para seguir."


def rate_limited(request: Request) -> None:
    """La IP solo se usa en memoria para contar peticiones; nunca se guarda."""
    client = request.client.host if request.client else "desconocido"
    if not anonymous_limiter.allow(client):
        raise HTTPException(
            status.HTTP_429_TOO_MANY_REQUESTS,
            f"Demasiadas solicitudes. Espera un minuto e intenta de nuevo "
            f"(máximo {settings.anonymous_requests_per_minute} por minuto).",
        )


router = APIRouter(prefix="/api/anonymous", tags=["Visitantes anónimos"], dependencies=[Depends(rate_limited)])


@router.post("/visit", response_model=AnonymousStatusOut)
def visit(data: AnonymousVisitIn, db: DbSession) -> AnonymousStatusOut:
    """Cuenta al visitante la primera vez que se ve su id y dice si aún tiene la prueba."""
    visitor = get_or_create(db, data.anon_id)
    return AnonymousStatusOut(trial_available=visitor.trial_used_at is None)


@router.post("/trial", response_model=AnonymousStatusOut, status_code=status.HTTP_201_CREATED)
def use_trial(data: AnonymousTrialIn, db: DbSession) -> AnonymousStatusOut:
    exercise = db.get(Exercise, data.exercise_id)
    if exercise is None or not exercise.active:
        raise HTTPException(status.HTTP_404_NOT_FOUND, "El ejercicio no existe")
    visitor = get_or_create(db, data.anon_id)
    if visitor.trial_used_at is not None:
        raise HTTPException(status.HTTP_403_FORBIDDEN, TRIAL_USED)
    visitor.trial_used_at = datetime.now(timezone.utc)
    db.commit()
    return AnonymousStatusOut(trial_available=False)
