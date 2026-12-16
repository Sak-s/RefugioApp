// Pantalla Restablecer contraseña (desde el enlace temporal).
import { api } from "./api.js";
import { bindPasswordToggles, PASSWORD_RULE } from "./auth.js";
import { mountLayout } from "./layout.js";
import { $, toast, withBusy } from "./ui.js";

const token = new URLSearchParams(window.location.search).get("token") || "";

async function reset(event) {
  event.preventDefault();
  const password = $("#password").value;
  let problem = "";
  if (!token) problem = "El enlace no es válido. Solicita uno nuevo.";
  else if (!PASSWORD_RULE.test(password)) problem = "La contraseña debe tener al menos 8 caracteres, con letras y números.";
  else if (password !== $("#confirm").value) problem = "Las contraseñas no coinciden.";
  $("#reset-error").textContent = problem;
  if (problem) return;
  await withBusy($("#reset-btn"), async () => {
    try {
      const { message } = await api("/auth/reset-password", { method: "POST", body: { token, new_password: password } });
      toast(message);
      setTimeout(() => { window.location.href = "login.html"; }, 1500);
    } catch (error) {
      $("#reset-error").textContent = error.message;
    }
  });
}

mountLayout({ minimal: true });
bindPasswordToggles();
$("#reset-form").addEventListener("submit", reset);
