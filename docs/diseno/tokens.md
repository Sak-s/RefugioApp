# Tokens de diseño (Figma → web)

Archivo Figma: `Web-Refugio` (4KU8XrXmA73Fi8G4WzlrH7). Frames de 1440 px de ancho.

| Pantalla | node-id | Captura |
|---|---|---|
| Inicio | 5:1078 | `figma/inicio.png` |
| Ejercicios | 26:1803 | `figma/ejercicios.png` |
| Diario de descarga | 29:2375 | `figma/diario.png` |
| Iniciar sesión | 26:2026 | `figma/login.png` |
| Crear cuenta | 29:2125 | `figma/registro.png` |

Los iconos e ilustraciones se exportaron desde Figma en formato SVG a `web/img/icons/`.

## Color

| Token CSS | Valor | Uso en Figma |
|---|---|---|
| `--bg` | `#f8fafc` | Fondo de página, campos internos |
| `--card` | `#ffffff` | Tarjetas |
| `--card-line` | `#f1f5f9` | Borde de tarjetas |
| `--line` | `#e2e8f0` | Borde de campos, cabecera y pie |
| `--text` | `#1e293b` | Títulos |
| `--text-2` | `#334155` | Etiquetas, marca, texto fuerte |
| `--muted` | `#64748b` | Texto secundario |
| `--placeholder` | `#94a3b8` | Marcadores de posición |
| `--teal` | `#0d9488` | Acento: subrayado de navegación, bordes activos, iconos |
| `--teal-strong` | `#0a7f74` | Texto y fondo de botones verde azulado (ver nota AA) |
| `--mint` | `#e6f6f2` | Destacados, botón suave |
| `--navy` | `#1e293b` | Botón oscuro |
| `--sky` / `--sky-text` | `#e0f2fe` / `#1d4ed8` | Respiración |
| `--lavender` / `--indigo` | `#eceffd` / `#4f46e5` | Calma |
| `--peach` / `--orange` | `#ffedd5` / `#c2410c` | Movimiento suave |
| `--sos-bg` / `--sos-text` | `#ffe4e6` / `#be123c` | Botón SOS |

**Nota de accesibilidad (WCAG AA):** algunos colores del diseño no llegan a 4,5:1 sobre blanco y se oscurecieron un poco:

| Color de Figma | Uso | Contraste | Color en la web |
|---|---|---|---|
| `#0d9488` | Texto y botones | 3,7:1 | `#0a7f74` (4,9:1) |
| `#6366f1` | Etiqueta "Calma" | 4,5:1 justo | `#4f46e5` |
| `#c65b1b` y `#ea580c` | Etiquetas "Movimiento" y "Video" | Menos de 4,5:1 | `#c2410c` |
| `#94a3b8` | Enlaces del pie | Menos de 4,5:1 | `#64748b` |

## Tipografía

Nunito con pesos 400, 600, 700 y 800.

| Elemento | Tamaño / interlineado | Peso |
|---|---|---|
| H1 | 36 / 44 | 800 |
| H2 de sección | 24 / 32 | 700–800 |
| Título destacado | 28 / 36 | 800 |
| Título de tarjeta | 18 / 26 | 700 |
| Cuerpo | 16 / 24 | 400 |
| Secundario | 14 / 20–22 | 400 |
| Meta | 12 | 600–700 |

## Forma y espacio

- **Radios:** tarjetas 24, bloques internos 16, campos 12, botones y chips 999.
- **Sombras:** `0 1px 2px rgba(0,0,0,.05)` en tarjetas, `0 10px 15px rgba(0,0,0,.1)` en el botón principal de Inicio.
- **Contenedor:** 1104 px (márgenes de 168 px en 1440).
- **Cabecera:** 64 px de alto.
- **Separación vertical entre secciones:** 64 px en Inicio y 40 px en Ejercicios.
- **Alturas de controles:** campos 52 px, búsqueda 48 px, botón principal 48 px, chips 38 px, botón de tarjeta 36 px.

## Dónde viven los tokens

- **Web:** variables `:root` de `web/css/styles.css`.
- **Móvil:** `RefugioColors`, `RefugioShapes` y la tipografía de Material 3 en `mobile/.../ui/theme/Theme.kt`. Los componentes compartidos (`ScreenHeader`, `MoodSelector`, `ExerciseCard`, `RefugioCard`, `InfoBox`) los usan.
- **Escritorio:** constantes de `desktop/.../ui/Theme.java`. Usa Nunito si está instalada en el equipo; si no, la sans-serif del sistema.

En móvil y escritorio los iconos siguen siendo emojis, porque los SVG de Figma no se convirtieron a vectores de Android ni a iconos de Swing.

## Diferencias intencionales con Figma

- **Navegación:** dice "Mi espacio" en lugar de "Recursos", porque esa es la pantalla que existe; los recursos están en el botiquín de Inicio.
- **Duraciones:** salen de la API (`seed.py`). Por eso "Liberar Tensión" muestra 5 min y no 3 min.
- **Botón "Favoritos" en Ejercicios:** se añadió el chip para la funcionalidad de favoritos.
- **Inicio sin "Paisaje Sonoro":** por decisión del equipo, Herramientas de Alivio Rápido muestra dos tarjetas en rejilla de 2 columnas. El ejercicio sigue disponible en Ejercicios.
- **Diario rápido de Inicio:** los botones tienen texto visible y están debajo del campo, no encima. "Guardar en mi diario" (primario, con icono de marcador) reemplaza a "Soltar", y "Borrar sin guardar" (fantasma, con la llama) reemplaza al botón de solo icono. Borrar pide confirmación si hay texto y lo desvanece como si se quemara, salvo con movimiento reducido. Una línea de ayuda explica las dos opciones y, sin sesión, se avisa que guardar requiere una cuenta. La metáfora de "soltar" queda en la ayuda.
- **Ánimos de Inicio:** cada emoji lleva su nombre visible debajo (Agobio, Inquietud, Neutral, Bien, Calma), igual que en el diario. El nombre visible es el nombre accesible.
- **Tarjeta "Liberar Tensión":** el botón de reproducir muestra el texto "Comenzar" junto al icono.
- **Botones de solo icono que se mantienen:** cerrar (×), mostrar contraseña, favoritos (♥) y el avatar de la cuenta en la cabecera (enlace con `aria-label` "Mi espacio" o "Iniciar sesión").
- **Ilustración del acceso:** el panel izquierdo de Iniciar sesión, Crear cuenta y Restablecer contraseña usa la ilustración de meditación de las guías (`web/img/guides/respiracion.svg` y su versión fija), en lugar de la ilustración de Figma. Se retiró `web/img/icons/auth-illustration.svg` (y su versión animada) porque quedó sin uso.
- **Estado vacío del diario:** cuando la persona no tiene entradas, se muestra la misma ilustración de meditación con una invitación a escribir la primera entrada.
- **Fecha del diario:** ya no hay selector. Se muestra como texto de solo lectura ("Hoy, 5 de diciembre de 2026") y la asigna el servidor.
- **Diario:** cada entrada tiene solo la acción Eliminar, con diálogo de confirmación. Las entradas no se pueden editar, por decisión del equipo; la API responde 405 a PUT.

## Componentes (web)

Sistema único para todas las páginas: Inicio, Ejercicios, Diario, acceso, Mi espacio, Administración, Restablecer, Privacidad y Términos.

### Escala tipográfica

Nunito. Variables en `:root` de `web/css/styles.css`. No se usan tamaños fuera de esta escala, salvo los emojis de ánimo.

| Variable | Tamaño / interlineado | Uso |
|---|---|---|
| `--fs-display` | 36 / 44 | H1 en escritorio, números de cuenta regresiva |
| `--fs-title` | 28 / 36 | H1 en móvil, título destacado, indicadores |
| `--fs-h2` | 24 / 32 | H2 de sección |
| `--fs-subtitle` | 20 / 28 | H2 dentro de tarjetas y título de diálogos |
| `--fs-h3` | 18 / 26 | Título de tarjeta, paso actual del reproductor |
| `--fs-body` | 16 / 24 | Cuerpo y botones medianos |
| `--fs-small` | 14 / 20 | Texto secundario, botones pequeños, avisos |
| `--fs-meta` | 12 / 16 | Etiquetas, fechas, navegación móvil |

### Botones

Clase base `.btn` más una variante y, si hace falta, un tamaño. Los colores salen de las variables `--btn-bg`, `--btn-fg`, `--btn-hover` y `--btn-border`.

| Variante | Clase | Uso |
|---|---|---|
| Primario | `.btn-primary` | Acción principal: guardar, iniciar sesión, terminar ejercicio |
| Secundario | `.btn-secondary` | Acción suave: comenzar un ejercicio, ver más |
| Fantasma | `.btn-ghost` | Acción de bajo énfasis: cancelar, filtrar, limpiar filtros, cerrar sesión |
| Peligro | `.btn-danger` | Acción destructiva o de emergencia: eliminar, llamar a una línea SOS |

| Tamaño | Clase | Alto |
|---|---|---|
| Pequeño | `.btn-sm` | 36 px |
| Mediano | (por defecto) | 48 px |
| Grande | `.btn-lg` | 56 px o más |

- **Estados:** `:hover` cambia a `--btn-hover`; `:focus-visible` muestra el anillo `--focus-ring` (3 px `#5eead4`); `:disabled` baja la opacidad a 0,55 y usa el cursor `not-allowed`.
- **Acentos de Figma:** `.btn-dark` (botón principal de Inicio) y `.btn-sky` (tarjeta de respiración) solo cambian el color y heredan tamaños y estados.
- **Ancho completo:** `.btn-block`. **Grupo de botones:** `.btn-row`.

### Diálogo (modal)

`openModal({ title, content, className })` en `web/js/ui.js` es el único diálogo:

- Usa `role="dialog"`, `aria-modal="true"` y `aria-labelledby` apuntando al título.
- El foco queda atrapado con Tab y Shift+Tab.
- Se cierra con Esc, con el botón × o con un clic fuera. Al cerrar, el foco vuelve al control que lo abrió.
- Mientras está abierto, el fondo no se desplaza.

`confirmDialog({ title, message, confirmLabel, danger })` reemplaza a `window.confirm`: devuelve una promesa con `true` o `false` y pone el foco en "Cancelar". La web no usa `alert`, `confirm` ni `prompt`.

Lo usan el botón SOS, la recuperación de contraseña, el reproductor de ejercicios, el formulario de ejercicios del admin y las confirmaciones de eliminar entrada, ejercicio o cuenta.

### Aviso emergente (toast)

`toast(mensaje, esError)` muestra un solo aviso a la vez, abajo y centrado (por encima de la navegación móvil):

- Los avisos normales usan `role="status"` y duran 3,2 s.
- Los errores usan `role="alert"`, fondo `--sos-text` y duran 5 s.

### Guías visuales de ejercicios

Las ilustraciones son SVG originales en `web/img/guides/`. Siguen un estilo plano editorial: persona completa sin rasgos faciales, blusa `#14B8A6`/`#0D9488`, pantalón oscuro, sombra elíptica en el suelo, pocos adornos (destellos, corazón, vela) y fondo `#E6F6F2`. Cada guía tiene dos archivos: `nombre.svg`, animado con CSS dentro del SVG, y `nombre-static.svg`, que se usa con `prefers-reduced-motion: reduce` mediante `<picture>`.

`web/js/guides.js` elige la guía de cada paso en este orden:

1. Por palabras clave del texto del paso.
2. Por la categoría del ejercicio.
3. Una guía genérica.

La ilustración es decorativa (`aria-hidden`): la instrucción sigue siendo el texto del paso.

| Guía | Archivo | Persona | Palabras clave (en orden de prioridad) |
|---|---|---|---|
| Recorrido por el cuerpo | `recorrido` | Piel morena, moño bajo | lleva la atención, atención a, sube despacio, recorrido, acuéstate |
| Caminar | `caminar` | Piel morena, trenza; de perfil | camina, pasos, paseo, pie(s) |
| Cinco sentidos | `sentidos` | Piel clara, pelo rizado corto | nombra, sentidos, sonido(s), olores, sabor |
| Tobillos | `tobillos` | Persona mayor, pelo canoso; sentada en un banco | tobillos, piernas |
| Torso | `torso` | Piel oscura, pelo corto | torso, tronco |
| Hombros | `hombros` | Piel media, melena corta | gira/rueda/sube/eleva/mueve los hombros ("suelta los hombros" no cuenta) |
| Brazos | `brazos` | Piel clara, cola de caballo | brazos |
| Cuello | `cuello` | Piel oscura, pelo rizado recogido | cuello, cabeza |
| Respiración abdominal | `abdominal` | Piel morena, pelo corto; acostada boca arriba | abdomen, abdominal, barriga, vientre |
| Respiración sentada | `respiracion` | Piel clara, moño | inhala, exhala, respira, aire |

- **Qué enseña cada guía:** la postura inicial, la dirección del movimiento con flechas y su rango (posición inicial o final atenuada). Por ejemplo, en hombros se ve el círculo del giro hacia atrás, en brazos la trayectoria desde abajo hasta arriba, en cuello los hombros abajo y la inclinación a cada lado, y en cinco sentidos los números 5-4-3-2-1.
- **Sincronizadas con el círculo:** en los ejercicios con patrón de respiración, la guía (`respiracion` o `abdominal`) se inserta en la página y el reproductor le pone `data-phase` (inhala, retener, exhala, pausa) y `--phase-s` (duración de la fase). Así el pecho o el abdomen se mueven al ritmo exacto, y aparecen la flecha de aire por la nariz, la insignia de pausa al sostener y la flecha de aire por la boca. Sus clases llevan prefijo (`resp-`, `abd-`) porque, al estar en la página, sus estilos son globales. Sin `data-phase` (por ejemplo en el login) siguen su propio ciclo sin indicaciones.
- **Respaldos:** un paso "Repite…" sin palabras clave conserva la guía del paso anterior. Si no hay coincidencia, se usa la guía de la categoría: Respiración y Calma → `respiracion`; Movimiento suave → `brazos`. Si tampoco hay, la genérica es `respiracion`.
- **Generador:** las ilustraciones se generan con `python3 docs/diseno/guias/generar_guias.py`. Comparten las mismas partes del cuerpo, así que se ajustan en un solo lugar.
- **Pruebas:** `node --test "web/tests/*.test.mjs"` comprueba la elección con los pasos reales del catálogo.

### Transición de entrada

`playEntryTransition(destino, mensaje)` en `web/js/transition.js` se usa al iniciar sesión y al crear cuenta. Usa la hoja del logo (`icon("leaf")`) sobre un fondo de `--bg` a `--mint`, y dura unos 2,8 s:

1. La hoja cae con vaivén y rotación (1,3 s).
2. Toca el agua: tres ondas elípticas que se expanden y se desvanecen, y la hoja flota un instante.
3. La hoja se desliza a la izquierda y se revela "Refugio" (desde 1,9 s).
4. Todo se desvanece y se navega a la página de destino.

- **Saltar:** clic, Esc o Enter navegan de inmediato.
- **Si algo falla:** el `try/catch` y un temporizador garantizan la navegación aunque la animación falle.
- **Movimiento reducido:** solo un fundido del logo completo y navegación a los 0,7 s.
- **Llegada a la página:** el overlay termina en `--bg` sólido, el mismo fondo con que arranca la página (`html` también usa `--bg`), así que no hay flash. Antes de navegar deja la marca `refugio_entry` en `sessionStorage`. En el destino, `js/entry.js` (script clásico pequeño en el `<head>`, no inline) oculta el contenido antes del primer pintado. `revealEntry()` lo muestra en escalera (cabecera, secciones y pie, con 70 ms de diferencia, 0,45 s, subiendo 10 px) cuando los datos principales están pintados: Inicio y Diario esperan sus datos y las demás páginas se revelan al montar la cabecera. Si nadie lo revela, aparece solo a los 1,5 s. Con movimiento reducido es solo un fundido de 0,25 s. Sin la marca, la carga normal no cambia.
- **Accesibilidad:** el overlay tiene `role="status"` con el texto oculto "Iniciando sesión…" (o "Creando tu espacio…") y recibe el foco.

