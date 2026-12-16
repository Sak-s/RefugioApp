"""RF1 · Mi espacio: gestión de la cuenta (perfil, contraseña, correo y descarga de datos).

Todas las rutas requieren ``Authorization: Bearer <token>``. Cambiar la contraseña o el
correo cierra las demás sesiones: los tokens anteriores responden 401 y el dispositivo que
hizo el cambio recibe uno nuevo. Contrato: refugio-disenos/CONTRATO-MI-ESPACIO.md.
"""
from fastapi import APIRouter, HTTPException, Response, status

from ..deps import CurrentUser, DbSession
from ..models import User
from ..schemas import (
    EmailChangeIn, EmailCodeIn, ExportOut, MessageOut, PasswordChangeIn, ProfileIn, TokenOut, UserOut,
)
from ..security import hash_password, verify_password
from ..services import account
from .auth import token_response
from .diary import _to_out as diary_to_out

router = APIRouter(prefix="/api/auth/me", tags=["Mi espacio"])

ERRORS_400_429 = {400: {"description": "Contraseña actual incorrecta"},
                  429: {"description": "Demasiados intentos (5 fallos → 15 minutos)"}}


@router.patch("", response_model=UserOut, responses={422: {"description": "Nombre o teléfono no válidos"}})
def update_profile(data: ProfileIn, db: DbSession, user: CurrentUser) -> User:
    """Cambia el nombre y/o el teléfono (E.164). Solo se tocan los campos enviados;
    ``phone`` en null o "" borra el teléfono."""
    if data.name is not None:
        user.name = data.name
    if "phone" in data.model_fields_set:
        user.phone = data.phone
    db.commit()
    return user


@router.post("/password", response_model=TokenOut, responses=ERRORS_400_429)
def change_password(data: PasswordChangeIn, db: DbSession, user: CurrentUser) -> TokenOut:
    """Cambia la contraseña, cierra las demás sesiones y devuelve un token nuevo."""
    account.check_current_password(user, data.current_password)
    if verify_password(data.new_password, user.password_hash):
        raise HTTPException(status.HTTP_400_BAD_REQUEST, "La contraseña nueva debe ser distinta de la actual")
    user.password_hash = hash_password(data.new_password)
    account.end_other_sessions(user)
    db.commit()
    return token_response(user, data.remember)


@router.post("/email", response_model=MessageOut,
             responses={**ERRORS_400_429, 409: {"description": "El correo ya está en uso"},
                        503: {"description": "No se pudo enviar el correo"}})
def request_email_change(data: EmailChangeIn, db: DbSession, user: CurrentUser) -> MessageOut:
    """Paso 1: envía un código de 6 dígitos (vence en 15 min) al correo nuevo.
    El correo actual no cambia todavía; queda en ``pending_email``."""
    account.check_current_password(user, data.current_password)
    return MessageOut(message=account.start_email_change(db, user, data.new_email.lower()))


@router.post("/email/verify", response_model=TokenOut,
             responses={400: {"description": "Código incorrecto, vencido o agotado (5 intentos)"},
                        409: {"description": "El correo ya está en uso"}})
def verify_email_change(data: EmailCodeIn, db: DbSession, user: CurrentUser) -> TokenOut:
    """Paso 2: confirma el código, cambia el correo, avisa al anterior y cierra las demás sesiones."""
    account.confirm_email_change(db, user, data.code)
    return token_response(user, data.remember)


@router.post("/email/resend", response_model=MessageOut,
             responses={400: {"description": "No hay cambio de correo pendiente"},
                        429: {"description": "Solo un reenvío por minuto"}})
def resend_email_code(db: DbSession, user: CurrentUser) -> MessageOut:
    """Envía un código nuevo al correo pendiente (máximo uno por minuto)."""
    return MessageOut(message=account.resend_code(db, user))


@router.delete("/email/pending", response_model=MessageOut)
def cancel_email_change(db: DbSession, user: CurrentUser) -> MessageOut:
    """Cancela el cambio de correo pendiente, si lo hay."""
    account.cancel_email_change(db, user)
    return MessageOut(message="Cancelamos el cambio de correo. Tu correo sigue siendo el mismo.")


@router.get("/export", response_model=ExportOut)
def export_my_data(response: Response, db: DbSession, user: CurrentUser) -> ExportOut:
    """Derecho de acceso (Ley 1581): perfil, historial de ánimo, diario descifrado,
    favoritos y ejercicios completados. Solo los datos de quien hace la petición."""
    response.headers["Cache-Control"] = "no-store"
    return account.export_user_data(db, user, diary_to_out)
