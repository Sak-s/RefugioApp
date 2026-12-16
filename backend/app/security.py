"""Funciones de seguridad: contraseñas, tokens, cifrado y límite de intentos.

Controles relacionados con ISO/IEC 27001 (Anexo A): A.5.17 información de
autenticación, A.8.5 autenticación segura, A.8.24 uso de criptografía.
"""
from __future__ import annotations

import hashlib
import hmac
import secrets
import threading
from datetime import datetime, timedelta, timezone

import bcrypt
import jwt
from cryptography.fernet import Fernet, InvalidToken

from .config import settings

_fernet = Fernet(settings.encryption_key.encode())


class InvalidTokenError(Exception):
    """El token JWT es inválido o expiró."""


# --- Contraseñas -----------------------------------------------------------

def hash_password(password: str) -> str:
    return bcrypt.hashpw(password.encode(), bcrypt.gensalt()).decode()


def verify_password(password: str, password_hash: str) -> bool:
    try:
        return bcrypt.checkpw(password.encode(), password_hash.encode())
    except ValueError:
        return False


# --- Tokens de sesión (JWT) ------------------------------------------------

def create_access_token(user_id: int, role: str, remember: bool = False, version: int = 0) -> str:
    """``ver`` es la versión de sesión del usuario: si cambia, el token deja de ser válido."""
    minutes = settings.remember_token_minutes if remember else settings.token_minutes
    now = datetime.now(timezone.utc)
    payload = {
        "sub": str(user_id), "role": role, "ver": version,
        "iat": now, "exp": now + timedelta(minutes=minutes),
    }
    return jwt.encode(payload, settings.jwt_secret, algorithm=settings.jwt_algorithm)


def decode_access_token(token: str) -> dict:
    try:
        return jwt.decode(token, settings.jwt_secret, algorithms=[settings.jwt_algorithm])
    except jwt.PyJWTError as error:
        raise InvalidTokenError(str(error)) from error


# --- Cifrado de datos sensibles en reposo ---------------------------------

def encrypt_text(plain: str) -> str:
    return _fernet.encrypt(plain.encode()).decode()


def decrypt_text(cipher: str) -> str:
    try:
        return _fernet.decrypt(cipher.encode()).decode()
    except InvalidToken:
        return ""


# --- Tokens de recuperación de contraseña ---------------------------------

def new_reset_token() -> tuple[str, str]:
    """Devuelve (token en claro para el usuario, hash para guardar)."""
    token = secrets.token_urlsafe(32)
    return token, hash_reset_token(token)


def hash_reset_token(token: str) -> str:
    return hashlib.sha256(token.encode()).hexdigest()


# --- Códigos de verificación de correo -------------------------------------

def new_verification_code() -> str:
    """Código aleatorio de 6 dígitos (con ceros a la izquierda)."""
    return f"{secrets.randbelow(10**6):06d}"


def hash_verification_code(user_id: int, code: str) -> str:
    """HMAC con la clave del servidor: un volcado de la base no basta para probar los 10^6 códigos."""
    message = f"{user_id}:{code}".encode()
    return hmac.new(settings.jwt_secret.encode(), message, hashlib.sha256).hexdigest()


def same_hash(first: str, second: str) -> bool:
    return hmac.compare_digest(first, second)


# --- Límite de intentos fallidos de inicio de sesión ----------------------

class LoginAttemptLimiter:
    """Bloquea un correo tras varios intentos fallidos (fuerza bruta)."""

    def __init__(self, max_attempts: int, block_minutes: int) -> None:
        self._max_attempts = max_attempts
        self._block = timedelta(minutes=block_minutes)
        self._failures: dict[str, list[datetime]] = {}
        self._lock = threading.Lock()

    def is_blocked(self, key: str) -> bool:
        with self._lock:
            recent = self._recent_failures(key)
            return len(recent) >= self._max_attempts

    def register_failure(self, key: str) -> None:
        with self._lock:
            self._failures.setdefault(key, []).append(datetime.now(timezone.utc))

    def reset(self, key: str) -> None:
        with self._lock:
            self._failures.pop(key, None)

    def _recent_failures(self, key: str) -> list[datetime]:
        limit = datetime.now(timezone.utc) - self._block
        recent = [moment for moment in self._failures.get(key, []) if moment > limit]
        self._failures[key] = recent
        return recent


class RequestRateLimiter(LoginAttemptLimiter):
    """Límite de peticiones por clave en una ventana de tiempo (en memoria, no se guarda)."""

    def allow(self, key: str) -> bool:
        if self.is_blocked(key):
            return False
        self.register_failure(key)
        return True


login_limiter = LoginAttemptLimiter(settings.max_login_attempts, settings.login_block_minutes)
anonymous_limiter = RequestRateLimiter(settings.anonymous_requests_per_minute, block_minutes=1)
