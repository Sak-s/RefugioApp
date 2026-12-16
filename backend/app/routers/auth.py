"""RF1 · Gestión de usuarios: registro, sesión, recuperación y borrado de cuenta."""
from datetime import datetime, timedelta, timezone

from fastapi import APIRouter, HTTPException, status
from sqlalchemy import select

from ..config import settings
from ..deps import CurrentUser, DbSession, too_many_attempts
from ..models import PasswordReset, User
from ..schemas import (
    ForgotPasswordIn, LoginIn, MessageOut, RegisterIn, ResetPasswordIn, TokenOut, UserOut,
)
from ..services.anonymous import mark_converted
from ..services.clock import as_utc
from ..services.mailer import send_notice
from ..security import (
    create_access_token, hash_password, hash_reset_token, login_limiter, new_reset_token,
    verify_password,
)

router = APIRouter(prefix="/api/auth", tags=["Autenticación"])

INVALID_CREDENTIALS = "Correo o contraseña incorrectos"


def token_response(user: User, remember: bool = False) -> TokenOut:
    """Emite un token con la versión de sesión vigente del usuario."""
    token = create_access_token(user.id, user.role, remember, user.token_version)
    return TokenOut(access_token=token, user=UserOut.model_validate(user))


@router.post("/register", response_model=TokenOut, status_code=status.HTTP_201_CREATED)
def register(data: RegisterIn, db: DbSession) -> TokenOut:
    email = data.email.lower()
    if db.scalar(select(User.id).where(User.email == email)):
        raise HTTPException(status.HTTP_409_CONFLICT, "Ya existe una cuenta con ese correo")
    user = User(name=data.name, email=email, password_hash=hash_password(data.password))
    db.add(user)
    db.commit()
    db.refresh(user)
    mark_converted(db, data.anon_id)
    return token_response(user)


@router.post("/login", response_model=TokenOut)
def login(data: LoginIn, db: DbSession) -> TokenOut:
    email = data.email.lower()
    if login_limiter.is_blocked(email):
        raise too_many_attempts()
    user = db.scalar(select(User).where(User.email == email))
    if user is None or not verify_password(data.password, user.password_hash):
        login_limiter.register_failure(email)
        raise HTTPException(status.HTTP_401_UNAUTHORIZED, INVALID_CREDENTIALS)
    login_limiter.reset(email)
    return token_response(user, data.remember)


@router.get("/me", response_model=UserOut)
def me(user: CurrentUser) -> User:
    return user


@router.delete("/me", response_model=MessageOut)
def delete_account(user: CurrentUser, db: DbSession) -> MessageOut:
    """Derecho de supresión (Ley 1581 de 2012): borra la cuenta y todos sus datos."""
    db.delete(user)
    db.commit()
    return MessageOut(message="Tu cuenta y todos tus datos fueron eliminados")


@router.post("/forgot-password", response_model=MessageOut)
def forgot_password(data: ForgotPasswordIn, db: DbSession) -> MessageOut:
    """Genera un enlace temporal y lo envía con services.mailer (sin SMTP, queda en el log)."""
    user = db.scalar(select(User).where(User.email == data.email.lower()))
    if user is not None:
        token, token_hash = new_reset_token()
        expires = datetime.now(timezone.utc) + timedelta(minutes=settings.reset_token_minutes)
        db.add(PasswordReset(user_id=user.id, token_hash=token_hash, expires_at=expires))
        db.commit()
        send_notice(
            user.email,
            "Restablece tu contraseña de Refugio",
            f"Para crear una contraseña nueva abre este enlace: /restablecer.html?token={token}\n"
            f"Vence en {settings.reset_token_minutes} minutos. Si no lo pediste, ignora este correo.",
        )
    # Mismo mensaje exista o no el correo, para no revelar qué cuentas existen.
    return MessageOut(message="Si el correo está registrado, recibirás un enlace para restablecer tu contraseña")


@router.post("/reset-password", response_model=MessageOut)
def reset_password(data: ResetPasswordIn, db: DbSession) -> MessageOut:
    reset = db.scalar(select(PasswordReset).where(PasswordReset.token_hash == hash_reset_token(data.token)))
    if reset is None or reset.used or as_utc(reset.expires_at) < datetime.now(timezone.utc):
        raise HTTPException(status.HTTP_400_BAD_REQUEST, "El enlace no es válido o ya expiró")
    user = db.get(User, reset.user_id)
    user.password_hash = hash_password(data.new_password)
    reset.used = True
    db.commit()
    return MessageOut(message="Tu contraseña fue actualizada. Ya puedes iniciar sesión")
