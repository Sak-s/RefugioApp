"""Cambios de esquema aditivos que ``create_all`` no aplica sobre tablas ya creadas.

``Base.metadata.create_all`` crea las tablas que faltan (p. ej. ``email_codes``), pero no
agrega columnas nuevas a una tabla existente. Este módulo revisa la base al arrancar y agrega
solo las columnas que falten, sin borrar ni recrear nada. Es idempotente: si la columna ya
existe no hace nada. Funciona igual en PostgreSQL y en la SQLite de las pruebas.
"""
from __future__ import annotations

import logging

from sqlalchemy import inspect, text
from sqlalchemy.engine import Engine

logger = logging.getLogger("refugio.migrations")

# tabla -> {columna: definición SQL}. Solo columnas nulas o con DEFAULT, para no romper filas viejas.
ADDED_COLUMNS: dict[str, dict[str, str]] = {
    "users": {
        "phone": "VARCHAR(20)",
        "pending_email": "VARCHAR(120)",
        "token_version": "INTEGER NOT NULL DEFAULT 0",
    },
}


def upgrade_schema(engine: Engine) -> list[str]:
    """Agrega las columnas que falten y devuelve la lista ``tabla.columna`` aplicada."""
    inspector = inspect(engine)
    applied: list[str] = []
    with engine.begin() as connection:
        for table, columns in ADDED_COLUMNS.items():
            existing = {column["name"] for column in inspector.get_columns(table)}
            for name, definition in columns.items():
                if name not in existing:
                    connection.execute(text(f"ALTER TABLE {table} ADD COLUMN {name} {definition}"))
                    applied.append(f"{table}.{name}")
    if applied:
        logger.warning("Esquema actualizado: columnas agregadas %s", ", ".join(applied))
    return applied
