// Encabezado, pie de página y botón SOS comunes a todas las pantallas.
import { registerVisit } from "./anonymous.js";
import { api, session } from "./api.js";
import { el, icon, openModal } from "./ui.js";

const LINKS = [
  { href: "index.html", label: "Inicio" },
  { href: "ejercicios.html", label: "Ejercicios" },
  { href: "diario.html", label: "Diario" },
  { href: "perfil.html", label: "Mi espacio" },
];

function logo(leafIcon = "leaf", size = 24) {
  return el("a", { href: "index.html", class: "logo", "aria-label": "Refugio, ir al inicio" }, icon(leafIcon, size), "Refugio");
}

function navLinks(current, className) {
  return el("nav", { class: className, "aria-label": "Principal" },
    LINKS.map(({ href, label }) => el("a", { href, class: href === current ? "active" : null }, label)));
}

export async function showSos() {
  const list = el("div", {}, el("p", { class: "muted" }, "Cargando líneas de ayuda…"));
  openModal({
    title: "¿Necesitas ayuda ahora?",
    content: [
      el("p", { class: "muted small" }, "No estás solo. Si sientes que estás en riesgo, comunícate con una línea de atención. Es gratuita y confidencial."),
      list,
      el("p", { class: "small muted" }, "Refugio es una herramienta de bienestar y no reemplaza la atención profesional."),
    ],
  });
  try {
    const lines = await api("/help-lines");
    list.replaceChildren(...lines.map((line) => el("div", { class: "help-line" },
      el("div", {}, el("strong", {}, line.name), el("div", { class: "small muted" }, line.description)),
      el("a", { class: "btn btn-danger btn-sm", href: `tel:${line.number}` }, `Llamar ${line.number}`))));
  } catch {
    list.replaceChildren(el("div", { class: "help-line" }, el("strong", {}, "Línea 106 · Salud mental"),
      el("a", { class: "btn btn-danger btn-sm", href: "tel:106" }, "Llamar 106")));
  }
}

function header(current, minimal) {
  const user = session.user();
  const account = el("a", {
    href: user ? "perfil.html" : "login.html",
    class: "avatar",
    title: user ? `Mi espacio (${user.name})` : "Iniciar sesión",
    "aria-label": user ? "Mi espacio" : "Iniciar sesión",
  }, user ? user.name.charAt(0).toUpperCase() : icon("user-round", 16));
  const actions = el("div", { class: "topbar-actions" },
    el("button", { class: "btn-sos", type: "button", onclick: showSos, "aria-label": "SOS, líneas de ayuda" }, icon("phone", 14), "SOS"),
    minimal ? null : account);
  return el("header", { class: "topbar" },
    el("div", { class: "container" }, logo(), minimal ? null : navLinks(current, "nav"), actions));
}

function footer() {
  return el("footer", { class: "footer" },
    logo("leaf-muted", 18),
    el("p", {}, "Esta herramienta ha sido diseñada para el bienestar diario, pero ",
      el("strong", {}, "no reemplaza la ayuda profesional."),
      " Si sientes que el estrés te abruma, por favor busca el apoyo de un especialista."),
    el("nav", { "aria-label": "Legal" }, el("a", { href: "privacidad.html" }, "Privacidad"),
      el("span", { "aria-hidden": "true" }, "•"), el("a", { href: "terminos.html" }, "Términos")),
    el("p", { class: "copyright" }, `© ${new Date().getFullYear()} Refugio. Todos los derechos reservados.`));
}

// Revela la página si llega desde la transición de entrada (ver entry.js). Sin la marca no hace nada.
export function revealEntry() {
  const root = document.documentElement;
  if (!root.classList.contains("entering") || root.classList.contains("entered")) return;
  sessionStorage.removeItem("refugio_entry");
  requestAnimationFrame(() => root.classList.add("entered"));
}

// waitForData: la página llamará a revealEntry() cuando sus datos principales estén pintados.
export function mountLayout({ minimal = false, waitForData = false } = {}) {
  const current = window.location.pathname.split("/").pop() || "index.html";
  document.body.prepend(header(current, minimal));
  document.body.append(footer());
  if (!minimal) document.body.append(navLinks(current, "mobile-nav"));
  registerVisit();
  if (!waitForData) revealEntry();
}

export function requireLogin() {
  if (!session.isLoggedIn()) {
    const back = encodeURIComponent(window.location.pathname.split("/").pop());
    window.location.replace(`login.html?next=${back}`);
    return false;
  }
  return true;
}
