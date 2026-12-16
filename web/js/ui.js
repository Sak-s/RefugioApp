// Utilidades de interfaz: creación segura de nodos, avisos y modales.
// Todo el texto se inserta con textContent para evitar XSS.

export function el(tag, attrs = {}, ...children) {
  const node = document.createElement(tag);
  Object.entries(attrs).forEach(([key, value]) => {
    if (value === undefined || value === null || value === false) return;
    if (key === "class") node.className = value;
    else if (key.startsWith("on")) node.addEventListener(key.slice(2), value);
    else node.setAttribute(key, value === true ? "" : value);
  });
  children.flat().forEach((child) => {
    if (child === null || child === undefined || child === false) return;
    node.append(child instanceof Node ? child : document.createTextNode(String(child)));
  });
  return node;
}

// Icono SVG exportado de Figma (web/img/icons). Es decorativo: el texto o aria-label va en el control.
export function icon(name, size = 18) {
  return el("img", { src: `img/icons/${name}.svg`, width: size, height: size, alt: "", class: "icon" });
}

export function $(selector, root = document) {
  return root.querySelector(selector);
}

// Aviso emergente único (toast). Solo hay uno a la vez; los errores se anuncian como alerta.
export function toast(message, isError = false) {
  document.querySelector(".toast")?.remove();
  const node = el("div", { class: `toast${isError ? " toast-error" : ""}`, role: isError ? "alert" : "status" }, message);
  document.body.append(node);
  setTimeout(() => node.remove(), isError ? 5000 : 3200);
}

let dialogCount = 0;
const FOCUSABLE = "button:not([disabled]), a[href], input:not([disabled]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex='-1'])";

function trapFocus(event, box) {
  const nodes = [...box.querySelectorAll(FOCUSABLE)];
  if (!nodes.length) return;
  const first = nodes[0];
  const last = nodes[nodes.length - 1];
  if (event.shiftKey && document.activeElement === first) {
    event.preventDefault();
    last.focus();
  } else if (!event.shiftKey && document.activeElement === last) {
    event.preventDefault();
    first.focus();
  }
}

// Diálogo único de Refugio: aria-modal, foco atrapado, Esc o clic fuera para cerrar
// y el foco vuelve al control que lo abrió.
export function openModal({ title, content = [], className = "" }) {
  dialogCount += 1;
  const titleId = `dialog-title-${dialogCount}`;
  const box = el("div", { class: `modal-box ${className}`.trim(), role: "dialog", "aria-modal": "true", "aria-labelledby": titleId });
  const overlay = el("div", { class: "modal" }, box);
  const opener = document.activeElement;
  const onKey = (event) => {
    if (event.key === "Escape") close();
    else if (event.key === "Tab") trapFocus(event, box);
  };
  function close() {
    overlay.remove();
    document.removeEventListener("keydown", onKey);
    document.body.classList.remove("modal-open");
    opener?.focus?.();
    overlay.dispatchEvent(new Event("closed"));
  }
  box.append(
    el("button", { class: "modal-close", type: "button", "aria-label": "Cerrar", onclick: close }, "×"),
    el("h2", { id: titleId, class: "modal-title" }, title),
    ...content.filter(Boolean));
  overlay.addEventListener("click", (event) => event.target === overlay && close());
  document.addEventListener("keydown", onKey);
  document.body.classList.add("modal-open");
  document.body.append(overlay);
  const firstControl = [...box.querySelectorAll(FOCUSABLE)].find((node) => !node.classList.contains("modal-close"));
  (firstControl || box.querySelector(".modal-close")).focus();
  return { overlay, box, close };
}

// Reemplaza window.confirm: devuelve una promesa con true si la persona confirma.
export function confirmDialog({ title, message, confirmLabel = "Confirmar", danger = false }) {
  return new Promise((resolve) => {
    let answer = false;
    const accept = el("button", { class: `btn ${danger ? "btn-danger" : "btn-primary"}`, type: "button" }, confirmLabel);
    const cancel = el("button", { class: "btn btn-ghost", type: "button" }, "Cancelar");
    const { close, overlay } = openModal({
      title,
      className: "modal-confirm",
      content: [el("p", { class: "muted" }, message), el("div", { class: "modal-actions" }, cancel, accept)],
    });
    accept.addEventListener("click", () => { answer = true; close(); });
    cancel.addEventListener("click", close);
    overlay.addEventListener("closed", () => resolve(answer));
    cancel.focus();
  });
}

export async function withBusy(button, action) {
  const original = [...button.childNodes]; // Conserva texto e iconos.
  button.disabled = true;
  button.textContent = "Un momento…";
  try {
    return await action();
  } finally {
    button.disabled = false;
    button.replaceChildren(...original);
  }
}

function localDate(isoDate) {
  const [year, month, day] = isoDate.slice(0, 10).split("-").map(Number);
  return new Date(year, month - 1, day);
}

export function formatDate(isoDate) {
  return localDate(isoDate).toLocaleDateString("es-CO", { day: "numeric", month: "short", year: "numeric" });
}

// "5 de diciembre de 2026"
export function formatLongDate(isoDate) {
  return localDate(isoDate).toLocaleDateString("es-CO", { day: "numeric", month: "long", year: "numeric" });
}

export function todayISO() {
  const now = new Date();
  now.setMinutes(now.getMinutes() - now.getTimezoneOffset());
  return now.toISOString().slice(0, 10);
}
