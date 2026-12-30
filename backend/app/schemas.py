"""Esquemas de entrada y salida (validación con Pydantic)."""
from __future__ import annotations

import re
from datetime import date, datetime
from uuid import UUID
from typing import Annotated, Literal

from pydantic import AfterValidator, BaseModel, ConfigDict, EmailStr, Field, field_validator

Category = Literal["respiracion", "calma", "movimiento"]
Format = Literal["guia_visual", "audio", "video", "paso_a_paso"]
MoodLevel = Field(ge=1, le=5, description="1 Agobio, 2 Inquietud, 3 Neutral, 4 Bien, 5 Calma")

PASSWORD_RULE = re.compile(r"^(?=.*[A-Za-z])(?=.*\d).{8,72}$")


def _validate_password(value: str) -> str:
    if not PASSWORD_RULE.match(value):
        raise ValueError("La contraseña debe tener al menos 8 caracteres, con letras y números")
    return value


def _strip_required(value: str) -> str:
    cleaned = value.strip()
    if not cleaned:
        raise ValueError("Este campo no puede estar vacío")
    return cleaned


Password = Annotated[str, AfterValidator(_validate_password)]
RequiredText = Annotated[str, AfterValidator(_strip_required)]


# --- Autenticación ---------------------------------------------------------

class RegisterIn(BaseModel):
    name: RequiredText = Field(min_length=2, max_length=80)
    email: EmailStr
    password: Password
    accept_terms: bool
    anon_id: UUID | None = None  # Opcional: marca como convertido al visitante anónimo.

    @field_validator("accept_terms")
    @classmethod
    def terms_must_be_accepted(cls, value: bool) -> bool:
        if not value:
            raise ValueError("Debes aceptar los Términos de uso y la Política de privacidad")
        return value


class LoginIn(BaseModel):
    email: EmailStr
    password: str = Field(min_length=1, max_length=72)
    remember: bool = False


class ForgotPasswordIn(BaseModel):
    email: EmailStr


class ResetPasswordIn(BaseModel):
    token: str = Field(min_length=10)
    new_password: Password


class UserOut(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    name: str
    email: str
    role: str
    created_at: datetime
    phone: str | None = None
    pending_email: str | None = None


class TokenOut(BaseModel):
    access_token: str
    token_type: str = "bearer"
    user: UserOut


# --- Mi espacio: gestión de cuenta -----------------------------------------

PHONE_RULE = re.compile(r"^\+\d{8,15}$")
PHONE_SEPARATORS = str.maketrans("", "", " -")


def _validate_name(value: str) -> str:
    cleaned = value.strip()
    if not 2 <= len(cleaned) <= 80:
        raise ValueError("El nombre debe tener entre 2 y 80 caracteres")
    return cleaned


def _validate_phone(value: str | None) -> str | None:
    """E.164: '+' y de 8 a 15 dígitos. Se quitan espacios y guiones; vacío borra el teléfono."""
    cleaned = (value or "").translate(PHONE_SEPARATORS)
    if not cleaned:
        return None
    if not PHONE_RULE.match(cleaned):
        raise ValueError("Escribe el teléfono con indicativo, por ejemplo +57 300 123 4567")
    return cleaned


ProfileName = Annotated[str, AfterValidator(_validate_name)]
Phone = Annotated[str | None, AfterValidator(_validate_phone)]


class ProfileIn(BaseModel):
    """Solo se cambian los campos enviados. ``phone`` en null o "" borra el teléfono."""

    name: ProfileName | None = None
    phone: Phone = Field(default=None, max_length=30)


class PasswordChangeIn(BaseModel):
    current_password: str = Field(min_length=1, max_length=72)
    new_password: Password
    remember: bool = Field(default=False, description="True si la sesión actual usa 'Recordar sesión' (token de 30 días)")


class EmailChangeIn(BaseModel):
    new_email: EmailStr
    current_password: str = Field(min_length=1, max_length=72)


class EmailCodeIn(BaseModel):
    code: str = Field(min_length=1, max_length=12, description="Código de 6 dígitos enviado al correo nuevo")
    remember: bool = Field(default=False, description="True si la sesión actual usa 'Recordar sesión' (token de 30 días)")


# --- Administración de cuentas (panel de escritorio) ------------------------

class AdminUserEditIn(BaseModel):
    name: ProfileName
    email: EmailStr


class AdminUserIn(AdminUserEditIn):
    """Sin contraseña: la crea la persona con el enlace que le llega al correo."""

    consent: bool

    @field_validator("consent")
    @classmethod
    def consent_is_required(cls, value: bool) -> bool:
        if not value:
            raise ValueError("Confirma que tienes la autorización de la persona para crear su cuenta")
        return value


class AdminUserOut(BaseModel):
    """Solo datos de la cuenta: nada del diario, ánimos ni favoritos."""

    model_config = ConfigDict(from_attributes=True)

    id: int
    name: str
    email: str
    role: str


class UsersPageOut(BaseModel):
    items: list[AdminUserOut]
    total: int


class ExportProfileOut(UserOut):
    consent_at: datetime


class ExportExerciseOut(BaseModel):
    exercise_id: int
    title: str
    created_at: datetime


class ExportOut(BaseModel):
    """Todo lo que la persona tiene en Refugio (Ley 1581, derecho de acceso)."""

    exported_at: datetime
    profile: ExportProfileOut
    moods: list[MoodOut]
    diary: list[DiaryOut]
    favorites: list[ExportExerciseOut]
    completions: list[ExportExerciseOut]


# --- Ejercicios ------------------------------------------------------------

class ExerciseIn(BaseModel):
    title: RequiredText = Field(min_length=3, max_length=80)
    description: str = Field(min_length=5, max_length=300)
    category: Category
    format: Format
    duration_min: int = Field(ge=1, le=60)
    steps: list[str] = Field(default_factory=list, max_length=12)
    breathing_pattern: str | None = Field(default=None, pattern=r"^\d{1,2}(-\d{1,2}){1,3}$")
    featured: bool = False
    active: bool = True


class ExerciseOut(BaseModel):
    id: int
    title: str
    description: str
    category: Category
    format: Format
    duration_min: int
    steps: list[str]
    breathing_pattern: str | None
    featured: bool
    active: bool
    reviewed_at: date
    is_favorite: bool = False


class RecommendationOut(BaseModel):
    mood: int
    reason: str
    exercises: list[ExerciseOut]


# --- Estado de ánimo -------------------------------------------------------

class MoodIn(BaseModel):
    level: int = MoodLevel


class MoodOut(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    level: int
    created_at: datetime


# --- Diario ----------------------------------------------------------------

class DiaryIn(BaseModel):
    # Opcional y se ignora: el servidor fecha la entrada con el día de hoy (America/Bogota).
    # Las entradas no se pueden editar después de creadas.
    entry_date: date | None = None
    title: RequiredText = Field(min_length=1, max_length=120)
    mood: int = MoodLevel
    content: RequiredText = Field(min_length=1, max_length=5000)


class DiaryOut(BaseModel):
    id: int
    entry_date: date
    title: str
    mood: int
    content: str
    created_at: datetime
    updated_at: datetime


class MessageOut(BaseModel):
    message: str


class ResourceOut(BaseModel):
    title: str
    description: str
    icon: str


class HelpLineOut(BaseModel):
    name: str
    number: str
    description: str


# --- Administración --------------------------------------------------------

class StatsOut(BaseModel):
    total_users: int
    total_entries: int
    total_mood_logs: int
    total_completions: int
    mood_distribution: dict[str, int]
    entries_by_month: dict[str, int]
    top_exercises: list[dict]
    # Visitantes sin cuenta (solo conteos). Tasas en %, con un decimal:
    # conversion_rate = converted / visitors; trial_conversion_rate = trial_converted / trials.
    anonymous_visitors: int = 0
    anonymous_trials: int = 0
    anonymous_converted: int = 0
    anonymous_trial_converted: int = 0
    anonymous_conversion_rate: float = 0.0
    anonymous_trial_conversion_rate: float = 0.0


# --- Visitantes anónimos ---------------------------------------------------

class AnonymousVisitIn(BaseModel):
    anon_id: UUID


class AnonymousTrialIn(AnonymousVisitIn):
    exercise_id: int = Field(ge=1)


class AnonymousStatusOut(BaseModel):
    trial_available: bool
