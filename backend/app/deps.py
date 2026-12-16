"""Dependencias compartidas por los routers (usuario actual, rol)."""
from typing import Annotated

from fastapi import Depends, HTTPException, status
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
from sqlalchemy.orm import Session

from .config import settings
from .database import get_db
from .models import User
from .security import InvalidTokenError, decode_access_token

bearer = HTTPBearer(auto_error=False)

DbSession = Annotated[Session, Depends(get_db)]
Credentials = Annotated[HTTPAuthorizationCredentials | None, Depends(bearer)]

UNAUTHORIZED = HTTPException(
    status_code=status.HTTP_401_UNAUTHORIZED,
    detail="Tu sesión no es válida o expiró. Inicia sesión de nuevo.",
    headers={"WWW-Authenticate": "Bearer"},
)


def _user_from_credentials(db: Session, credentials: HTTPAuthorizationCredentials | None) -> User | None:
    if credentials is None:
        return None
    try:
        payload = decode_access_token(credentials.credentials)
    except InvalidTokenError:
        raise UNAUTHORIZED from None
    user = db.get(User, int(payload["sub"]))
    # Tokens anteriores a la columna token_version no traen "ver": cuentan como versión 0.
    if user is not None and payload.get("ver", 0) != user.token_version:
        raise UNAUTHORIZED
    return user


def get_current_user(db: DbSession, credentials: Credentials) -> User:
    user = _user_from_credentials(db, credentials)
    if user is None:
        raise UNAUTHORIZED
    return user


def get_optional_user(db: DbSession, credentials: Credentials) -> User | None:
    try:
        return _user_from_credentials(db, credentials)
    except HTTPException:
        return None


def too_many_attempts() -> HTTPException:
    """Error 429 del límite de intentos de contraseña (inicio de sesión y Mi espacio)."""
    return HTTPException(
        status.HTTP_429_TOO_MANY_REQUESTS,
        f"Demasiados intentos. Intenta de nuevo en {settings.login_block_minutes} minutos.",
    )


def require_admin(user: Annotated[User, Depends(get_current_user)]) -> User:
    if user.role != "admin":
        raise HTTPException(status.HTTP_403_FORBIDDEN, "Esta acción requiere rol de administrador")
    return user


CurrentUser = Annotated[User, Depends(get_current_user)]
OptionalUser = Annotated[User | None, Depends(get_optional_user)]
AdminUser = Annotated[User, Depends(require_admin)]
