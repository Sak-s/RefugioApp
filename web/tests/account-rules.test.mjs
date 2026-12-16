// Pruebas de las reglas de "Tu cuenta" en Mi espacio (web/js/account-rules.js).
// Ejecutar desde la raíz del proyecto: node --test "web/tests/*.test.mjs"
import assert from "node:assert/strict";
import { test } from "node:test";
import {
  codeError, emailError, formatCountdown, maskEmail, nameError, normalizePhone, passwordChangeError,
  phoneError, resendWait,
} from "../js/account-rules.js";

test("el nombre debe tener entre 2 y 80 caracteres sin contar espacios de los extremos", () => {
  assert.equal(nameError("Ana"), "");
  assert.equal(nameError("  A  "), "El nombre debe tener entre 2 y 80 caracteres.");
  assert.equal(nameError("x".repeat(80)), "");
  assert.notEqual(nameError("x".repeat(81)), "");
  assert.notEqual(nameError(""), "");
});

test("el teléfono va en E.164; se quitan espacios y guiones y vacío lo borra", () => {
  assert.equal(normalizePhone("+57 300-123 4567"), "+573001234567");
  assert.equal(phoneError("+57 300 123 4567"), "");
  assert.equal(phoneError(""), "");
  assert.equal(phoneError("+12345678"), "");
  assert.notEqual(phoneError("3001234567"), "", "sin + no es E.164");
  assert.notEqual(phoneError("+1234567"), "", "7 dígitos es muy corto");
  assert.notEqual(phoneError("+1234567890123456"), "", "16 dígitos es muy largo");
  assert.notEqual(phoneError("+57 300 abc"), "");
});

test("el correo nuevo debe ser válido y distinto del actual", () => {
  assert.equal(emailError("nueva@correo.co", "ana@correo.co"), "");
  assert.equal(emailError("ANA@correo.co", "ana@correo.co"), "Ese ya es tu correo actual.");
  assert.notEqual(emailError("sin-arroba", "ana@correo.co"), "");
  assert.notEqual(emailError("", "ana@correo.co"), "");
});

test("el código tiene exactamente 6 dígitos", () => {
  assert.equal(codeError("012345"), "");
  assert.equal(codeError(" 123456 "), "");
  assert.notEqual(codeError("12345"), "");
  assert.notEqual(codeError("1234567"), "");
  assert.notEqual(codeError("12a456"), "");
});

test("la contraseña nueva sigue la regla del registro, coincide y es distinta", () => {
  const ok = { current: "clave1234", next: "nueva5678", confirm: "nueva5678" };
  assert.equal(passwordChangeError(ok), "");
  assert.equal(passwordChangeError({ ...ok, current: "" }), "Escribe tu contraseña actual.");
  assert.match(passwordChangeError({ ...ok, next: "corta1", confirm: "corta1" }), /8 caracteres/);
  assert.match(passwordChangeError({ ...ok, next: "solotexto", confirm: "solotexto" }), /letras y números/);
  assert.equal(passwordChangeError({ ...ok, confirm: "otra5678" }), "Las contraseñas nuevas no coinciden.");
  assert.equal(passwordChangeError({ current: "clave1234", next: "clave1234", confirm: "clave1234" }),
    "La contraseña nueva debe ser distinta de la actual.");
});

test("el correo pendiente se muestra enmascarado", () => {
  assert.equal(maskEmail("nueva@correo.co"), "n***@correo.co");
});

test("la cuenta atrás del reenvío se muestra en minutos y segundos", () => {
  assert.equal(formatCountdown(60), "1:00");
  assert.equal(formatCountdown(45), "0:45");
  assert.equal(formatCountdown(0.2), "0:01");
  assert.equal(formatCountdown(-3), "0:00");
});

test("el tiempo de espera del reenvío usa Retry-After si viene, o 60 segundos", () => {
  assert.equal(resendWait("37"), 37);
  assert.equal(resendWait(null), 60);
  assert.equal(resendWait("abc"), 60);
  assert.equal(resendWait("0"), 60);
});
