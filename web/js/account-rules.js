// Reglas de "Tu cuenta" en Mi espacio (sin DOM: se prueban con node).
// Son las mismas del servidor (backend/app/schemas.py), para avisar antes de enviar.

export const PASSWORD_RULE = /^(?=.*[A-Za-z])(?=.*\d).{8,72}$/;
export const EMAIL_RULE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const PHONE_RULE = /^\+\d{8,15}$/;
const CODE_RULE = /^\d{6}$/;
export const RESEND_SECONDS = 60;
export const SESSION_CLOSED_MESSAGE =
  "Tu sesión se cerró porque cambiaste tu contraseña o correo en otro dispositivo. Inicia sesión de nuevo.";

// Quita espacios y guiones: "+57 300-123 4567" -> "+573001234567".
export function normalizePhone(value) {
  return (value || "").replace(/[\s-]/g, "");
}

// Cada validación devuelve el mensaje de error o "" si el valor sirve.
export function nameError(name) {
  const length = (name || "").trim().length;
  return length >= 2 && length <= 80 ? "" : "El nombre debe tener entre 2 y 80 caracteres.";
}

export function phoneError(phone) {
  const cleaned = normalizePhone(phone);
  if (!cleaned || PHONE_RULE.test(cleaned)) return "";
  return "Escribe el teléfono con indicativo, por ejemplo +57 300 123 4567.";
}

export function emailError(email, currentEmail = "") {
  const cleaned = (email || "").trim().toLowerCase();
  if (!EMAIL_RULE.test(cleaned)) return "Escribe un correo válido, por ejemplo tu@correo.com.";
  if (cleaned === currentEmail.toLowerCase()) return "Ese ya es tu correo actual.";
  return "";
}

export function codeError(code) {
  return CODE_RULE.test((code || "").trim()) ? "" : "El código tiene 6 dígitos.";
}

export function passwordChangeError({ current, next, confirm }) {
  if (!current) return "Escribe tu contraseña actual.";
  if (!PASSWORD_RULE.test(next || "")) return "La contraseña nueva debe tener al menos 8 caracteres, con letras y números.";
  if (next !== confirm) return "Las contraseñas nuevas no coinciden.";
  if (next === current) return "La contraseña nueva debe ser distinta de la actual.";
  return "";
}

// "ana@correo.co" -> "a***@correo.co"
export function maskEmail(email) {
  const [local = "", domain = ""] = (email || "").split("@");
  return `${local.slice(0, 1)}***@${domain}`;
}

// 45 -> "0:45"
export function formatCountdown(seconds) {
  const safe = Math.max(0, Math.ceil(seconds));
  return `${Math.floor(safe / 60)}:${String(safe % 60).padStart(2, "0")}`;
}

// Segundos de espera para reenviar: la cabecera Retry-After de un 429 o el minuto por defecto.
export function resendWait(retryAfter) {
  const seconds = Number(retryAfter);
  return Number.isFinite(seconds) && seconds > 0 ? Math.ceil(seconds) : RESEND_SECONDS;
}
