// Lógica compartida por las pantallas de acceso.
import { $ } from "./ui.js";

// Las reglas viven en account-rules.js (sin DOM, con pruebas); aquí se reexportan.
export { EMAIL_RULE, PASSWORD_RULE } from "./account-rules.js";

// Botón "Mostrar / Ocultar" de un campo de contraseña (data-toggle = id del campo).
export function bindPasswordToggle(button, input = $(`#${button.dataset.toggle}`)) {
  button.addEventListener("click", () => {
    const hidden = input.type === "password";
    input.type = hidden ? "text" : "password";
    button.querySelector("span").textContent = hidden ? "Ocultar" : "Mostrar";
  });
}

export function bindPasswordToggles() {
  document.querySelectorAll("[data-toggle]").forEach((button) => bindPasswordToggle(button));
}

export function nextPage() {
  const next = new URLSearchParams(window.location.search).get("next") || "";
  return /^[a-z-]+\.html$/.test(next) ? next : "index.html"; // Evita redirecciones abiertas.
}
