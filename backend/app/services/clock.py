"""Fecha local de Colombia, usada para fechar las entradas del diario.

Colombia no tiene horario de verano, así que basta un desfase fijo de UTC-5.
Esto evita depender de la base de datos de zonas horarias del sistema operativo.
"""
from datetime import date, datetime, timedelta, timezone

BOGOTA = timezone(timedelta(hours=-5), "America/Bogota")


def local_today() -> date:
    """Devuelve la fecha de hoy en America/Bogota (no la de UTC)."""
    return datetime.now(BOGOTA).date()


def as_utc(moment: datetime) -> datetime:
    """PostgreSQL devuelve fechas con zona; SQLite (pruebas) sin ella, y entonces se asumen en UTC."""
    return moment if moment.tzinfo else moment.replace(tzinfo=timezone.utc)
