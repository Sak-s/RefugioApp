// Pantalla Iniciar sesión.
import { SESSION_CLOSED_MESSAGE } from "./account-rules.js";
import { api, session } from "./api.js";
import { bindPasswordToggles, EMAIL_RULE, nextPage } from "./auth.js";
import { mountLayout } from "./layout.js";
import { playEntryTransition } from "./transition.js";
import { $, el, openModal, toast, withBusy } from "./ui.js";

async function login(event) {
  event.preventDefault();
  const email = $("#email").value.trim();
  const password = $("#password").value;
  const remember = $("#remember").checked;
  if (!EMAIL_RULE.test(email) || !password) {
    $("#login-error").textContent = "Escribe tu correo y tu contraseña.";
    return;
  }
  await withBusy($("#login-btn"), async () => {
    try {
      const data = await api("/auth/login", { method: "POST", body: { email, password, remember } });
      session.save(data, remember);
      playEntryTransition(nextPage());
    } catch (error) {
      $("#login-error").textContent = error.message;
    }
  });
}

function forgotPassword(event) {
  event.preventDefault();
  const input = el("input", { type: "email", class: "input", id: "forgot-email", value: $("#email").value });
  const send = el("button", { class: "btn btn-primary btn-block", type: "button" }, "Enviar enlace");
  const { close } = openModal({
    title: "Recuperar contraseña",
    content: [
      el("p", { class: "muted small" }, "Te enviaremos un enlace temporal (válido 30 minutos) para crear una nueva contraseña."),
      el("div", { class: "field" }, el("label", { for: "forgot-email" }, "Correo electrónico"), input),
      send,
    ],
  });
  send.addEventListener("click", async () => {
    try {
      const { message } = await api("/auth/forgot-password", { method: "POST", body: { email: input.value.trim() } });
      toast(message);
      close();
    } catch (error) {
      toast(error.message, true);
    }
  });
}

function explainClosedSession() {
  if (new URLSearchParams(window.location.search).get("sesion") === "cerrada") {
    $("#login-error").textContent = SESSION_CLOSED_MESSAGE;
  }
}

mountLayout({ minimal: true });
explainClosedSession();
bindPasswordToggles();
$("#login-form").addEventListener("submit", login);
$("#forgot").addEventListener("click", forgotPassword);
