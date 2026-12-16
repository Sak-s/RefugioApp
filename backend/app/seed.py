"""Datos iniciales: los diez ejercicios del diseño y la cuenta administradora."""
import json

from sqlalchemy import select
from sqlalchemy.orm import Session

from .config import settings
from .models import Exercise, User
from .security import hash_password

EXERCISES = [
    {
        "title": "Respira a tu ritmo", "category": "respiracion", "format": "guia_visual",
        "duration_min": 3, "breathing_pattern": "4-4", "featured": True,
        "description": "Sigue una guía sencilla para prestar atención a tu respiración, sin forzarla ni tener que hacerlo perfecto.",
        "steps": ["Siéntate cómodo y suelta los hombros.", "Inhala siguiendo el círculo que crece.", "Exhala mientras el círculo se encoge.", "Repite a tu ritmo, sin exigencias."],
    },
    {
        "title": "Respiración 4-7-8", "category": "respiracion", "format": "guia_visual",
        "duration_min": 3, "breathing_pattern": "4-7-8",
        "description": "Explora un ritmo de respiración pausado y adáptalo a tu comodidad.",
        "steps": ["Inhala por la nariz durante 4 segundos.", "Sostén el aire durante 7 segundos.", "Exhala por la boca durante 8 segundos.", "Repite cuatro ciclos."],
    },
    {
        "title": "Paisaje Sonoro", "category": "calma", "format": "audio", "duration_min": 10,
        "description": "Escucha la lluvia suave y lleva tu atención a los sonidos, sin prisa.",
        "steps": ["Busca un lugar tranquilo.", "Pulsa reproducir y cierra los ojos si quieres.", "Nota los sonidos cercanos y lejanos.", "Cuando te distraigas, vuelve al sonido."],
    },
    {
        "title": "Liberar Tensión", "category": "movimiento", "format": "video", "duration_min": 5,
        "description": "Una pausa con estiramientos suaves para el cuello y los hombros.",
        "steps": ["Inclina la cabeza hacia la derecha durante 15 segundos.", "Inclina la cabeza hacia la izquierda durante 15 segundos.", "Gira los hombros hacia atrás cinco veces.", "Estira los brazos hacia arriba y suelta."],
    },
    {
        "title": "Respiración abdominal", "category": "respiracion", "format": "audio",
        "duration_min": 5, "breathing_pattern": "4-6",
        "description": "Siente el movimiento del abdomen mientras respiras de forma natural.",
        "steps": ["Pon una mano en el pecho y otra en el abdomen.", "Inhala llevando el aire al abdomen durante 4 segundos.", "Exhala despacio durante 6 segundos notando cómo baja.", "Continúa cinco minutos."],
    },
    {
        "title": "Vuelve al presente", "category": "calma", "format": "paso_a_paso", "duration_min": 5,
        "description": "Observa lo que ves, escuchas y sientes con la práctica de los cinco sentidos.",
        "steps": ["Nombra 5 cosas que ves.", "Nombra 4 cosas que puedes tocar.", "Nombra 3 sonidos que escuchas.", "Nombra 2 olores y 1 sabor."],
    },
    {
        "title": "Pausa en tu silla", "category": "movimiento", "format": "video", "duration_min": 8,
        "description": "Da espacio al cuerpo con movimientos sencillos sin levantarte de la silla.",
        "steps": ["Siéntate con la espalda recta.", "Gira el torso suavemente a cada lado.", "Estira las piernas y mueve los tobillos.", "Termina con tres respiraciones profundas."],
    },
    {
        "title": "Una exhalación más larga", "category": "respiracion", "format": "guia_visual",
        "duration_min": 2, "breathing_pattern": "4-8",
        "description": "Toma aire con suavidad y deja que la salida sea un poco más lenta.",
        "steps": ["Inhala durante 4 segundos.", "Exhala durante 8 segundos.", "Repite seis veces."],
    },
    {
        "title": "Recorrido por el cuerpo", "category": "calma", "format": "audio", "duration_min": 8,
        "description": "Lleva la atención a cada parte del cuerpo y observa cómo se siente.",
        "steps": ["Acuéstate o siéntate cómodo.", "Lleva la atención a los pies.", "Sube despacio por piernas, abdomen, brazos y cabeza.", "Suelta la tensión que encuentres."],
    },
    {
        "title": "Caminar con atención", "category": "movimiento", "format": "audio", "duration_min": 10,
        "description": "Conecta con tus pasos y el entorno durante un paseo tranquilo.",
        "steps": ["Camina más despacio de lo normal.", "Siente el apoyo de cada pie.", "Observa los colores y sonidos alrededor.", "Respira acompasando los pasos."],
    },
]


def seed(db: Session) -> None:
    """Crea los datos iniciales solo si la base está vacía."""
    if db.scalar(select(Exercise.id).limit(1)) is None:
        for data in EXERCISES:
            db.add(Exercise(**{**data, "steps": json.dumps(data["steps"], ensure_ascii=False)}))
    if db.scalar(select(User.id).where(User.email == settings.admin_email)) is None:
        db.add(User(
            name="Administración Refugio",
            email=settings.admin_email,
            password_hash=hash_password(settings.admin_password),
            role="admin",
        ))
    db.commit()
