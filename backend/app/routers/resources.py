"""Botiquín de emergencia y líneas de ayuda (botón SOS)."""
from fastapi import APIRouter

from ..schemas import HelpLineOut, ResourceOut

router = APIRouter(prefix="/api", tags=["Recursos"])

FIRST_AID_KIT = [
    ResourceOut(title="Diálogo interno", icon="chat",
                description="Háblate con amabilidad y recuerda que esto pasará, como ha pasado antes."),
    ResourceOut(title="Baño tibio", icon="drop",
                description="Un baño tibio puede ayudar a relajar el cuerpo y calmar la mente."),
    ResourceOut(title="Té calmante", icon="cup",
                description="Un té de manzanilla, valeriana o pasiflora puede acompañar un momento de pausa."),
    ResourceOut(title="Ropa cómoda", icon="shirt",
                description="Cambiarte a ropa suave y amplia ayuda a que el cuerpo se sienta más relajado."),
    ResourceOut(title="Ventana abierta", icon="wind",
                description="Aire fresco y luz natural pueden ayudar a mejorar el estado de ánimo."),
]

HELP_LINES = [
    HelpLineOut(name="Línea 106 · Salud mental", number="106",
                description="Línea nacional de orientación en salud mental del Ministerio de Salud. Gratuita, confidencial, 24/7."),
    HelpLineOut(name="Línea de emergencias", number="123",
                description="Si tú u otra persona están en peligro inmediato."),
]


@router.get("/resources", response_model=list[ResourceOut])
def first_aid_kit() -> list[ResourceOut]:
    return FIRST_AID_KIT


@router.get("/help-lines", response_model=list[HelpLineOut])
def help_lines() -> list[HelpLineOut]:
    return HELP_LINES
