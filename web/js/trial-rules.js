// Reglas de la prueba gratis para personas sin cuenta (sin DOM ni almacenamiento: se prueban con node).
// Quien no tiene cuenta ve todo el catálogo y puede hacer un solo ejercicio, el que elija.

const UUID_V4 = /^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i;

export function isValidAnonId(value) {
  return typeof value === "string" && UUID_V4.test(value);
}

// Antes de abrir el reproductor: "play" (tiene cuenta), "request" (pedir la prueba al servidor)
// o "blocked" (ya la usó en este navegador).
export function trialDecision({ loggedIn, trialUsed }) {
  if (loggedIn) return "play";
  return trialUsed ? "blocked" : "request";
}

// Respuesta de POST /api/anonymous/trial: 201 abre el reproductor, 403 muestra el aviso y
// cualquier otra (429, sin conexión, 404...) es un error que no gasta la prueba.
export function trialOutcome(status) {
  if (status === 201) return "play";
  if (status === 403) return "blocked";
  return "error";
}

// Texto del indicador de Ejercicios para quien no tiene cuenta.
export function trialNotice(trialUsed) {
  return trialUsed
    ? "Ya usaste tu prueba. Crea una cuenta gratis para seguir practicando."
    : "Tienes 1 ejercicio de prueba gratis. Crea una cuenta para acceder a todos.";
}
