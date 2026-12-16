"""RF5 · Diario de descarga (seguimiento) y RF3 · búsqueda en el diario.

Las entradas no se editan: solo se crean, se consultan y se eliminan (regla de producto
del 5-dic-2026). Título y reflexión se cifran antes de guardarse. Cada consulta filtra por el
usuario de la sesión, así nadie puede leer entradas ajenas.
"""
from typing import Annotated

from fastapi import APIRouter, HTTPException, Query, Response, status
from sqlalchemy import extract, select

from ..deps import CurrentUser, DbSession
from ..models import DiaryEntry
from ..schemas import DiaryIn, DiaryOut, MessageOut
from ..security import decrypt_text, encrypt_text
from ..services.clock import local_today
from ..services.text import matches

router = APIRouter(prefix="/api/diary", tags=["Diario"])

MONTH_PATTERN = r"^\d{4}-(0[1-9]|1[0-2])$"
MAX_PAGE_SIZE = 50
TOTAL_HEADER = "X-Total-Count"
NOT_EDITABLE = "Las entradas del diario no se pueden editar. Si quieres, puedes eliminarla y escribir una nueva."


def _to_out(entry: DiaryEntry) -> DiaryOut:
    return DiaryOut(
        id=entry.id,
        entry_date=entry.entry_date,
        title=decrypt_text(entry.title_encrypted),
        mood=entry.mood,
        content=decrypt_text(entry.content_encrypted),
        created_at=entry.created_at,
        updated_at=entry.updated_at,
    )


def _owned_entry(db, user_id: int, entry_id: int) -> DiaryEntry:
    entry = db.get(DiaryEntry, entry_id)
    if entry is None or entry.user_id != user_id:
        raise HTTPException(status.HTTP_404_NOT_FOUND, "La entrada no existe")
    return entry


def _filtered_statement(user_id: int, mood: int | None, month: str | None):
    statement = (
        select(DiaryEntry)
        .where(DiaryEntry.user_id == user_id)
        .order_by(DiaryEntry.entry_date.desc(), DiaryEntry.id.desc())
    )
    if mood:
        statement = statement.where(DiaryEntry.mood == mood)
    if month:
        year, month_number = (int(part) for part in month.split("-"))
        statement = statement.where(
            extract("year", DiaryEntry.entry_date) == year,
            extract("month", DiaryEntry.entry_date) == month_number,
        )
    return statement


def _page(entries: list[DiaryOut], limit: int | None, offset: int) -> list[DiaryOut]:
    end = None if limit is None else offset + limit
    return entries[offset:end]


@router.get("", response_model=list[DiaryOut])
def list_entries(
    db: DbSession,
    user: CurrentUser,
    response: Response,
    q: Annotated[str | None, Query(max_length=80)] = None,
    mood: Annotated[int | None, Query(ge=1, le=5)] = None,
    month: Annotated[str | None, Query(pattern=MONTH_PATTERN)] = None,
    limit: Annotated[int | None, Query(ge=1, le=MAX_PAGE_SIZE)] = None,
    offset: Annotated[int, Query(ge=0)] = 0,
) -> list[DiaryOut]:
    """Lista las entradas del usuario, de la más reciente a la más antigua.

    limit/offset se aplican después de los filtros, porque la búsqueda por texto
    ocurre tras descifrar. X-Total-Count trae el total filtrado. Sin limit se
    devuelven todas, como antes.
    """
    statement = _filtered_statement(user.id, mood, month)
    entries = [_to_out(entry) for entry in db.scalars(statement)]
    if q:  # El texto está cifrado en la base: se busca después de descifrar.
        entries = [entry for entry in entries if matches(q, entry.title, entry.content)]
    response.headers[TOTAL_HEADER] = str(len(entries))
    return _page(entries, limit, offset)


@router.post("", response_model=DiaryOut, status_code=status.HTTP_201_CREATED)
def create_entry(data: DiaryIn, db: DbSession, user: CurrentUser) -> DiaryOut:
    # La fecha siempre es la del día de creación (hora de Colombia); la del cliente se ignora.
    entry = DiaryEntry(
        user_id=user.id,
        entry_date=local_today(),
        mood=data.mood,
        title_encrypted=encrypt_text(data.title),
        content_encrypted=encrypt_text(data.content),
    )
    db.add(entry)
    db.commit()
    return _to_out(entry)


@router.get("/{entry_id}", response_model=DiaryOut)
def get_entry(entry_id: int, db: DbSession, user: CurrentUser) -> DiaryOut:
    return _to_out(_owned_entry(db, user.id, entry_id))


@router.put("/{entry_id}", status_code=status.HTTP_405_METHOD_NOT_ALLOWED,
            responses={405: {"description": NOT_EDITABLE}})
def update_entry(entry_id: int) -> None:
    """Editar ya no está permitido; se responde 405 con un mensaje claro en vez del genérico."""
    raise HTTPException(status.HTTP_405_METHOD_NOT_ALLOWED, NOT_EDITABLE, headers={"Allow": "GET, DELETE"})


@router.delete("/{entry_id}", response_model=MessageOut)
def delete_entry(entry_id: int, db: DbSession, user: CurrentUser) -> MessageOut:
    db.delete(_owned_entry(db, user.id, entry_id))
    db.commit()
    return MessageOut(message="Entrada eliminada")
