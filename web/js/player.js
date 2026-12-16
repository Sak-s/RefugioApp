// Reproductor de ejercicios: guía de respiración animada, pasos con cuenta regresiva
// en segundos y paisaje sonoro generado en el navegador (sin descargar audio pesado).
import { api, CATEGORY, FORMAT, session } from "./api.js";
import { allowExercise } from "./anonymous.js";
import { exerciseGuide } from "./guides.js";
import { clarifyStep, formatClock, parsePattern, planDurations, secondsLabel } from "./steps.js";
import { el, openModal, toast } from "./ui.js";

const PHASE_SCALE = { inhala: 1, exhala: 0.6 };

function countdown(className) {
  const number = el("span", { class: "count-number" });
  const unit = el("span", { class: "count-unit" });
  const node = el("div", { class: `countdown ${className}`, "aria-hidden": "true" }, number, unit);
  const show = (seconds) => {
    number.textContent = seconds;
    unit.textContent = seconds === 1 ? "segundo" : "segundos";
  };
  return { node, show };
}

function breathingGuide(pattern, art) {
  const phases = parsePattern(pattern);
  const label = el("p", { class: "breath-phase", "aria-live": "polite" }, "Prepárate");
  const counter = countdown("breath-count");
  const circle = el("div", { class: "breath" }, counter.node);
  const state = { index: 0, left: 0 };
  const startPhase = () => {
    const phase = phases[state.index % phases.length];
    state.index += 1;
    state.left = phase.duration;
    label.textContent = `${phase.name} durante ${secondsLabel(phase.duration)}`;
    circle.style.transitionDuration = `${phase.duration}s`;
    if (phase.key in PHASE_SCALE) circle.style.transform = `scale(${PHASE_SCALE[phase.key]})`;
    art.setPhase(phase.key, phase.duration);
  };
  const tick = () => {
    if (state.left === 0) startPhase();
    counter.show(state.left);
    state.left -= 1;
  };
  const node = el("div", { class: "guide guide-breath" }, art.node, el("div", { class: "breath-wrap" }, circle, label));
  return { node, start: () => { tick(); const id = setInterval(tick, 1000); return () => clearInterval(id); } };
}

// sliced = true: el tiempo se reparte entre los pasos y cada uno tiene su cuenta regresiva.
// En los ejercicios de respiración el ritmo lo marca el círculo y los pasos son instrucciones fijas.
function stepsView(steps, sliced, art) {
  const texts = steps.map(clarifyStep);
  const counter = countdown("step-count");
  const position = el("p", { class: "eyebrow" });
  const text = el("p", { class: "step-now-text", "aria-live": "polite" });
  return {
    texts,
    sliced,
    art,
    guide: sliced ? el("div", { class: "guide" }, art.node) : null,
    counter,
    position,
    text,
    now: sliced ? el("section", { class: "step-now", "aria-label": "Paso actual" }, el("div", {}, position, text), counter.node) : null,
    list: el("ol", { class: `steps${sliced ? "" : " steps-static"}` }, texts.map((item) => el("li", {}, item))),
    progress: el("progress", { class: "progress", "aria-label": "Avance del ejercicio" }),
    total: el("p", { class: "timer small muted" }),
  };
}

function renderStep(view, state) {
  const { texts, list } = view;
  view.position.textContent = `Paso ${state.step + 1} de ${texts.length}`;
  if (view.text.textContent !== texts[state.step]) {
    view.text.textContent = texts[state.step];
    view.art.show(texts[state.step]);
  }
  view.counter.show(state.left);
  [...list.children].forEach((item, index) => {
    item.classList.toggle("current", index === state.step);
    item.classList.toggle("done", index < state.step);
  });
}

function renderProgress(view, state, totalSeconds) {
  if (view.sliced) renderStep(view, state);
  view.progress.max = totalSeconds;
  view.progress.value = state.elapsed;
  view.total.textContent = `Tiempo total restante: ${formatClock(totalSeconds - state.elapsed)}`;
}

function runSteps(view, exerciseSeconds, onDone) {
  const sliced = view.sliced && view.texts.length > 0;
  const durations = sliced ? planDurations(view.texts, exerciseSeconds) : [exerciseSeconds];
  const totalSeconds = durations.reduce((sum, value) => sum + value, 0);
  const last = durations.length - 1;
  const state = { step: 0, left: durations[0], elapsed: 0 };
  let interval;
  const tick = () => {
    renderProgress(view, state, totalSeconds);
    if (state.left === 0) {
      clearInterval(interval);
      onDone();
      return;
    }
    state.left -= 1;
    state.elapsed += 1;
    if (state.left === 0 && state.step < last) {
      state.step += 1;
      state.left = durations[state.step];
    }
  };
  interval = setInterval(tick, 1000);
  tick();
  return () => clearInterval(interval);
}

function startSoundscape() {
  const AudioContext = window.AudioContext || window.webkitAudioContext;
  if (!AudioContext) return () => {};
  const context = new AudioContext();
  const buffer = context.createBuffer(1, context.sampleRate * 2, context.sampleRate);
  const data = buffer.getChannelData(0);
  let last = 0;
  for (let i = 0; i < data.length; i += 1) { // Ruido marrón: suena como lluvia suave.
    last = (last + 0.02 * (Math.random() * 2 - 1)) / 1.02;
    data[i] = last * 3.5;
  }
  const source = context.createBufferSource();
  source.buffer = buffer;
  source.loop = true;
  const filter = context.createBiquadFilter();
  filter.type = "lowpass";
  filter.frequency.value = 900;
  const gain = context.createGain();
  gain.gain.value = 0.35;
  source.connect(filter).connect(gain).connect(context.destination);
  source.start();
  return () => context.close();
}

async function registerCompletion(exercise) {
  if (!session.isLoggedIn()) {
    toast("¡Bien hecho! Inicia sesión para guardar tu progreso.");
    return;
  }
  try {
    const { message } = await api(`/exercises/${exercise.id}/complete`, { method: "POST" });
    toast(message);
  } catch (error) {
    toast(error.message, true);
  }
}

function soundControl(exercise, stoppers) {
  if (exercise.format !== "audio") return null;
  const button = el("button", { class: "btn btn-secondary", type: "button" }, "🔈 Activar sonido de lluvia");
  button.addEventListener("click", () => {
    stoppers.push(startSoundscape());
    button.disabled = true;
    button.textContent = "🔊 Sonando…";
  });
  return button;
}

function openPlayer(exercise) {
  const stoppers = [];
  const art = exerciseGuide(exercise, clarifyStep(exercise.steps[0] || ""));
  const guide = exercise.breathing_pattern ? breathingGuide(exercise.breathing_pattern, art) : null;
  const view = stepsView(exercise.steps, !guide, art);
  art.show(view.texts[0] || "");
  const finish = el("button", { class: "btn btn-primary btn-block", type: "button" }, "Terminé el ejercicio");

  const { close, overlay, box } = openModal({
    title: exercise.title,
    className: "player",
    content: [
      el("p", { class: `tag tag-${exercise.category}` }, `${CATEGORY[exercise.category].label} · ${FORMAT[exercise.format]}`),
      el("p", { class: "muted" }, exercise.description),
      guide ? guide.node : view.guide,
      view.now, view.progress, view.total, view.list,
      soundControl(exercise, stoppers),
      el("p", { class: "small muted" }, "A tu ritmo, sin exigencias. Puedes detenerte cuando quieras."),
      finish,
    ],
  });

  box.querySelector(".modal-close").focus(); // Evita terminar el ejercicio con un Enter accidental.
  if (guide) stoppers.push(guide.start());
  stoppers.push(runSteps(view, exercise.duration_min * 60, () => toast("Tiempo cumplido 🌿")));
  finish.addEventListener("click", async () => {
    await registerCompletion(exercise);
    close();
  });
  overlay.addEventListener("closed", () => stoppers.forEach((stop) => stop()));
}

// Punto de entrada único: sin cuenta, el primer ejercicio que se abre es la prueba gratis
// (también el del botón principal de Inicio); el segundo muestra el aviso para crear cuenta.
export async function playExercise(exercise) {
  if (await allowExercise(exercise)) openPlayer(exercise);
}
