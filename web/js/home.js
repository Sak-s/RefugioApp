// Pantalla de Inicio: estado de ánimo, recomendaciones, herramientas, diario rápido y botiquín.
import { api, MOODS, session } from "./api.js";
import { mountLayout, revealEntry } from "./layout.js";
import { playExercise } from "./player.js";
import { $, confirmDialog, el, icon, toast, withBusy } from "./ui.js";

// Icono y color de fondo de cada recurso del botiquín, según el diseño de Figma.
const KIT_ICONS = {
  chat: { name: "kit-heart", bg: "#e0f2fe" },
  drop: { name: "kit-droplet", bg: "#dcfce7" },
  cup: { name: "kit-coffee", bg: "#fef3c7" },
  shirt: { name: "kit-shirt", bg: "#fce7f3" },
  wind: { name: "kit-wind", bg: "#e0f2fe" },
};
let selectedMood = null;
let exercisesById = new Map();

function renderMoods() {
  const container = $("#moods");
  container.replaceChildren(...MOODS.map((mood) => el("button", {
    class: "mood-btn", type: "button", "aria-pressed": "false",
    onclick: (event) => selectMood(mood.level, event.currentTarget),
  }, el("span", { class: "mood-emoji", "aria-hidden": "true" }, mood.emoji), el("span", { class: "mood-label" }, mood.label))));
}

async function selectMood(level, button) {
  selectedMood = level;
  document.querySelectorAll(".mood-btn").forEach((node) => {
    node.classList.toggle("active", node === button);
    node.setAttribute("aria-pressed", String(node === button));
  });
  if (session.isLoggedIn()) {
    api("/moods", { method: "POST", body: { level } }).catch((error) => toast(error.message, true));
  }
  try {
    const recommendation = await api("/exercises/recommendations", { query: { mood: level } });
    renderRecommendation(recommendation);
  } catch (error) {
    toast(error.message, true);
  }
}

function renderRecommendation({ reason, exercises }) {
  const box = $("#reco");
  box.hidden = false;
  box.replaceChildren(
    el("p", { class: "small" }, el("strong", {}, "Te sugerimos: "), reason),
    el("div", { class: "reco-list" }, exercises.map((exercise) => el("div", { class: "reco-item" },
      el("span", {}, el("strong", {}, exercise.title), el("span", { class: "muted small" }, ` · ${exercise.duration_min} min`)),
      el("button", { class: "btn btn-secondary", type: "button", onclick: () => playExercise(exercise) }, "Comenzar")))),
  );
}

function startSuggested() {
  const fallback = [...exercisesById.values()].find((exercise) => exercise.breathing_pattern === "4-7-8");
  const firstRecommended = document.querySelector("#reco .reco-item button");
  if (selectedMood && firstRecommended) firstRecommended.click();
  else if (fallback) playExercise(fallback);
}

function bindTools() {
  document.querySelectorAll("[data-exercise]").forEach((button) => {
    button.addEventListener("click", () => {
      const exercise = [...exercisesById.values()].find((item) => item.title === button.dataset.exercise);
      if (exercise) playExercise(exercise);
    });
  });
}

async function quickDiary(event) {
  event.preventDefault();
  const text = $("#quick-text").value.trim();
  if (!text) return toast("Escribe algo primero. No tiene que ser perfecto.", true);
  if (!session.isLoggedIn()) {
    sessionStorage.setItem("refugio_draft", text);
    window.location.href = "login.html?next=diario.html";
    return;
  }
  await withBusy($("#quick-save"), async () => {
    try {
      await api("/diary", { method: "POST", body: { title: "Descarga rápida", mood: selectedMood || 3, content: text } });
      $("#quick-text").value = "";
      toast("Guardado en tu diario 🌿");
    } catch (error) {
      toast(error.message, true);
    }
  });
}

// "Borrar sin guardar": pide confirmación solo si hay texto y lo desvanece como si se quemara.
async function clearQuickDiary() {
  const box = $("#quick-text");
  if (!box.value.trim()) {
    box.focus();
    return;
  }
  const confirmed = await confirmDialog({
    title: "¿Borrar sin guardar?",
    message: "Lo que escribiste se borrará y no quedará guardado en ningún lado. Es una forma de soltarlo.",
    confirmLabel: "Borrar sin guardar",
  });
  if (!confirmed) return;
  await burnAway(box);
  box.value = "";
  box.focus();
  toast("Lo soltaste. No se guardó nada.");
}

function burnAway(box) {
  if (window.matchMedia("(prefers-reduced-motion: reduce)").matches) return Promise.resolve();
  box.classList.add("burning");
  return new Promise((resolve) => setTimeout(() => {
    box.classList.remove("burning");
    resolve();
  }, 900));
}

// Sin sesión, guardar lleva a iniciar sesión y conserva lo escrito.
function describeSaving() {
  if (session.isLoggedIn()) return;
  $("#quick-note").textContent = "Para guardar necesitas una cuenta gratis. Te llevamos a iniciar sesión y conservamos lo que escribiste.";
}

async function loadKit() {
  const items = await api("/resources");
  $("#kit").replaceChildren(...items.map((item) => {
    const kitIcon = KIT_ICONS[item.icon] || KIT_ICONS.chat;
    return el("div", { class: "kit-item" },
      el("span", { class: "kit-icon", style: `background:${kitIcon.bg}` }, icon(kitIcon.name, 20)),
      el("div", {}, el("strong", {}, item.title), el("p", {}, item.description)));
  }));
}

async function init() {
  mountLayout({ waitForData: true });
  renderMoods();
  const user = session.user();
  if (user) $("#greeting").textContent = `Hola, ${user.name.split(" ")[0]}. ¿Cómo se siente tu mente hoy?`;
  $("#start-breathing").addEventListener("click", startSuggested);
  $("#quick-form").addEventListener("submit", quickDiary);
  $("#quick-clear").addEventListener("click", clearQuickDiary);
  describeSaving();
  try {
    const exercises = await api("/exercises");
    exercisesById = new Map(exercises.map((exercise) => [exercise.id, exercise]));
    bindTools();
    await loadKit();
  } catch (error) {
    toast(error.message, true);
  }
  revealEntry();
}

init();
