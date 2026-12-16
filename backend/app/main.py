"""Punto de entrada de la API Refugio y servidor del sitio web."""
from __future__ import annotations

import logging
import time
from contextlib import asynccontextmanager

from fastapi import FastAPI, Request
from fastapi.exceptions import RequestValidationError
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import JSONResponse
from fastapi.staticfiles import StaticFiles
from starlette.types import Scope

from .config import DATA_DIR, WEB_DIR
from .database import Base, SessionLocal, engine
from .migrations import upgrade_schema
from .routers import account, admin, anonymous, auth, diary, exercises, favorites, moods, resources
from .seed import seed

audit_logger = logging.getLogger("refugio.audit")

SECURITY_HEADERS = {
    "X-Content-Type-Options": "nosniff",
    "X-Frame-Options": "DENY",
    "Referrer-Policy": "no-referrer",
    "Content-Security-Policy": (
        "default-src 'self'; img-src 'self' data:; style-src 'self' 'unsafe-inline' "
        "https://fonts.googleapis.com; font-src 'self' https://fonts.gstatic.com"
    ),
}


class RevalidatedStaticFiles(StaticFiles):
    """Estáticos de la web con Cache-Control: no-cache.

    El navegador puede guardarlos, pero debe revalidarlos (ETag/Last-Modified) en cada
    carga: recibe 304 si no cambiaron y la versión nueva en cuanto se despliega otra.
    Sin esta cabecera Chrome los cachea por heurística y sigue mostrando JS viejo.
    """

    async def get_response(self, path: str, scope: Scope):
        response = await super().get_response(path, scope)
        response.headers.setdefault("Cache-Control", "no-cache")
        return response


def _is_private(request: Request) -> bool:
    """Respuestas con datos personales: /api/auth (tokens, perfil) o cualquier petición autenticada."""
    path = request.url.path
    return path.startswith("/api/auth") or (path.startswith("/api") and "authorization" in request.headers)


def _configure_audit_log() -> None:
    """Registro de auditoría (ISO 27001 A.8.15): método, ruta, estado y tiempo."""
    if audit_logger.handlers:
        return
    DATA_DIR.mkdir(parents=True, exist_ok=True)
    handler = logging.FileHandler(DATA_DIR / "audit.log", encoding="utf-8")
    handler.setFormatter(logging.Formatter("%(asctime)s %(message)s"))
    audit_logger.addHandler(handler)
    audit_logger.setLevel(logging.INFO)


@asynccontextmanager
async def lifespan(_app: FastAPI):
    Base.metadata.create_all(bind=engine)
    upgrade_schema(engine)  # Columnas nuevas en tablas que ya existían (sin perder datos).
    with SessionLocal() as db:
        seed(db)
    _configure_audit_log()
    yield


def create_app() -> FastAPI:
    app = FastAPI(
        title="Refugio API",
        version="1.0.0",
        description="API de recomendaciones saludables para el manejo del estrés.",
        lifespan=lifespan,
    )
    # La app móvil y la de escritorio no usan cookies; se autentican con token Bearer.
    app.add_middleware(CORSMiddleware, allow_origins=["*"], allow_methods=["*"], allow_headers=["*"],
                       expose_headers=["X-Total-Count"])

    @app.middleware("http")
    async def security_and_audit(request: Request, call_next):
        started = time.perf_counter()
        response = await call_next(request)
        for header, value in SECURITY_HEADERS.items():
            response.headers.setdefault(header, value)
        if _is_private(request):  # Que ni el navegador ni un proxy guarden diario, perfil o tokens.
            response.headers["Cache-Control"] = "no-store"
        if request.url.path.startswith("/api"):
            elapsed_ms = (time.perf_counter() - started) * 1000
            audit_logger.info(
                "%s %s %s %.1fms", request.method, request.url.path, response.status_code, elapsed_ms
            )
        return response

    @app.exception_handler(RequestValidationError)
    async def validation_error(_request: Request, error: RequestValidationError):
        messages = [_friendly(item) for item in error.errors()]
        return JSONResponse(status_code=422, content={"detail": " · ".join(messages)})

    for module in (auth, account, exercises, moods, diary, favorites, resources, admin, anonymous):
        app.include_router(module.router)

    @app.get("/api/health", tags=["Sistema"])
    def health() -> dict[str, str]:
        return {"status": "ok"}

    if WEB_DIR.exists():
        app.mount("/", RevalidatedStaticFiles(directory=WEB_DIR, html=True), name="web")
    return app


def _friendly(item: dict) -> str:
    """Convierte un error de validación en un mensaje legible."""
    message = str(item.get("msg", "Dato no válido")).removeprefix("Value error, ")
    field = item.get("loc", ["", ""])[-1]
    return message if message[:1].isupper() and " " in message else f"{field}: {message}"


app = create_app()
