"""Conexión a la base de datos con SQLAlchemy (PostgreSQL; SQLite solo para pruebas rápidas)."""
from collections.abc import Iterator

from sqlalchemy import create_engine, event
from sqlalchemy.orm import DeclarativeBase, Session, sessionmaker

from .config import DATA_DIR, settings


class Base(DeclarativeBase):
    """Clase base de todos los modelos ORM."""


def build_engine(url: str):
    is_sqlite = url.startswith("sqlite")
    if is_sqlite and ":memory:" not in url:
        DATA_DIR.mkdir(parents=True, exist_ok=True)
    if not is_sqlite:
        # pool_pre_ping descarta conexiones caídas (p. ej. si se reinicia el servidor).
        return create_engine(url, pool_pre_ping=True)
    engine = create_engine(url, connect_args={"check_same_thread": False})
    event.listen(engine, "connect", _enable_sqlite_foreign_keys)
    return engine


def _enable_sqlite_foreign_keys(dbapi_connection, _record) -> None:
    cursor = dbapi_connection.cursor()
    cursor.execute("PRAGMA foreign_keys=ON")
    cursor.close()


engine = build_engine(settings.database_url)
SessionLocal = sessionmaker(bind=engine, autoflush=False, expire_on_commit=False)


def get_db() -> Iterator[Session]:
    """Entrega una sesión por petición y la cierra al terminar."""
    db = SessionLocal()
    try:
        yield db
    finally:
        db.close()
