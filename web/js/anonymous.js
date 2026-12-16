// Personas sin cuenta: identificador aleatorio en el navegador, registro anónimo de visitas
// y la prueba de un ejercicio. Las reglas puras están en trial-rules.js.
import { api, session } from "./api.js";
import { isValidAnonId, trialDecision, trialOutcome } from "./trial-rules.js";
import { el, openModal, toast } from "./ui.js";

const ID_KEY = "refugio_anon_id";
const USED_KEY = "refugio_trial_used";
const VISIT_KEY = "refugio_visit_sent";

export function trialUsed() {
  return localStorage.getItem(USED_KEY) === "1";
}

function setTrialUsed(used) {
  if (used) localStorage.setItem(USED_KEY, "1");
  else localStorage.removeItem(USED_KEY);
  document.dispatchEvent(new CustomEvent("trialchange"));
}

// Solo existe si no hay sesión. Es un UUID aleatorio: no identifica a la persona.
export function anonId() {
  if (session.isLoggedIn()) return null;
  let id = localStorage.getItem(ID_KEY);
  if (!isValidAnonId(id)) {
    id = crypto.randomUUID();
    localStorage.setItem(ID_KEY, id);
  }
  return id;
}

export function storedAnonId() {
  const id = localStorage.getItem(ID_KEY);
  return isValidAnonId(id) ? id : null;
}

// Después de crear la cuenta ya no se necesita.
export function forgetAnonymous() {
  [ID_KEY, USED_KEY].forEach((key) => localStorage.removeItem(key));
}

// Una visita por sesión del navegador. Si falla, la página sigue funcionando igual.
export async function registerVisit() {
  const id = anonId();
  if (!id || sessionStorage.getItem(VISIT_KEY)) return;
  try {
    const { trial_available: available } = await api("/anonymous/visit", { method: "POST", body: { anon_id: id } });
    sessionStorage.setItem(VISIT_KEY, "1");
    setTrialUsed(!available);
  } catch {
    // Contar visitas no debe interrumpir a la persona.
  }
}

export function showTrialUsed() {
  openModal({
    title: "Ya usaste tu ejercicio de prueba",
    className: "modal-trial",
    content: [
      el("p", { class: "muted" }, "Crea una cuenta gratis para guardar tu progreso y seguir practicando. Te esperamos."),
      el("div", { class: "modal-actions" },
        el("a", { class: "btn btn-ghost", href: `login.html?next=${encodeURIComponent(currentPage())}` }, "Ya tengo cuenta"),
        el("a", { class: "btn btn-primary", href: "registro.html" }, "Crear cuenta")),
    ],
  });
}

function currentPage() {
  return window.location.pathname.split("/").pop() || "index.html";
}

async function requestTrial(exercise) {
  try {
    await api("/anonymous/trial", { method: "POST", body: { anon_id: anonId(), exercise_id: exercise.id } });
    return { outcome: trialOutcome(201) };
  } catch (error) {
    return { outcome: trialOutcome(error.status), message: error.message };
  }
}

// true si se puede abrir el reproductor. Sin cuenta, el primer ejercicio que se abra es la prueba.
export async function allowExercise(exercise) {
  const decision = trialDecision({ loggedIn: session.isLoggedIn(), trialUsed: trialUsed() });
  if (decision === "play") return true;
  if (decision === "blocked") {
    showTrialUsed();
    return false;
  }
  const result = await requestTrial(exercise);
  if (result.outcome === "play") {
    setTrialUsed(true);
    return true;
  }
  if (result.outcome === "blocked") {
    setTrialUsed(true);
    showTrialUsed();
  } else {
    toast(result.message, true);
  }
  return false;
}
