"""Configuración central de la API Refugio.

Los valores sensibles se leen de variables de entorno. Si no existen
(entorno de desarrollo), se generan claves locales y se guardan en
``data/`` para que sobrevivan a reinicios.
"""
from __future__ import annotations

import os
import secrets
from dataclasses import dataclass, field
from pathlib import Path

from cryptography.fernet import Fernet

BASE_DIR = Path(__file__).resolve().parent.parent
DATA_DIR = Path(os.getenv("REFUGIO_DATA_DIR", BASE_DIR / "data"))
WEB_DIR = Path(os.getenv("REFUGIO_WEB_DIR", BASE_DIR.parent / "web"))


def _read_or_create_key(env_name: str, file_name: str, generator) -> str:
    """Devuelve la clave de la variable de entorno o de un archivo local."""
    value = os.getenv(env_name)
    if value:
        return value
    DATA_DIR.mkdir(parents=True, exist_ok=True)
    key_file = DATA_DIR / file_name
    if key_file.exists():
        return key_file.read_text(encoding="utf-8").strip()
    value = generator()
    key_file.write_text(value, encoding="utf-8")
    return value


@dataclass(frozen=True)
class Settings:
    # PostgreSQL local (Postgres.app: usuario del sistema, sin contraseña). En otro entorno
    # se define REFUGIO_DATABASE_URL, p. ej. postgresql+psycopg://usuario:clave@host:5432/refugio
    database_url: str = field(
        default_factory=lambda: os.getenv(
            "REFUGIO_DATABASE_URL", "postgresql+psycopg://localhost:5432/refugio"
        )
    )
    jwt_secret: str = field(
        default_factory=lambda: _read_or_create_key(
            "REFUGIO_JWT_SECRET", "jwt.key", lambda: secrets.token_urlsafe(48)
        )
    )
    encryption_key: str = field(
        default_factory=lambda: _read_or_create_key(
            "REFUGIO_ENCRYPTION_KEY", "fernet.key", lambda: Fernet.generate_key().decode()
        )
    )
    jwt_algorithm: str = "HS256"
    token_minutes: int = 60 * 8
    remember_token_minutes: int = 60 * 24 * 30
    reset_token_minutes: int = 30
    email_code_minutes: int = 15
    max_code_attempts: int = 5
    code_resend_seconds: int = 60
    max_login_attempts: int = 5
    login_block_minutes: int = 15
    anonymous_requests_per_minute: int = 30
    # Dirección pública del sitio, para que los enlaces de los correos se puedan abrir.
    public_url: str = field(
        default_factory=lambda: os.getenv("REFUGIO_PUBLIC_URL", "http://localhost:8000").rstrip("/")
    )
    admin_email: str = field(
        default_factory=lambda: os.getenv("REFUGIO_ADMIN_EMAIL", "admin@refugio.app")
    )
    admin_password: str = field(
        default_factory=lambda: os.getenv("REFUGIO_ADMIN_PASSWORD", "Admin1234")
    )


settings = Settings()
