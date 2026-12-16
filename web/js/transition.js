// Transición de entrada después de iniciar sesión o crear cuenta: la hoja del logo cae balanceándose,
// toca el agua (ondas), se desliza y aparece "Refugio". Luego entra la página de destino.
// Se salta con clic, Esc o Enter. Si algo falla, se navega igual. Con movimiento reducido,
// solo un fundido breve del logo completo.
import { el, icon } from "./ui.js";

const FULL_MS = 2800;
const REDUCED_MS = 700;

function buildOverlay(message, reduced) {
  const leaf = el("span", { class: "lt-leaf" },
    el("span", { class: "lt-fall" }, el("span", { class: "lt-sway" }, el("span", { class: "lt-bob" }, icon("leaf", 52)))));
  return el("div", { class: `leaf-transition${reduced ? " lt-reduced" : ""}`, tabindex: "-1", role: "status" },
    el("span", { class: "sr-only" }, message),
    el("div", { class: "lt-stage", "aria-hidden": "true" },
      el("span", { class: "lt-water" }),
      el("span", { class: "lt-ripples" }, el("i", {}), el("i", {}), el("i", {})),
      el("span", { class: "lt-logo" }, leaf, el("span", { class: "lt-word" }, "Refugio"))));
}

export function playEntryTransition(target, message = "Iniciando sesión…") {
  let done = false;
  const go = () => {
    if (done) return;
    done = true;
    try {
      sessionStorage.setItem("refugio_entry", "1"); // La página de destino hace la entrada suave (entry.js).
    } catch {
      // Sin sessionStorage: la página carga normal.
    }
    window.location.href = target;
  };
  try {
    const reduced = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    const overlay = buildOverlay(message, reduced);
    document.body.append(overlay);
    overlay.focus();
    overlay.addEventListener("click", go);
    document.addEventListener("keydown", (event) => (event.key === "Escape" || event.key === "Enter") && go());
    setTimeout(go, reduced ? REDUCED_MS : FULL_MS);
  } catch {
    go();
  }
}
