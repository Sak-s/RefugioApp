"""Genera las guías visuales de los ejercicios (web/img/guides/*.svg).

Cada guía es una ilustración plana original: persona sin rasgos faciales, blusa verde
azulado, pantalón oscuro, sombra elíptica en el suelo y fondo menta. Las partes del
cuerpo se comparten entre guías para que todas tengan el mismo estilo y proporciones.

Por cada guía se escriben dos archivos:
- nombre.svg: animado con CSS dentro del SVG.
- nombre-static.svg: un cuadro fijo, para prefers-reduced-motion.

Uso, desde la raíz del proyecto: python3 docs/diseno/guias/generar_guias.py
"""
from pathlib import Path

OUT = Path(__file__).resolve().parents[3] / "web" / "img" / "guides"

MINT = "#E6F6F2"
TEAL = "#14B8A6"
TEAL_DARK = "#0D9488"
PANTS = "#1E293B"
PANTS_DARK = "#0F172A"
FLOOR = "#E2E8F0"
SPARK = "#CBD5E1"


# ---------------------------------------------------------------- decoración

def spark(x, y, k=3, cls="spark"):
    """Destello de cuatro puntas con la punta superior en (x, y); k controla el tamaño."""
    return (f'<path class="{cls}" d="M{x} {y} l{k:g} {3 * k:g} {3 * k:g} {k:g} -{3 * k:g} {k:g} -{k:g} {3 * k:g} '
            f'-{k:g} -{3 * k:g} -{3 * k:g} -{k:g} {3 * k:g} -{k:g}z" fill="{SPARK}"/>')


def heart(x, y):
    return (f'<path d="M{x} {y} c-6 -8 -18 -4 -14 6 c2 5 9 10 14 14 c5 -4 12 -9 14 -14 c4 -10 -8 -14 -14 -6z" '
            f'fill="#F1F5F9" stroke="{FLOOR}" stroke-width="1.5"/>')


def candle(x=244, y=200, cls="flame"):
    return (f'<rect x="{x}" y="{y}" width="16" height="16" rx="2" fill="{PANTS}"/>'
            f'<path class="{cls}" d="M{x + 8} {y - 14} c4 5 5 9 0 13 c-5 -4 -4 -8 0 -13z" fill="#F43F5E"/>')


def shadow(cx=160, cy=214, rx=128, ry=16):
    return f'<ellipse cx="{cx}" cy="{cy}" rx="{rx}" ry="{ry}" fill="{FLOOR}"/>'


def arrow(d, head, cls="", color=TEAL_DARK, width=3.5):
    """Flecha sólida de instrucción: trazo d y punta head."""
    return (f'<g class="{cls}"><path d="{d}" fill="none" stroke="{color}" stroke-width="{width}" stroke-linecap="round"/>'
            f'<path d="{head}" fill="none" stroke="{color}" stroke-width="{width}" stroke-linecap="round" '
            f'stroke-linejoin="round"/></g>')


def hold_badge(x, y, cls):
    """Insignia de pausa: el aire se sostiene."""
    return (f'<g class="{cls}"><circle cx="{x}" cy="{y}" r="13" fill="#FFFFFF" stroke="#99F6E4" stroke-width="2"/>'
            f'<rect x="{x - 5}" y="{y - 6}" width="3.5" height="12" rx="1.5" fill="{TEAL_DARK}"/>'
            f'<rect x="{x + 1.5}" y="{y - 6}" width="3.5" height="12" rx="1.5" fill="{TEAL_DARK}"/></g>')


def dashed_arc(d, head, cls):
    return (f'<g class="{cls}"><path d="{d}" fill="none" stroke="{TEAL_DARK}" stroke-width="3" stroke-linecap="round" '
            f'stroke-dasharray="2 7"/><path d="{head}" fill="none" stroke="{TEAL_DARK}" stroke-width="3" '
            f'stroke-linecap="round" stroke-linejoin="round"/></g>')


# ---------------------------------------------------------------- cuerpo de frente

def crossed_legs(skin):
    return (f'<path d="M160 194 C128 182 92 182 80 196 C72 207 82 220 104 220 L160 216 Z" fill="{PANTS}"/>'
            f'<path d="M160 194 C192 182 228 182 240 196 C248 207 238 220 216 220 L160 216 Z" fill="{PANTS_DARK}"/>'
            f'<path d="M146 210 C152 200 170 198 180 204 C176 212 160 216 146 214 Z" fill="{skin}"/>')


def arms_on_knees(skin):
    limb = f'fill="none" stroke="{skin}" stroke-width="13" stroke-linecap="round" stroke-linejoin="round"'
    return (f'<path d="M130 124 C120 142 115 160 112 174 L88 192" {limb}/>'
            f'<path d="M190 124 C200 142 205 160 208 174 L232 192" {limb}/>'
            f'<ellipse cx="84" cy="194" rx="10" ry="6" fill="{skin}"/>'
            f'<ellipse cx="236" cy="194" rx="10" ry="6" fill="{skin}"/>')


def torso(skin):
    return (f'<path d="M124 130 C122 112 140 106 160 106 C180 106 198 112 196 130 L190 150 L130 150 Z" fill="{skin}"/>'
            f'<path d="M137 110 L146 110 C148 131 172 131 174 110 L183 110 C186 117 189 123 191 129 C188 152 189 176 '
            f'192 198 L128 198 C131 176 132 152 129 129 C131 123 134 117 137 110 Z" fill="{TEAL}"/>'
            f'<path d="M183 110 C186 117 189 123 191 129 C188 152 189 176 192 198 L181 198 C179 172 178 146 179 124 Z" '
            f'fill="{TEAL_DARK}" opacity=".45"/>')


def neck(skin, height=22):
    return f'<rect x="152" y="88" width="16" height="{height}" rx="7" fill="{skin}"/>'


HAIR = {
    "bun": ('<circle cx="156" cy="44" r="11" fill="{c}"/>',
            '<path d="M143 76 C140 56 152 48 166 51 C178 54 180 64 177 70 C170 61 158 60 151 67 C149 80 151 92 '
            '147 99 C141 92 143 84 143 76 Z" fill="{c}"/>'),
    "puff": ('<circle cx="160" cy="40" r="15" fill="{c}"/><circle cx="149" cy="45" r="9" fill="{c}"/>'
             '<circle cx="171" cy="45" r="9" fill="{c}"/>',
             '<path d="M142 74 C140 56 150 50 160 50 C172 50 180 57 178 72 C174 64 166 60 158 61 C150 62 146 68 '
             '145 80 C143 79 142 77 142 74 Z" fill="{c}"/>'),
    "bob": ('<path d="M139 80 C136 54 150 47 160 47 C172 47 185 54 181 80 C181 89 178 95 174 97 L174 72 L146 72 '
            'L146 97 C142 95 139 89 139 80 Z" fill="{c}"/>',
            '<path d="M143 72 C142 56 152 51 160 51 C170 51 178 56 177 72 C170 64 162 62 156 63 C150 64 146 67 143 72 Z" '
            'fill="{c}"/>'),
    "ponytail": ('<path d="M172 56 C190 58 196 82 188 108 C184 98 180 82 170 70 Z" fill="{c}"/>',
                 '<path d="M143 74 C141 56 151 50 161 50 C172 50 179 57 177 70 C170 62 160 60 152 65 C148 68 146 72 '
                 '145 80 C143 79 143 77 143 74 Z" fill="{c}"/>'),
    "short": ('',
              '<path d="M143 70 C142 54 151 48 160 48 C170 48 178 54 177 70 C173 63 167 60 160 60 C153 60 147 63 '
              '143 70 Z" fill="{c}"/>'),
    "lowbun": ('<circle cx="176" cy="88" r="9" fill="{c}"/>',
               '<path d="M143 76 C140 56 152 50 162 51 C174 52 180 62 177 74 C171 63 160 60 151 66 C148 72 147 80 '
               '146 88 C143 86 143 81 143 76 Z" fill="{c}"/>'),
    "curly": ('',
              '<circle cx="146" cy="62" r="7" fill="{c}"/><circle cx="152" cy="53" r="8" fill="{c}"/>'
              '<circle cx="162" cy="50" r="8" fill="{c}"/><circle cx="172" cy="55" r="7" fill="{c}"/>'
              '<circle cx="176" cy="64" r="6" fill="{c}"/><circle cx="144" cy="71" r="5" fill="{c}"/>'),
}


def head(skin, hair, color):
    back, front = HAIR[hair]
    return (back.format(c=color) + f'<ellipse cx="160" cy="74" rx="17" ry="21" fill="{skin}"/>'
            + front.format(c=color))


def seated(person, upper_extra="", arms=None, upper_class="upper", chest_class="chest"):
    """Persona sentada con las piernas cruzadas (base de varias guías)."""
    skin, hair, color = person
    arms = arms_on_knees(skin) if arms is None else arms
    return (crossed_legs(skin) + f'<g class="{upper_class}">' + arms + f'<g class="{chest_class}">' + torso(skin)
            + '</g>' + upper_extra + neck(skin) + head(skin, hair, color) + '</g>')


# ---------------------------------------------------------------- personas (diversidad)

PEOPLE = {
    "respiracion": ("#E8A598", "bun", "#0F172A"),
    "abdominal": ("#C98F6B", "short", "#2B1B12"),
    "cuello": ("#8D5A3B", "puff", "#1E1B18"),
    "hombros": ("#C68863", "bob", "#3F2A1E"),
    "brazos": ("#F2C4A8", "ponytail", "#7C4A2D"),
    "torso": ("#6B4226", "short", "#111827"),
    "tobillos": ("#D9A07B", "bun", "#94A3B8"),
    "caminar": ("#A0663F", "braid", "#1E1B18"),
    "recorrido": ("#B97A56", "lowbun", "#2B1B12"),
    "sentidos": ("#F0B897", "curly", "#4A2E1F"),
}


def twinkle(prefix=""):
    return (f"@keyframes {prefix}twinkle {{ 0%, 100% {{ opacity: .35; }} 50% {{ opacity: 1; }} }}"
            f" .{prefix}spark {{ animation: {prefix}twinkle 4s ease-in-out infinite; }}"
            f" .{prefix}spark.b {{ animation-delay: 2s; }}")


TWINKLE = twinkle()


# ---------------------------------------------------------------- respiración sincronizada con el círculo
#
# Las guías de respiración se insertan en la página (no como <img>) y el reproductor pone en la raíz
# data-phase="inhala | retener | exhala | pausa" y la variable --phase-s con la duración de la fase.
# Sin data-phase (por ejemplo en el login) siguen su propio ciclo y no muestran las indicaciones.
# Todas las clases llevan prefijo porque, al estar en la página, sus estilos son globales.

FULL_PHASES = ("inhala", "retener")


def phase_css(root, prefix, moving, cues, smooth):
    """root: nombre de la guía (clase gd-root); prefix: prefijo de sus clases.
    moving: {selector: transform} mientras hay aire dentro; cues: {fase: [selectores visibles]}."""
    sel = f".gd-{root}[data-phase]"
    rules = [f".{prefix}-cue {{ opacity: 0;{' transition: opacity .4s;' if smooth else ''} }}"]
    if smooth:
        targets = ", ".join(f"{sel} {s}" for s in moving)
        rules.append(f"{targets} {{ animation: none; transition: transform var(--phase-s, 4s) ease-in-out; }}")
    for selector, transform in moving.items():
        full = ", ".join(f'.gd-{root}[data-phase="{ph}"] {selector}' for ph in FULL_PHASES)
        rules.append(f"{full} {{ transform: {transform}; }}")
    for phase, selectors in cues.items():
        shown = ", ".join(f'.gd-{root}[data-phase="{phase}"] {s}' for s in selectors)
        rules.append(f"{shown} {{ opacity: 1; }}")
    return " ".join(rules)


def guide_respiracion():
    p = PEOPLE["respiracion"]
    cues = (arrow("M108 50 C122 54 134 64 140 74", "M131 74 L141 75 L139 65", "resp-cue resp-in")
            + arrow("M180 90 C192 94 202 100 210 108", "M200 109 L211 109 L209 98", "resp-cue resp-out")
            + hold_badge(206, 62, "resp-cue resp-hold")
            + arrow("M118 150 L104 150", "M110 144 L103 150 L110 156", "resp-cue resp-expand", width=3)
            + arrow("M202 150 L216 150", "M210 144 L217 150 L210 156", "resp-cue resp-expand", width=3))
    body = (spark(58, 46, cls="resp-spark") + spark(262, 120, 2, "resp-spark b") + spark(244, 98, 1.5, "resp-spark")
            + heart(256, 162) + shadow() + candle(cls="resp-flame")
            + seated(p, upper_class="resp-upper", chest_class="resp-chest") + cues)
    moving = {".resp-chest": "scale(1.05, 1.04)", ".resp-upper": "translateY(-3px)"}
    cue_map = {"inhala": [".resp-in", ".resp-expand"], "retener": [".resp-hold"], "exhala": [".resp-out"], "pausa": [".resp-hold"]}
    loop = (".resp-upper { animation: resp-rise 8s ease-in-out infinite; }"
            " .resp-chest { transform-origin: 160px 196px; animation: resp-breathe 8s ease-in-out infinite; }"
            " .resp-flame { transform-origin: 252px 196px; animation: resp-flicker 1.6s ease-in-out infinite; }"
            " @keyframes resp-rise { 0%, 100% { transform: translateY(0); } 50% { transform: translateY(-3px); } }"
            " @keyframes resp-breathe { 0%, 100% { transform: scale(1, 1); } 50% { transform: scale(1.04, 1.03); } }"
            " @keyframes resp-flicker { 0%, 100% { transform: scale(1, 1); } 50% { transform: scale(.85, 1.15); } } "
            + twinkle("resp-"))
    css = loop + " " + phase_css("respiracion", "resp", moving, cue_map, True)
    static = ".resp-chest { transform-origin: 160px 196px; } " + phase_css("respiracion", "resp", moving, cue_map, False)
    return body, css, static, "Persona sentada que inhala por la nariz, sostiene el aire y exhala por la boca"


def guide_abdominal():
    skin, _, hair = PEOPLE["abdominal"]
    mat = '<rect x="28" y="176" width="264" height="12" rx="6" fill="#C7EDE6"/>' + shadow(160, 194, 136, 7)
    legs = (f'<path d="M186 170 L226 128 L246 172" fill="none" stroke="{PANTS_DARK}" stroke-width="18" stroke-linecap="round" stroke-linejoin="round"/>'
            f'<path d="M192 170 L234 124 L258 170" fill="none" stroke="{PANTS}" stroke-width="20" stroke-linecap="round" stroke-linejoin="round"/>'
            f'<ellipse cx="252" cy="174" rx="12" ry="5" fill="{skin}"/><ellipse cx="266" cy="174" rx="12" ry="5" fill="{skin}"/>')
    head_side = (f'<rect x="80" y="150" width="16" height="14" rx="5" fill="{skin}"/>'
                 f'<ellipse cx="66" cy="156" rx="19" ry="16" fill="{skin}"/>'
                 f'<path d="M78 142 q4 -6 8 -1 q-2 3 -6 3 z" fill="{skin}"/>'
                 f'<path d="M47 160 C44 144 54 136 68 139 C60 143 55 150 55 160 C55 166 57 170 60 172 C52 171 48 166 47 160 Z" fill="{hair}"/>')
    chest = f'<path d="M94 176 L94 152 C94 144 102 140 114 140 L152 142 L152 176 Z" fill="{TEAL}"/>'
    belly = (f'<g class="abd-belly"><path d="M148 176 L148 143 C166 140 186 144 200 154 L202 176 Z" fill="{TEAL}"/>'
             f'<path d="M150 143 C166 140 186 144 200 154" fill="none" stroke="{TEAL_DARK}" stroke-width="2" opacity=".5"/></g>')
    limb = f'fill="none" stroke="{skin}" stroke-width="11" stroke-linecap="round" stroke-linejoin="round"'
    arms = (f'<path d="M104 158 C112 150 118 142 124 138" {limb}/><ellipse cx="128" cy="135" rx="10" ry="6" fill="{skin}"/>'
            f'<path d="M100 166 L144 170" {limb}/>'
            f'<g class="abd-hand"><path d="M144 170 C154 162 162 150 168 142" {limb}/>'
            f'<ellipse cx="172" cy="139" rx="10" ry="6" fill="{skin}"/></g>')
    cues = (arrow("M112 92 C102 104 92 118 86 132", "M84 122 L86 133 L95 128", "abd-cue abd-in")
            + arrow("M64 136 C58 122 50 110 40 100", "M40 110 L39 99 L50 100", "abd-cue abd-out")
            + hold_badge(110, 104, "abd-cue abd-hold")
            + arrow("M176 124 L176 100", "M169 107 L176 99 L183 107", "abd-cue abd-up")
            + arrow("M176 100 L176 124", "M169 117 L176 125 L183 117", "abd-cue abd-down")
            + '<path class="abd-still" d="M110 124 H146" stroke="#94A3B8" stroke-width="2.5" stroke-linecap="round" stroke-dasharray="3 5"/>')
    figure = mat + legs + chest + belly + head_side + arms + cues
    body = (spark(276, 30, cls="abd-spark") + spark(240, 44, 2, "abd-spark b")
            + f'<g transform="translate(-24 -42.5) scale(1.15)">{figure}</g>')
    moving = {".abd-belly": "scaleY(1.3)", ".abd-hand": "translateY(-10px)"}
    cue_map = {"inhala": [".abd-in", ".abd-up"], "retener": [".abd-hold"], "exhala": [".abd-out", ".abd-down"], "pausa": [".abd-hold"]}
    loop = (".abd-belly { transform-origin: 175px 176px; animation: abd-belly 10s ease-in-out infinite; }"
            " .abd-hand { animation: abd-hand 10s ease-in-out infinite; }"
            " .gd-abdominal:not([data-phase]) .abd-in, .gd-abdominal:not([data-phase]) .abd-up { animation: abd-in 10s ease-in-out infinite; }"
            " .gd-abdominal:not([data-phase]) .abd-out, .gd-abdominal:not([data-phase]) .abd-down { animation: abd-out 10s ease-in-out infinite; }"
            " @keyframes abd-belly { 0%, 100% { transform: scaleY(1); } 40% { transform: scaleY(1.3); } }"
            " @keyframes abd-hand { 0%, 100% { transform: translateY(0); } 40% { transform: translateY(-10px); } }"
            " @keyframes abd-in { 0%, 38% { opacity: 1; } 42%, 100% { opacity: 0; } }"
            " @keyframes abd-out { 0%, 40% { opacity: 0; } 44%, 96% { opacity: 1; } 100% { opacity: 0; } } "
            + twinkle("abd-"))
    css = loop + " " + phase_css("abdominal", "abd", moving, cue_map, True)
    static = (".abd-belly { transform-origin: 175px 176px; } " + phase_css("abdominal", "abd", moving, cue_map, False)
              + " .gd-abdominal:not([data-phase]) .abd-belly { transform: scaleY(1.3); }"
              + " .gd-abdominal:not([data-phase]) .abd-hand { transform: translateY(-10px); }"
              + " .gd-abdominal:not([data-phase]) .abd-in, .gd-abdominal:not([data-phase]) .abd-up { opacity: 1; }")
    return body, css, static, ("Persona acostada boca arriba con una mano en el pecho y otra en el abdomen: "
                               "al inhalar por la nariz sube el abdomen y al exhalar por la boca baja")


# ---------------------------------------------------------------- movimientos

def ghost(markup):
    """Posición inicial o final atenuada, para mostrar el rango del movimiento."""
    return f'<g opacity=".16">{markup}</g>'


def guide_cuello():
    skin, hair, color = PEOPLE["cuello"]
    hints = (dashed_arc("M108 50 C94 64 92 80 98 94", "M92 88 L98 96 L105 88", "hint-right")
             + dashed_arc("M212 50 C226 64 228 80 222 94", "M228 88 L222 96 L215 88", "hint-left"))
    head_markup = neck(skin, 30) + head(skin, hair, color)
    ghosts = (ghost(f'<g transform="rotate(-18 160 114)">{head_markup}</g>')
              + ghost(f'<g transform="rotate(18 160 114)">{head_markup}</g>'))
    shoulders_down = (arrow("M126 98 L126 112", "M120 106 L126 113 L132 106", "", "#94A3B8", 2.5)
                      + arrow("M194 98 L194 112", "M188 106 L194 113 L200 106", "", "#94A3B8", 2.5))
    body = (spark(262, 44) + spark(52, 132, 2, "spark b") + heart(64, 168) + hints + shadow() + crossed_legs(skin)
            + arms_on_knees(skin) + ghosts + '<g class="head">' + head_markup + '</g>' + torso(skin) + shoulders_down)
    css = (".head { transform-origin: 160px 114px; animation: tilt 10s ease-in-out infinite; }"
           " .hint-right { animation: hintRight 10s ease-in-out infinite; }"
           " .hint-left { animation: hintLeft 10s ease-in-out infinite; }"
           " @keyframes tilt { 0%, 10%, 50%, 60%, 100% { transform: rotate(0deg); } 22%, 40% { transform: rotate(-18deg); }"
           " 72%, 90% { transform: rotate(18deg); } }"
           " @keyframes hintRight { 0%, 12%, 44%, 100% { opacity: 0; } 20%, 38% { opacity: 1; } }"
           " @keyframes hintLeft { 0%, 62%, 94%, 100% { opacity: 0; } 70%, 88% { opacity: 1; } } " + TWINKLE)
    static = ".head { transform-origin: 160px 114px; transform: rotate(-18deg); } .hint-left { opacity: 0; }"
    return body, css, static, ("Persona sentada que inclina la oreja hacia un hombro y luego hacia el otro, "
                               "con los hombros abajo")


def roll_arrow(cx, cy, cls, mirror=False):
    """Círculo del giro de hombro (300°): sube, pasa por arriba y baja. La punta marca el sentido."""
    dx = -1 if mirror else 1
    sx, ex, ey = cx - 7.5 * dx, cx + 7.5 * dx, cy + 13
    sweep = 0 if mirror else 1
    return (f'<g class="{cls}"><path d="M{sx:g} {ey:g} A15 15 0 1 {sweep} {ex:g} {ey:g}" fill="none" '
            f'stroke="{TEAL_DARK}" stroke-width="3.5" stroke-linecap="round"/>'
            f'<path d="M{ex + 3.4 * dx:g} {ey - 7.3:g} L{ex:g} {ey:g} L{ex + 8 * dx:g} {ey + 0.7:g}" fill="none" '
            f'stroke="{TEAL_DARK}" stroke-width="3.5" stroke-linecap="round" stroke-linejoin="round"/></g>')


def guide_hombros():
    p = PEOPLE["hombros"]
    lift = (arrow("M130 92 L130 76", "M124 82 L130 75 L136 82", "lift-cue", width=3)
            + arrow("M190 92 L190 76", "M184 82 L190 75 L196 82", "lift-cue", width=3))
    body = (spark(56, 60) + spark(270, 150, 2, "spark b") + heart(262, 170) + roll_arrow(104, 108, "roll")
            + roll_arrow(216, 108, "roll", mirror=True) + lift + shadow()
            + seated(p, upper_class="still", chest_class="shrug"))
    body = body.replace('<g class="still">' + arms_on_knees(p[0]),
                        '<g class="still"><g class="arms">' + arms_on_knees(p[0]) + '</g>')
    css = (".shrug { transform-origin: 160px 198px; animation: shrug 5s ease-in-out infinite; }"
           " .arms { animation: lift 5s ease-in-out infinite; }"
           " .lift-cue { animation: liftCue 5s ease-in-out infinite; }"
           " @keyframes shrug { 0%, 100% { transform: scale(1, 1); } 30% { transform: scale(1.02, 1.06); }"
           " 55% { transform: scale(1.06, 1.03); } 80% { transform: scale(1.02, 1); } }"
           " @keyframes lift { 0%, 100% { transform: translate(0, 0); } 30% { transform: translate(0, -7px); }"
           " 55% { transform: translate(0, -3px); } }"
           " @keyframes liftCue { 0%, 5%, 35%, 100% { opacity: 0; } 12%, 28% { opacity: 1; } } " + TWINKLE)
    static = (".shrug { transform-origin: 160px 198px; transform: scale(1.02, 1.06); } .arms { transform: translateY(-7px); }")
    return body, css, static, ("Persona sentada que sube los hombros hacia las orejas, los lleva hacia atrás "
                               "abriendo el pecho y los baja, en círculo")


def straight_arm(skin, x1, y1, x2, y2, cls):
    return (f'<g class="{cls}"><path d="M{x1} {y1} L{x2} {y2}" stroke="{skin}" stroke-width="13" stroke-linecap="round"/>'
            f'<ellipse cx="{x2}" cy="{y2 + 3}" rx="7" ry="8" fill="{skin}"/></g>')


def guide_brazos():
    p = PEOPLE["brazos"]
    arms = (straight_arm(p[0], 131, 122, 100, 186, "arm-left") + straight_arm(p[0], 189, 122, 220, 186, "arm-right"))
    start = ghost(straight_arm(p[0], 131, 122, 100, 186, "") + straight_arm(p[0], 189, 122, 220, 186, ""))
    paths = (dashed_arc("M96 180 C64 150 72 80 118 54", "M108 52 L119 53 L114 63", "path-cue")
             + dashed_arc("M224 180 C256 150 248 80 202 54", "M212 52 L201 53 L206 63", "path-cue"))
    body = (spark(52, 64) + spark(268, 70, 2, "spark b") + heart(270, 160) + shadow() + start + paths
            + seated(p, arms=arms))
    css = (".arm-left { transform-origin: 131px 122px; animation: raiseLeft 6s ease-in-out infinite; }"
           " .arm-right { transform-origin: 189px 122px; animation: raiseRight 6s ease-in-out infinite; }"
           " .chest { transform-origin: 160px 196px; animation: reach 6s ease-in-out infinite; }"
           " .path-cue { animation: pathCue 6s ease-in-out infinite; }"
           " @keyframes raiseLeft { 0%, 10%, 90%, 100% { transform: rotate(0deg); } 40%, 60% { transform: rotate(150deg); } }"
           " @keyframes raiseRight { 0%, 10%, 90%, 100% { transform: rotate(0deg); } 40%, 60% { transform: rotate(-150deg); } }"
           " @keyframes reach { 0%, 10%, 90%, 100% { transform: scaleY(1); } 40%, 60% { transform: scaleY(1.03); } }"
           " @keyframes pathCue { 0%, 100% { opacity: .35; } 25% { opacity: 1; } 60% { opacity: .35; } } " + TWINKLE)
    static = (".arm-left { transform-origin: 131px 122px; transform: rotate(150deg); }"
              " .arm-right { transform-origin: 189px 122px; transform: rotate(-150deg); }")
    return body, css, static, ("Persona sentada que sube los brazos estirados por los lados hasta arriba "
                               "y luego los baja despacio")


def guide_torso():
    p = PEOPLE["torso"]
    ring = (f'<g class="ring"><path d="M118 172 C118 186 202 186 202 172" fill="none" stroke="{TEAL_DARK}" stroke-width="3.5" '
            f'stroke-linecap="round"/><path d="M194 180 L203 172 L206 183" fill="none" stroke="{TEAL_DARK}" stroke-width="3.5" '
            f'stroke-linecap="round" stroke-linejoin="round"/>'
            f'<path d="M202 166 C202 154 118 154 118 166" fill="none" stroke="{TEAL_DARK}" stroke-width="2.5" '
            f'stroke-dasharray="2 6" stroke-linecap="round" opacity=".6"/></g>')
    body = (spark(56, 70) + spark(266, 140, 2, "spark b") + heart(58, 160) + shadow() + seated(p, upper_class="twist")
            + ring)
    css = (".twist { transform-origin: 160px 196px; animation: twist 8s ease-in-out infinite; }"
           " .twist .chest { transform-origin: 160px 196px; animation: narrow 8s ease-in-out infinite; }"
           " .ring { animation: ringFlip 8s ease-in-out infinite; transform-origin: 160px 170px; }"
           " @keyframes twist { 0%, 50%, 100% { transform: translateX(0); } 25% { transform: translateX(-6px); }"
           " 75% { transform: translateX(6px); } }"
           " @keyframes narrow { 0%, 50%, 100% { transform: scaleX(1); } 25%, 75% { transform: scaleX(.88); } }"
           " @keyframes ringFlip { 0%, 49% { transform: scaleX(1); } 50%, 100% { transform: scaleX(-1); } } " + TWINKLE)
    static = (".twist { transform: translateX(-6px); } .twist .chest { transform-origin: 160px 196px; transform: scaleX(.88); }")
    return body, css, static, ("Persona sentada que gira el torso hacia un lado y luego hacia el otro, "
                               "con la cadera quieta")


def ankle_circle(cx, cy, cls, mirror=False):
    dx = -1 if mirror else 1
    return (f'<g class="{cls}"><circle cx="{cx}" cy="{cy}" r="17" fill="none" stroke="{TEAL_DARK}" stroke-width="2.5" '
            f'stroke-dasharray="3 5" opacity=".7"/><path d="M{cx + 10 * dx} {cy - 19} L{cx + 17 * dx} {cy - 13} '
            f'L{cx + 9 * dx} {cy - 9}" fill="none" stroke="{TEAL_DARK}" stroke-width="3" stroke-linecap="round" '
            f'stroke-linejoin="round"/></g>')


def guide_tobillos():
    skin, hair, color = PEOPLE["tobillos"]
    stool = ('<rect x="116" y="150" width="88" height="12" rx="6" fill="#CBD5E1"/>'
             '<rect x="122" y="160" width="7" height="54" rx="3" fill="#94A3B8"/>'
             '<rect x="191" y="160" width="7" height="54" rx="3" fill="#94A3B8"/>')
    lap = f'<path d="M120 164 C120 152 200 152 200 164 L198 182 C186 188 134 188 122 182 Z" fill="{PANTS}"/>'
    legs = (f'<rect x="132" y="172" width="18" height="36" rx="8" fill="{PANTS}"/>'
            f'<rect x="170" y="172" width="18" height="36" rx="8" fill="{PANTS_DARK}"/>'
            f'<g class="foot-left"><ellipse cx="137" cy="211" rx="13" ry="6" fill="{skin}"/></g>'
            f'<g class="foot-right"><ellipse cx="183" cy="211" rx="13" ry="6" fill="{skin}"/></g>')
    limb = f'fill="none" stroke="{skin}" stroke-width="13" stroke-linecap="round"'
    arms = (f'<path d="M130 124 C122 146 122 170 132 186" {limb}/><path d="M190 124 C198 146 198 170 188 186" {limb}/>'
            f'<ellipse cx="134" cy="188" rx="8" ry="6" fill="{skin}"/><ellipse cx="186" cy="188" rx="8" ry="6" fill="{skin}"/>')
    upper = '<g transform="translate(0 -26)">' + torso(skin) + neck(skin) + head(skin, hair, color) + '</g>'
    hands = '<g transform="translate(0 -26)">' + arms + '</g>'
    circles = ankle_circle(137, 208, "circle-cue") + ankle_circle(183, 208, "circle-cue", mirror=True)
    body = (spark(60, 56) + spark(262, 60, 2, "spark b") + heart(258, 130) + shadow(rx=110) + stool + legs + upper + lap
            + hands + circles)
    css = (".foot-left { transform-origin: 141px 207px; animation: ankleL 3s linear infinite; }"
           " .foot-right { transform-origin: 179px 207px; animation: ankleR 3s linear infinite; }"
           " @keyframes ankleL { 0%, 100% { transform: rotate(-18deg) translateY(0); } 25% { transform: rotate(0deg) translateY(-3px); }"
           " 50% { transform: rotate(18deg) translateY(0); } 75% { transform: rotate(0deg) translateY(2px); } }"
           " @keyframes ankleR { 0%, 100% { transform: rotate(18deg) translateY(0); } 25% { transform: rotate(0deg) translateY(-3px); }"
           " 50% { transform: rotate(-18deg) translateY(0); } 75% { transform: rotate(0deg) translateY(2px); } } " + TWINKLE)
    static = (".foot-left { transform-origin: 141px 207px; transform: rotate(-18deg); }"
              " .foot-right { transform-origin: 179px 207px; transform: rotate(18deg); }")
    return body, css, static, "Persona sentada en un banco que dibuja círculos con los pies, girando los tobillos"


def guide_caminar():
    skin, _, color = PEOPLE["caminar"]
    shade = "#7E4F31"

    def leg(cls, fill):
        return (f'<g class="{cls}"><path d="M168 146 L170 204" stroke="{fill}" stroke-width="17" stroke-linecap="round"/>'
                f'<ellipse cx="177" cy="210" rx="12" ry="5" fill="#334155"/></g>')

    def arm(cls, fill):
        return (f'<g class="{cls}"><path d="M168 90 L166 132" stroke="{fill}" stroke-width="11" stroke-linecap="round"/>'
                f'<circle cx="166" cy="136" r="6" fill="{fill}"/></g>')

    figure = (arm("arm-back", shade) + leg("leg-back", PANTS_DARK)
              + f'<rect x="154" y="134" width="28" height="18" rx="8" fill="{PANTS}"/>' + leg("leg-front", PANTS)
              + f'<path d="M156 82 C151 100 151 120 154 142 L183 142 C185 120 185 100 179 82 Z" fill="{TEAL}"/>'
              + f'<path d="M176 84 C181 102 182 122 183 142 L176 142 C176 120 175 100 172 86 Z" fill="{TEAL_DARK}" opacity=".45"/>'
              + f'<rect x="161" y="64" width="13" height="22" rx="6" fill="{skin}"/>'
              + f'<path d="M156 52 C150 62 150 78 148 92 C146 98 150 100 153 96 C156 84 158 70 162 60 Z" fill="{color}"/>'
              + f'<ellipse cx="170" cy="50" rx="15" ry="18" fill="{skin}"/>'
              + f'<path d="M155 52 C154 38 164 31 174 33 C182 35 186 41 185 47 C178 42 168 42 162 48 C160 52 159 58 157 62 Z" '
              f'fill="{color}"/>' + arm("arm-front", skin))
    steps = "".join(f'<ellipse class="print p{i}" cx="{x}" cy="{y}" rx="7" ry="3.5" fill="#94A3B8"/>'
                    for i, (x, y) in enumerate(((214, 218), (240, 212), (266, 218))))
    forward = arrow("M212 196 H276", "M268 189 L277 196 L268 203", "", TEAL_DARK, 3)
    body = (spark(62, 52) + spark(262, 70, 2, "spark b") + heart(70, 150) + shadow(170, 214, 80, 11) + steps + forward
            + '<g class="walker">' + figure + '</g>')
    css = (".leg-front, .leg-back { transform-origin: 168px 146px; }"
           " .arm-front, .arm-back { transform-origin: 168px 90px; }"
           " .leg-front, .arm-back { animation: swing 1.4s ease-in-out infinite alternate; }"
           " .leg-back, .arm-front { animation: swing 1.4s ease-in-out infinite alternate-reverse; }"
           " .walker { animation: bob .7s ease-in-out infinite alternate; }"
           " .print { opacity: .25; animation: print 2.8s ease-in-out infinite; }"
           " .p1 { animation-delay: .93s; } .p2 { animation-delay: 1.86s; }"
           " @keyframes swing { from { transform: rotate(-20deg); } to { transform: rotate(20deg); } }"
           " @keyframes bob { from { transform: translateY(0); } to { transform: translateY(-2px); } }"
           " @keyframes print { 0%, 100% { opacity: .25; } 20% { opacity: .9; } } " + TWINKLE)
    static = (".leg-front, .leg-back { transform-origin: 168px 146px; } .arm-front, .arm-back { transform-origin: 168px 90px; }"
              " .leg-front, .arm-back { transform: rotate(-20deg); } .leg-back, .arm-front { transform: rotate(20deg); }")
    return body, css, static, "Persona que camina despacio, de perfil, apoyando un pie tras otro"


def guide_recorrido():
    p = PEOPLE["recorrido"]
    glow = ('<defs><linearGradient id="scan" x1="0" y1="0" x2="0" y2="1">'
            f'<stop offset="0" stop-color="{TEAL}" stop-opacity="0"/><stop offset=".5" stop-color="{TEAL}" stop-opacity=".35"/>'
            f'<stop offset="1" stop-color="{TEAL}" stop-opacity="0"/></linearGradient></defs>')
    band = '<rect class="scan" x="60" y="-20" width="200" height="40" rx="20" fill="url(#scan)"/>'
    route = arrow("M282 206 V34", "M275 42 L282 33 L289 42", "", "#94A3B8", 2.5)
    levels = [(206, "pies"), (190, "piernas"), (160, "abdomen"), (124, "brazos"), (74, "cabeza")]
    dots = "".join(f'<circle class="dot d{i}" cx="282" cy="{y}" r="5" fill="{TEAL_DARK}"/>' for i, (y, _) in enumerate(levels))
    body = (glow + spark(56, 60) + spark(30, 120, 2, "spark b") + shadow() + candle(52, 200)
            + seated(p) + band + route + dots)
    delays = " ".join(f".d{i} {{ animation-delay: {0.7 + i * 1.2:.1f}s; }}" for i in range(len(levels)))
    css = (".scan { animation: scan 7s ease-in-out infinite; }"
           " .flame { transform-origin: 60px 196px; animation: flicker 1.6s ease-in-out infinite; }"
           " .dot { opacity: .25; animation: dot 7s ease-in-out infinite; } " + delays
           + " @keyframes scan { 0% { transform: translateY(225px); opacity: 0; } 10% { opacity: 1; }"
           " 85% { transform: translateY(55px); opacity: 1; } 100% { transform: translateY(45px); opacity: 0; } }"
           " @keyframes dot { 0%, 30%, 100% { opacity: .25; } 8%, 18% { opacity: 1; } }"
           " @keyframes flicker { 0%, 100% { transform: scale(1, 1); } 50% { transform: scale(.85, 1.15); } } " + TWINKLE)
    static = ".scan { transform: translateY(160px); } .dot { opacity: .6; }"
    return body, css, static, ("Persona sentada; la atención recorre el cuerpo de los pies a la cabeza: "
                               "pies, piernas, abdomen, brazos y cabeza")


SENSE_ICONS = {
    "eye": '<path d="M-8 0 C-4 -6 4 -6 8 0 C4 6 -4 6 -8 0 Z"/><circle cx="0" cy="0" r="2.4" fill="{c}" stroke="none"/>',
    "hand": '<rect x="-5" y="-2" width="10" height="9" rx="3"/><path d="M-3.5 -2 V-8 M-1.2 -2 V-9 M1.2 -2 V-9 M3.5 -2 V-7 M-5 3 L-8 0"/>',
    "ear": '<path d="M-3 7 C-7 7 -7 2 -5 0 C-8 -3 -6 -9 0 -9 C6 -9 7 -2 3 1 C1 3 2 6 -1 7"/>',
    "nose": '<path d="M1 -8 C0 -3 -3 2 -4 4 C-2 6 2 6 4 4"/>',
    "mouth": '<path d="M-7 -1 C-3 4 3 4 7 -1 M-7 -1 C-3 -3 3 -3 7 -1"/>',
}


def sense_bubble(name, x, y, index, count):
    icon = SENSE_ICONS[name].format(c=TEAL_DARK)
    return (f'<g class="sense s{index}" transform="translate({x} {y})"><g class="pulse">'
            f'<circle r="15" fill="#FFFFFF" stroke="#CCFBF1" stroke-width="2"/>'
            f'<g fill="none" stroke="{TEAL_DARK}" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">{icon}</g>'
            f'<circle cx="12" cy="-11" r="7.5" fill="{TEAL_DARK}"/>'
            f'<text x="12" y="-7.6" text-anchor="middle" font-family="Nunito, Arial, sans-serif" font-size="10" '
            f'font-weight="800" fill="#FFFFFF">{count}</text></g></g>')


def guide_sentidos():
    p = PEOPLE["sentidos"]
    spots = [("eye", 104, 46, 5), ("hand", 86, 100, 4), ("ear", 160, 24, 3), ("nose", 216, 46, 2), ("mouth", 234, 100, 1)]
    bubbles = "".join(sense_bubble(name, x, y, i, n) for i, (name, x, y, n) in enumerate(spots))
    body = spark(52, 160, 2) + spark(272, 160, 2, "spark b") + shadow() + seated(p) + bubbles
    delays = " ".join(f".s{i} .pulse {{ animation-delay: {i * 2}s; }}" for i in range(5))
    css = (".pulse { transform-box: fill-box; transform-origin: center; opacity: .45;"
           " animation: sense 10s ease-in-out infinite; } " + delays
           + " @keyframes sense { 0%, 22%, 100% { opacity: .45; transform: scale(1); } 6%, 16% { opacity: 1; transform: scale(1.15); } } "
           + TWINKLE)
    return body, css, "", ("Persona sentada con cinco símbolos numerados: 5 cosas que ves, 4 que tocas, "
                           "3 sonidos, 2 olores y 1 sabor")


GUIDES = {
    "respiracion": guide_respiracion, "abdominal": guide_abdominal, "cuello": guide_cuello, "hombros": guide_hombros,
    "brazos": guide_brazos, "torso": guide_torso, "tobillos": guide_tobillos, "caminar": guide_caminar,
    "recorrido": guide_recorrido, "sentidos": guide_sentidos,
}


def svg(name, label, style, body):
    style_tag = f"<style>{style}</style>" if style else ""
    return (f'<svg xmlns="http://www.w3.org/2000/svg" class="gd-{name}" viewBox="0 0 320 240" role="img" '
            f'aria-label="{label}">{style_tag}<rect width="320" height="240" rx="16" fill="{MINT}"/>{body}</svg>\n')


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    for name, build in GUIDES.items():
        body, css, static_css, label = build()
        (OUT / f"{name}.svg").write_text(svg(name, label, css, body), encoding="utf-8")
        (OUT / f"{name}-static.svg").write_text(svg(name, label, static_css, body), encoding="utf-8")
        print(f"{name}.svg y {name}-static.svg")


if __name__ == "__main__":
    main()
