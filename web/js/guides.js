// Guías visuales de los ejercicios: ilustraciones SVG propias (web/img/guides, generadas con
// docs/diseno/guias/generar_guias.py) elegidas por palabras clave del paso, con respaldo por
// categoría y uno genérico. Son decorativas: el texto del paso y la cuenta regresiva siguen
// siendo la instrucción.
import { el } from "./ui.js";

// El orden importa: "Sube despacio por piernas, abdomen, brazos y cabeza" es un recorrido, no brazos.
const KEYWORD_GUIDES = [
  { name: "recorrido", pattern: /\b(lleva la atención|atención a|sube despacio|recorr\w*|tensión que encuentres|acuéstate)\b/i },
  { name: "caminar", pattern: /\b(camin\w*|pasos?|paseo|pies?)\b/i },
  { name: "sentidos", pattern: /\b(nombra|sentidos|sonidos?|olores?|sabor)\b/i },
  { name: "tobillos", pattern: /\b(tobillos?|piernas?)\b/i },
  { name: "torso", pattern: /\b(torso|tronco)\b/i },
  { name: "hombros", pattern: /\b(gira|rueda|sube|eleva|mueve)\w* (los )?hombros\b/i },
  { name: "brazos", pattern: /\bbrazos?\b/i },
  { name: "cuello", pattern: /\b(cuello|cabeza)\b/i },
  { name: "abdominal", pattern: /\b(abdomen|abdominal|barriga|vientre)\b/i },
  { name: "respiracion", pattern: /\b(inhala|exhala|respira\w*|aire)\b/i },
];

const CATEGORY_GUIDES = { respiracion: "respiracion", calma: "respiracion", movimiento: "brazos" };
const GENERIC_GUIDE = "respiracion";
const REPEAT = /^repite\b/i;

// previous: guía del paso anterior. "Repite hacia la izquierda" conserva la guía de ese paso.
export function guideFor(stepText, category, previous = null) {
  const match = KEYWORD_GUIDES.find(({ pattern }) => pattern.test(stepText));
  if (match) return match.name;
  if (previous && REPEAT.test(stepText)) return previous;
  return CATEGORY_GUIDES[category] || GENERIC_GUIDE;
}

function setSources(picture, name) {
  const [source, image] = picture.children;
  source.srcset = `img/guides/${name}.svg`;
  image.src = `img/guides/${name}-static.svg`;
  picture.dataset.guide = name;
}

// <picture> decorativo de una guía: animada, o fija si la persona prefiere menos movimiento.
export function guidePicture(name, className) {
  const picture = el("picture", { class: className, "aria-hidden": "true" },
    el("source", { media: "(prefers-reduced-motion: no-preference)" }),
    el("img", { alt: "", width: 320, height: 240 }));
  if (name) setSources(picture, name);
  return picture;
}

// Ilustración que cambia según el paso del ejercicio.
export function guideIllustration(category) {
  const picture = guidePicture(null, "guide-art");
  const show = (stepText) => {
    const name = guideFor(stepText, category, picture.dataset.guide || null);
    if (picture.dataset.guide !== name) setSources(picture, name);
  };
  return { node: picture, show, setPhase: () => {} };
}

// Guías de respiración que siguen las fases del círculo (data-phase y --phase-s en la raíz del SVG).
const SYNCED_GUIDES = new Set(["respiracion", "abdominal"]);
const svgTexts = new Map();

function loadSvg(file) {
  if (!svgTexts.has(file)) {
    svgTexts.set(file, fetch(`img/guides/${file}`).then((response) => {
      if (!response.ok) throw new Error(file);
      return response.text();
    }));
  }
  return svgTexts.get(file);
}

// El SVG propio (mismo origen, sin scripts) se inserta en la página para poder cambiar su fase.
// Si no se puede cargar, se muestra la imagen normal, que sigue su propio ciclo.
export function syncedGuide(name) {
  const guide = SYNCED_GUIDES.has(name) ? name : "respiracion";
  const holder = el("div", { class: "guide-art", "aria-hidden": "true" });
  const reduced = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
  const state = { svg: null, phase: null };
  const apply = () => {
    if (!state.svg || !state.phase) return;
    state.svg.dataset.phase = state.phase.key;
    state.svg.style.setProperty("--phase-s", `${state.phase.seconds}s`);
  };
  loadSvg(`${guide}${reduced ? "-static" : ""}.svg`)
    .then((text) => {
      const parsed = new DOMParser().parseFromString(text, "image/svg+xml").documentElement;
      state.svg = document.importNode(parsed, true);
      state.svg.removeAttribute("role");
      holder.append(state.svg);
      apply();
    })
    .catch(() => holder.append(guidePicture(guide, "")));
  const setPhase = (key, seconds) => {
    state.phase = { key, seconds };
    apply();
  };
  return { node: holder, show: () => {}, setPhase };
}

// Guía del reproductor: sincronizada si el ejercicio tiene patrón de respiración; si no, cambia con cada paso.
export function exerciseGuide(exercise, firstStep) {
  if (!exercise.breathing_pattern) return guideIllustration(exercise.category);
  return syncedGuide(guideFor(firstStep, exercise.category));
}
