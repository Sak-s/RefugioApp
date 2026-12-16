// Panel de administración web: indicadores agregados y CRUD de ejercicios (RF2).
import { api, CATEGORY, FORMAT, session } from "./api.js";
import { mountLayout, requireLogin } from "./layout.js";
import { $, confirmDialog, el, openModal, toast } from "./ui.js";

function statCard(label, value) {
  return el("div", { class: "card" }, el("div", { class: "stat" }, value), el("div", { class: "muted small" }, label));
}

async function loadStats() {
  const stats = await api("/admin/stats");
  const topMood = Object.entries(stats.mood_distribution).sort((a, b) => b[1] - a[1])[0];
  $("#stats").replaceChildren(
    statCard("Personas registradas", stats.total_users),
    statCard("Entradas de diario", stats.total_entries),
    statCard("Ejercicios completados", stats.total_completions),
    statCard("Registros de ánimo", stats.total_mood_logs),
    statCard("Ánimo más frecuente", topMood && topMood[1] ? topMood[0] : "—"),
    statCard("Ejercicio más usado", stats.top_exercises[0]?.title || "—"));
  $("#anon-stats").replaceChildren(...anonymousCards(stats));
}

// Personas sin cuenta: visitas, prueba gratis y cuántas crearon una cuenta después (tasas en %).
function anonymousCards(stats) {
  const percent = (value) => `${(value ?? 0).toLocaleString("es-CO", { maximumFractionDigits: 1 })} %`;
  return [
    statCard("Visitantes sin cuenta", stats.anonymous_visitors ?? 0),
    statCard("Usaron el ejercicio de prueba", stats.anonymous_trials ?? 0),
    statCard("Crearon cuenta después", stats.anonymous_converted ?? 0),
    statCard("Conversión de visitantes", percent(stats.anonymous_conversion_rate)),
    statCard("Conversión tras la prueba", percent(stats.anonymous_trial_conversion_rate)),
  ];
}

function selectField(id, label, options, value) {
  return el("div", { class: "field" }, el("label", { for: id }, label),
    el("select", { id, class: "input" }, Object.entries(options).map(([key, text]) =>
      el("option", { value: key, selected: key === value }, typeof text === "string" ? text : text.label))));
}

function inputField(id, label, value = "", attrs = {}) {
  return el("div", { class: "field" }, el("label", { for: id }, label), el("input", { id, class: "input", value, ...attrs }));
}

function exerciseForm(exercise = {}) {
  const error = el("p", { class: "error", role: "alert" });
  const save = el("button", { class: "btn btn-primary btn-block", type: "submit" }, "Guardar");
  const form = el("form", { novalidate: true },
    inputField("f-title", "Título", exercise.title, { maxlength: 80 }),
    el("div", { class: "field" }, el("label", { for: "f-desc" }, "Descripción"),
      el("textarea", { id: "f-desc", class: "input", maxlength: 300, style: "min-height:80px" }, exercise.description || "")),
    selectField("f-cat", "Categoría", CATEGORY, exercise.category),
    selectField("f-format", "Formato", FORMAT, exercise.format),
    inputField("f-dur", "Duración (minutos)", exercise.duration_min || 5, { type: "number", min: 1, max: 60 }),
    inputField("f-pattern", "Patrón de respiración (opcional, ej. 4-7-8)", exercise.breathing_pattern || ""),
    el("div", { class: "field" }, el("label", { for: "f-steps" }, "Pasos (uno por línea)"),
      el("textarea", { id: "f-steps", class: "input", style: "min-height:100px" }, (exercise.steps || []).join("\n"))),
    el("label", { class: "check" }, el("input", { type: "checkbox", id: "f-active", checked: exercise.active !== false }), "Publicado"),
    el("label", { class: "check" }, el("input", { type: "checkbox", id: "f-featured", checked: Boolean(exercise.featured) }), "Destacado"),
    error, save);
  const { close } = openModal({ title: exercise.id ? "Editar ejercicio" : "Nuevo ejercicio", content: [form] });
  form.addEventListener("submit", async (event) => {
    event.preventDefault();
    const body = {
      title: $("#f-title").value.trim(),
      description: $("#f-desc").value.trim(),
      category: $("#f-cat").value,
      format: $("#f-format").value,
      duration_min: Number($("#f-dur").value),
      breathing_pattern: $("#f-pattern").value.trim() || null,
      steps: $("#f-steps").value.split("\n").map((step) => step.trim()).filter(Boolean),
      active: $("#f-active").checked,
      featured: $("#f-featured").checked,
    };
    try {
      await api(exercise.id ? `/exercises/${exercise.id}` : "/exercises", { method: exercise.id ? "PUT" : "POST", body });
      toast("Ejercicio guardado");
      close();
      loadExercises();
    } catch (problem) {
      error.textContent = problem.message;
    }
  });
}

async function removeExercise(exercise) {
  const confirmed = await confirmDialog({
    title: "¿Eliminar este ejercicio?",
    message: `"${exercise.title}" dejará de estar disponible para todas las personas. Esta acción no se puede deshacer.`,
    confirmLabel: "Eliminar ejercicio",
    danger: true,
  });
  if (!confirmed) return;
  try {
    await api(`/exercises/${exercise.id}`, { method: "DELETE" });
    toast("Ejercicio eliminado");
    loadExercises();
  } catch (error) {
    toast(error.message, true);
  }
}

async function loadExercises() {
  const exercises = await api("/exercises", { query: { include_inactive: true } });
  $("#ex-rows").replaceChildren(...exercises.map((exercise) => el("tr", {},
    el("td", {}, exercise.title), el("td", {}, CATEGORY[exercise.category].label), el("td", {}, FORMAT[exercise.format]),
    el("td", {}, exercise.duration_min), el("td", {}, exercise.active ? "Publicado" : "Oculto"),
    el("td", {}, el("button", { class: "btn btn-ghost btn-sm", type: "button", onclick: () => exerciseForm(exercise) }, "Editar"), " ",
      el("button", { class: "btn btn-danger btn-sm", type: "button", onclick: () => removeExercise(exercise) }, "Eliminar")))));
}

async function init() {
  if (!requireLogin()) return;
  mountLayout();
  if (session.user()?.role !== "admin") {
    $("main").replaceChildren(el("h1", {}, "Acceso restringido"), el("p", { class: "muted" }, "Esta sección es solo para administradores."));
    return;
  }
  $("#new-ex").addEventListener("click", () => exerciseForm());
  try {
    await Promise.all([loadStats(), loadExercises()]);
  } catch (error) {
    toast(error.message, true);
  }
}

init();
