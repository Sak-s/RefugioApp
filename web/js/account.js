// Mi espacio · "Tu cuenta": datos personales, correo con código, contraseña y descarga de datos (RC-17).
// Las reglas de validación están en account-rules.js; aquí solo va la interfaz.
import {
  codeError, emailError, formatCountdown, maskEmail, nameError, normalizePhone, passwordChangeError,
  phoneError, resendWait,
} from "./account-rules.js";
import { api, session } from "./api.js";
import { bindPasswordToggle } from "./auth.js";
import { $, el, icon, openModal, toast, withBusy } from "./ui.js";

const ME = "/auth/me";
let currentUser = null;
let fieldCount = 0;

// ---------- piezas de formulario ----------

function field({ label, type = "text", ...attrs }) {
  fieldCount += 1;
  const id = `account-field-${fieldCount}`;
  const input = el("input", { class: "input", id, type, ...attrs });
  return { input, node: el("div", { class: "field" }, el("label", { for: id }, label), input) };
}

function passwordField(label, autocomplete) {
  fieldCount += 1;
  const id = `account-field-${fieldCount}`;
  const input = el("input", { id, type: "password", autocomplete, maxlength: 72 });
  const toggle = el("button", { type: "button", class: "toggle-pass", "aria-label": `Mostrar u ocultar ${label.toLowerCase()}` },
    icon("eye"), el("span", {}, "Mostrar"));
  bindPasswordToggle(toggle, input);
  const box = el("div", { class: "input-icon" }, icon("lock"), input, toggle);
  return { input, node: el("div", { class: "field" }, el("label", { for: id }, label), box) };
}

function errorLine() {
  return el("p", { class: "error", role: "alert", "aria-live": "assertive" });
}

function dialogActions(...buttons) {
  return el("div", { class: "modal-actions" }, ...buttons);
}

// Ejecuta la llamada mostrando el error de la API en el formulario abierto (nunca trazas).
async function submit(button, errorNode, action) {
  errorNode.textContent = "";
  await withBusy(button, async () => {
    try {
      await action();
    } catch (error) {
      errorNode.textContent = error.message;
    }
  });
}

// ---------- datos personales ----------

function renderProfile() {
  $("#profile-name").value = currentUser.name;
  $("#profile-phone").value = currentUser.phone || "";
}

function showUserName() {
  $("#hello").textContent = `Hola, ${currentUser.name}`;
  const avatar = document.querySelector(".topbar .avatar");
  if (avatar) avatar.textContent = currentUser.name.charAt(0).toUpperCase();
}

function adoptUser(user) {
  currentUser = user;
  session.updateUser(user);
  showUserName();
  renderEmail();
}

async function saveProfile(event) {
  event.preventDefault();
  const name = $("#profile-name").value.trim();
  const phone = normalizePhone($("#profile-phone").value);
  const problem = nameError(name) || phoneError(phone);
  $("#profile-error").textContent = problem;
  if (problem) return;
  await submit($("#profile-save"), $("#profile-error"), async () => {
    adoptUser(await api(ME, { method: "PATCH", body: { name, phone } }));
    renderProfile();
    toast("Datos guardados");
  });
}

// ---------- correo ----------

function renderEmail() {
  $("#email").textContent = currentUser.email;
  $("#email-current").textContent = currentUser.email;
  const pending = currentUser.pending_email;
  $("#email-pending").hidden = !pending;
  $("#email-pending-text").textContent = pending ? `Pendiente de verificar: ${maskEmail(pending)}` : "";
}

function openEmailRequest() {
  const email = field({ label: "Correo nuevo", type: "email", autocomplete: "email", placeholder: "tu@correo.com" });
  const password = passwordField("Contraseña actual", "current-password");
  const error = errorLine();
  const send = el("button", { class: "btn btn-primary", type: "button" }, "Enviar código");
  const cancel = el("button", { class: "btn btn-ghost", type: "button" }, "Cancelar");
  const dialog = openModal({
    title: "Cambiar correo",
    content: [el("p", { class: "muted small" }, "Te enviaremos un código de 6 dígitos al correo nuevo. Hasta que lo confirmes, sigues entrando con el actual."),
      email.node, password.node, error, dialogActions(cancel, send)],
  });
  cancel.addEventListener("click", dialog.close);
  send.addEventListener("click", () => requestEmailChange(email.input, password.input, { send, error, dialog }));
}

async function requestEmailChange(emailInput, passwordInput, { send, error, dialog }) {
  const newEmail = emailInput.value.trim().toLowerCase();
  const problem = emailError(newEmail, currentUser.email) || (passwordInput.value ? "" : "Escribe tu contraseña actual.");
  error.textContent = problem;
  if (problem) return;
  await submit(send, error, async () => {
    const { message } = await api(`${ME}/email`, { method: "POST", body: { new_email: newEmail, current_password: passwordInput.value } });
    currentUser = { ...currentUser, pending_email: newEmail };
    renderEmail();
    dialog.close();
    openCodeDialog(message);
  });
}

// Desactiva "Reenviar código" durante la espera y avisa (aria-live) cuando se puede volver a pedir.
function startCountdown(button, live, seconds) {
  let left = seconds;
  const tick = () => {
    const waiting = left > 0;
    button.disabled = waiting;
    button.textContent = waiting ? `Reenviar en ${formatCountdown(left)}` : "Reenviar código";
    live.textContent = !waiting && seconds > 0 ? "Ya puedes pedir otro código." : "";
    left -= 1;
    if (!waiting) clearInterval(timer);
  };
  const timer = setInterval(tick, 1000);
  tick();
  return () => clearInterval(timer);
}

function openCodeDialog(message = "") {
  const code = field({ label: "Código de 6 dígitos", inputmode: "numeric", autocomplete: "one-time-code", maxlength: 6, placeholder: "123456" });
  const error = errorLine();
  const live = el("p", { class: "small muted", "aria-live": "polite" });
  const confirm = el("button", { class: "btn btn-primary", type: "button" }, "Confirmar");
  const resend = el("button", { class: "btn btn-secondary", type: "button" }, "Reenviar código");
  const cancel = el("button", { class: "btn btn-ghost", type: "button" }, "Cancelar cambio");
  const intro = message || `Escribe el código que enviamos a ${maskEmail(currentUser.pending_email)}.`;
  const dialog = openModal({
    title: "Escribe el código",
    content: [el("p", { class: "muted small" }, intro), code.node, error, live, dialogActions(cancel, resend, confirm)],
  });
  let stopCountdown = startCountdown(resend, live, message ? resendWait() : 0);
  dialog.overlay.addEventListener("closed", () => stopCountdown());
  confirm.addEventListener("click", () => verifyCode(code.input, { confirm, error, dialog }));
  resend.addEventListener("click", async () => {
    stopCountdown = await resendCode(resend, live, error) || stopCountdown;
  });
  cancel.addEventListener("click", () => cancelEmailChange(cancel, error, dialog));
}

async function verifyCode(codeInput, { confirm, error, dialog }) {
  const problem = codeError(codeInput.value);
  error.textContent = problem;
  if (problem) return;
  await submit(confirm, error, async () => {
    const tokenOut = await api(`${ME}/email/verify`, { method: "POST", body: { code: codeInput.value.trim(), remember: session.remembered() } });
    session.replace(tokenOut);
    adoptUser(tokenOut.user);
    dialog.close();
    toast("Correo actualizado. Cerramos tus otras sesiones.");
  });
}

// Devuelve la función que detiene la nueva cuenta atrás (o null si no se reenvió).
async function resendCode(button, live, error) {
  error.textContent = "";
  try {
    const { message } = await api(`${ME}/email/resend`, { method: "POST" });
    toast(message);
    return startCountdown(button, live, resendWait());
  } catch (problem) {
    error.textContent = problem.message;
    return problem.status === 429 ? startCountdown(button, live, resendWait(problem.retryAfter)) : null;
  }
}

async function cancelEmailChange(button, error, dialog) {
  await submit(button, error, async () => {
    const { message } = await api(`${ME}/email/pending`, { method: "DELETE" });
    currentUser = { ...currentUser, pending_email: null };
    renderEmail();
    dialog.close();
    toast(message);
  });
}

// ---------- contraseña ----------

function openPasswordDialog() {
  const current = passwordField("Contraseña actual", "current-password");
  const next = passwordField("Contraseña nueva", "new-password");
  const repeat = passwordField("Confirmar contraseña", "new-password");
  const error = errorLine();
  const save = el("button", { class: "btn btn-primary", type: "button" }, "Cambiar contraseña");
  const cancel = el("button", { class: "btn btn-ghost", type: "button" }, "Cancelar");
  const dialog = openModal({
    title: "Cambiar contraseña",
    content: [el("p", { class: "hint" }, "Mínimo 8 caracteres, con letras y números. Al cambiarla cerramos tus otras sesiones."),
      current.node, next.node, repeat.node, error, dialogActions(cancel, save)],
  });
  cancel.addEventListener("click", dialog.close);
  save.addEventListener("click", () => changePassword({ current, next, repeat }, { save, error, dialog }));
}

async function changePassword({ current, next, repeat }, { save, error, dialog }) {
  const values = { current: current.input.value, next: next.input.value, confirm: repeat.input.value };
  const problem = passwordChangeError(values);
  error.textContent = problem;
  if (problem) return;
  await submit(save, error, async () => {
    const tokenOut = await api(`${ME}/password`, { method: "POST",
      body: { current_password: values.current, new_password: values.next, remember: session.remembered() } });
    session.replace(tokenOut);
    dialog.close();
    toast("Contraseña actualizada. Cerramos tus otras sesiones.");
  });
}

// ---------- privacidad ----------

// Descarga el JSON sin guardarlo en el navegador: Blob temporal y enlace que se libera enseguida.
async function downloadMyData() {
  await withBusy($("#export"), async () => {
    try {
      const data = await api(`${ME}/export`);
      const url = URL.createObjectURL(new Blob([JSON.stringify(data, null, 2)], { type: "application/json" }));
      const link = el("a", { href: url, download: "refugio-mis-datos.json", hidden: true });
      document.body.append(link);
      link.click();
      link.remove();
      URL.revokeObjectURL(url);
      toast("Descargamos tus datos en refugio-mis-datos.json");
    } catch (error) {
      toast(error.message, true);
    }
  });
}

export function mountAccount(user) {
  currentUser = user;
  renderProfile();
  renderEmail();
  $("#profile-form").addEventListener("submit", saveProfile);
  $("#change-email").addEventListener("click", openEmailRequest);
  $("#pending-code").addEventListener("click", () => openCodeDialog());
  $("#pending-cancel").addEventListener("click", () => cancelEmailChange($("#pending-cancel"), $("#email-error"), { close() {} }));
  $("#change-password").addEventListener("click", openPasswordDialog);
  $("#export").addEventListener("click", downloadMyData);
}
