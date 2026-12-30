"""Gestión de cuentas desde el panel de administración (app de escritorio).

Solo maneja datos de la cuenta (id, nombre, correo y rol): nunca diario, ánimos ni favoritos.
Las cuentas administradoras se listan, pero no se modifican ni se eliminan desde aquí.
"""
from __future__ import annotations

import secrets

from fastapi import HTTPException, status
from sqlalchemy import delete, select
from sqlalchemy.orm import Session

from ..models import EmailCode, PasswordReset, User
from ..security import hash_password
from .account import EMAIL_IN_USE, send_password_link
from .text import matches, normalize

NOT_FOUND = "El usuario no existe"
EMAIL_LOCKED = "Solo la persona puede cambiar su correo, desde Mi espacio"
ADMIN_PROTECTED = "Las cuentas administradoras no se modifican desde este panel"
SORT_KEYS = {
    "id": lambda user: user.id,
    "name": lambda user: (normalize(user.name), user.id),
    "email": lambda user: (user.email, user.id),
    "role": lambda user: (user.role, user.id),
}


def search_page(db: Session, q: str, column_filters: dict[str, str], sort: str,
                descending: bool, limit: int, offset: int) -> tuple[list[User], int]:
    """Filtra, ordena y pagina. Devuelve (página, total filtrado).

    Se hace en Python para ignorar tildes igual en PostgreSQL y SQLite, como la búsqueda
    del diario. Suficiente para el volumen de cuentas de este producto.
    """
    found = [user for user in db.scalars(select(User)) if _passes(user, q, column_filters)]
    found.sort(key=SORT_KEYS[sort], reverse=descending)
    return found[offset:offset + limit], len(found)


def _passes(user: User, q: str, column_filters: dict[str, str]) -> bool:
    values = {"id": str(user.id), "name": user.name, "email": user.email, "role": user.role}
    if q.strip() and not matches(q, *values.values()):
        return False
    return all(normalize(text.strip()) in normalize(values[column])
               for column, text in column_filters.items() if text.strip())


def create(db: Session, name: str, email: str) -> User:
    """Crea una cuenta de usuario sin que el administrador conozca su contraseña."""
    if db.scalar(select(User.id).where(User.email == email)):
        raise HTTPException(status.HTTP_409_CONFLICT, EMAIL_IN_USE)
    unknown = secrets.token_urlsafe(32)  # Nadie la conoce: la persona crea la suya con el enlace.
    user = User(name=name, email=email, password_hash=hash_password(unknown), role="user")
    db.add(user)
    db.commit()
    send_password_link(db, user, "Activa tu cuenta de Refugio",
                       "El equipo de Refugio creó una cuenta con tu autorización. Para crear tu contraseña")
    return user


def update(db: Session, user_id: int, name: str, email: str) -> User:
    """Cambia solo el nombre.

    El correo sirve para recuperar la cuenta: si el administrador pudiera cambiarlo, podría
    apropiarse de ella y leer el diario. Solo lo cambia la persona, con su código.
    """
    user = _editable(db, user_id)
    if email != user.email:
        raise HTTPException(status.HTTP_403_FORBIDDEN, EMAIL_LOCKED)
    user.name = name
    db.commit()
    return user


def remove(db: Session, user_id: int) -> None:
    """Borra la cuenta y todos sus datos (misma cascada que al borrar la cuenta propia)."""
    user = _editable(db, user_id)
    db.execute(delete(EmailCode).where(EmailCode.user_id == user.id))
    db.execute(delete(PasswordReset).where(PasswordReset.user_id == user.id))
    db.delete(user)
    db.commit()


def _editable(db: Session, user_id: int) -> User:
    user = db.get(User, user_id)
    if user is None:
        raise HTTPException(status.HTTP_404_NOT_FOUND, NOT_FOUND)
    if user.role == "admin":
        raise HTTPException(status.HTTP_403_FORBIDDEN, ADMIN_PROTECTED)
    return user
