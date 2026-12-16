// Pantalla Crear cuenta: validación en el cliente (el servidor vuelve a validar).
import { api, session } from "./api.js";
import { bindPasswordToggles, EMAIL_RULE, nextPage, PASSWORD_RULE } from "./auth.js";
import { forgetAnonymous, storedAnonId } from "./anonymous.js";
import { mountLayout } from "./layout.js";
import { playEntryTransition } from "./transition.js";
import { $, withBusy } from "./ui.js";

function readForm() {
  return {
    name: $("#name").value.trim(),
    email: $("#email").value.trim(),
    password: $("#password").value,
    confirm: $("#confirm").value,
    accept_terms: $("#terms").checked,
  };
}

function validate(form) {
  if (form.name.length < 2) return "Escribe tu nombre.";
  if (!EMAIL_RULE.test(form.email)) return "Escribe un correo válido.";
  if (!PASSWORD_RULE.test(form.password)) return "La contraseña debe tener al menos 8 caracteres, con letras y números.";
  if (form.password !== form.confirm) return "Las contraseñas no coinciden.";
  if (!form.accept_terms) return "Debes aceptar los Términos de uso y la Política de privacidad.";
  return "";
}

async function register(event) {
  event.preventDefault();
  const form = readForm();
  const problem = validate(form);
  $("#register-error").textContent = problem;
  if (problem) return;
  const { confirm, ...body } = form;
  const anon = storedAnonId(); // Si venía sin cuenta, cuenta como conversión (no se guarda la relación).
  await withBusy($("#register-btn"), async () => {
    try {
      session.save(await api("/auth/register", { method: "POST", body: anon ? { ...body, anon_id: anon } : body }));
      forgetAnonymous();
      playEntryTransition(nextPage(), "Creando tu espacio…");
    } catch (error) {
      $("#register-error").textContent = error.message;
    }
  });
}

mountLayout({ minimal: true });
bindPasswordToggles();
$("#register-form").addEventListener("submit", register);
