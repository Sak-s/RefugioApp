"""Reglas de la gestión de cuenta en Mi espacio.

- Verificar la contraseña actual con el mismo límite de intentos del inicio de sesión.
- Cambiar el correo en dos pasos: código de 6 dígitos al correo nuevo, luego confirmar.
- Reunir todos los datos de la persona para descargarlos (Ley 1581).
"""
from __future__ import annotations

import math
from datetime import datetime, timedelta, timezone

from fastapi import HTTPException, status
from sqlalchemy import delete, select
from sqlalchemy.orm import Session

from ..config import settings
from ..deps import too_many_attempts
from ..models import EmailCode, Exercise, PasswordReset, User
from ..schemas import ExportExerciseOut, ExportOut, ExportProfileOut, MoodOut
from ..security import (
    hash_verification_code, login_limiter, new_reset_token, new_verification_code, same_hash, verify_password,
)
from .clock import as_utc
from .mailer import MailDeliveryError, send_mail, send_notice

WRONG_PASSWORD = "La contraseña actual no es correcta"
INVALID_CODE = "El código no es válido o ya venció"
EMAIL_IN_USE = "Ya existe una cuenta con ese correo"
NO_PENDING_EMAIL = "No tienes un cambio de correo pendiente. Pide uno nuevo desde Mi espacio."
MAIL_UNAVAILABLE = "No pudimos enviar el correo. Intenta de nuevo en unos minutos."


def _now() -> datetime:
    return datetime.now(timezone.utc)


# --- Contraseña actual ------------------------------------------------------

def check_current_password(user: User, password: str) -> None:
    """400 si no coincide; 429 tras 5 fallos (clave propia, no bloquea el inicio de sesión)."""
    key = f"cuenta:{user.id}"
    if login_limiter.is_blocked(key):
        raise too_many_attempts()
    if not verify_password(password, user.password_hash):
        login_limiter.register_failure(key)
        raise HTTPException(status.HTTP_400_BAD_REQUEST, WRONG_PASSWORD)
    login_limiter.reset(key)


def end_other_sessions(user: User) -> None:
    """Sube la versión de sesión: todos los tokens emitidos antes dejan de servir."""
    user.token_version = (user.token_version or 0) + 1


# --- Enlace para crear una contraseña ---------------------------------------

def send_password_link(db: Session, user: User, subject: str, intro: str) -> None:
    """Genera un enlace temporal de un solo uso y lo envía al correo de la persona."""
    token, token_hash = new_reset_token()
    db.add(PasswordReset(user_id=user.id, token_hash=token_hash,
                         expires_at=_now() + timedelta(minutes=settings.reset_token_minutes)))
    db.commit()
    send_notice(user.email, subject,
                f"{intro} abre este enlace: {settings.public_url}/restablecer.html?token={token}\n"
                f"Vence en {settings.reset_token_minutes} minutos. Si no lo pediste, ignora este correo.")


# --- Cambio de correo -------------------------------------------------------

def mask_email(email: str) -> str:
    """ana@correo.co -> a***@correo.co"""
    local, _, domain = email.partition("@")
    return f"{local[:1]}***@{domain}"


def ensure_email_available(db: Session, email: str, user: User) -> None:
    if email == user.email:
        raise HTTPException(status.HTTP_400_BAD_REQUEST, "Ese ya es tu correo actual")
    if db.scalar(select(User.id).where(User.email == email, User.id != user.id)):
        raise HTTPException(status.HTTP_409_CONFLICT, EMAIL_IN_USE)


def start_email_change(db: Session, user: User, new_email: str) -> str:
    """Deja el correo como pendiente y envía el código. El correo actual no cambia aún."""
    ensure_email_available(db, new_email, user)
    user.pending_email = new_email
    return _send_code(db, user)


def resend_code(db: Session, user: User) -> str:
    """Código nuevo al correo pendiente, como máximo uno por minuto."""
    if not user.pending_email:
        raise HTTPException(status.HTTP_400_BAD_REQUEST, NO_PENDING_EMAIL)
    wait = _seconds_until_resend(_current_code(db, user))
    if wait > 0:
        raise HTTPException(
            status.HTTP_429_TOO_MANY_REQUESTS,
            f"Espera {wait} segundos antes de pedir otro código.",
            headers={"Retry-After": str(wait)},
        )
    return _send_code(db, user)


def confirm_email_change(db: Session, user: User, code: str) -> None:
    """Cambia el correo si el código es válido y avisa al correo anterior."""
    record = _current_code(db, user)
    if not user.pending_email or not _is_usable(record):
        raise HTTPException(status.HTTP_400_BAD_REQUEST, INVALID_CODE)
    if not same_hash(record.code_hash, hash_verification_code(user.id, code.strip())):
        record.attempts += 1
        db.commit()
        raise HTTPException(status.HTTP_400_BAD_REQUEST, INVALID_CODE)
    new_email = user.pending_email
    ensure_email_available(db, new_email, user)  # Alguien pudo registrarse con él mientras tanto.
    old_email, user.email, user.pending_email = user.email, new_email, None
    end_other_sessions(user)
    db.delete(record)
    db.commit()
    send_notice(old_email, "Tu correo de Refugio cambió",
                f"El correo de tu cuenta de Refugio ahora es {mask_email(new_email)}.\n"
                "Si no fuiste tú, escríbenos de inmediato y cambia tu contraseña.")


def cancel_email_change(db: Session, user: User) -> None:
    user.pending_email = None
    db.execute(delete(EmailCode).where(EmailCode.user_id == user.id))
    db.commit()


def _current_code(db: Session, user: User) -> EmailCode | None:
    return db.scalar(select(EmailCode).where(EmailCode.user_id == user.id))


def _is_usable(record: EmailCode | None) -> bool:
    return (record is not None and record.attempts < settings.max_code_attempts
            and as_utc(record.expires_at) > _now())


def _seconds_until_resend(record: EmailCode | None) -> int:
    if record is None:
        return 0
    elapsed = (_now() - as_utc(record.created_at)).total_seconds()
    return max(0, math.ceil(settings.code_resend_seconds - elapsed))


def _send_code(db: Session, user: User) -> str:
    """Reemplaza el código vigente, lo envía y confirma. Si el envío falla, no se guarda nada."""
    code = new_verification_code()
    db.execute(delete(EmailCode).where(EmailCode.user_id == user.id))
    db.add(EmailCode(user_id=user.id, code_hash=hash_verification_code(user.id, code),
                     expires_at=_now() + timedelta(minutes=settings.email_code_minutes)))
    try:
        send_mail(user.pending_email, "Tu código de verificación de Refugio",
                  f"Tu código para confirmar este correo en Refugio es: {code}\n"
                  f"Vence en {settings.email_code_minutes} minutos. Si no lo pediste, ignora este correo.")
    except MailDeliveryError:
        db.rollback()
        raise HTTPException(status.HTTP_503_SERVICE_UNAVAILABLE, MAIL_UNAVAILABLE) from None
    db.commit()
    return (f"Te enviamos un código de 6 dígitos a {mask_email(user.pending_email)}. "
            f"Vence en {settings.email_code_minutes} minutos.")


# --- Descargar mis datos ----------------------------------------------------

def export_user_data(db: Session, user: User, diary_to_out) -> ExportOut:
    """Perfil, ánimo, diario descifrado, favoritos y ejercicios completados de la persona."""
    titles = dict(db.execute(select(Exercise.id, Exercise.title)).all())

    def exercise_ref(item) -> ExportExerciseOut:
        return ExportExerciseOut(exercise_id=item.exercise_id, title=titles.get(item.exercise_id, ""),
                                 created_at=item.created_at)

    return ExportOut(
        exported_at=_now(),
        profile=ExportProfileOut.model_validate(user, from_attributes=True),
        moods=[MoodOut.model_validate(mood) for mood in user.moods],
        diary=[diary_to_out(entry) for entry in user.entries],
        favorites=[exercise_ref(item) for item in user.favorites],
        completions=[exercise_ref(item) for item in user.completions],
    )
