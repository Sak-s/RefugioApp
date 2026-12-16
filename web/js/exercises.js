// Pantalla de Ejercicios: destacado, búsqueda, filtros combinables y favoritos.
import { api, session } from "./api.js";
import { exerciseCard } from "./exercise-card.js";
import { mountLayout } from "./layout.js";
import { trialUsed } from "./anonymous.js";
import { playExercise } from "./player.js";
import { trialNotice } from "./trial-rules.js";
import { $, el, icon, toast } from "./ui.js";

const filters = { q: "", category: "", max_duration: "" };
let searchTimer;

function halo() {
  const layer = (name, size) => el("img", { src: `img/icons/${name}.svg`, width: size, height: size, alt: "", class: name });
  return el("div", { class: "halo", "aria-hidden": "true" },
    layer("halo-outer", 220), layer("halo-inner", 176), layer("halo-center", 128),
    el("span", { class: "halo-label" }, icon("wind-teal", 28), "Inhala"));
}

function renderFeatured(exercise) {
  if (!exercise) return;
  $("#featured").replaceChildren(
    el("div", { class: "feature-copy" },
      el("p", { class: "feature-kicker" }, icon("sparkles", 16), "Una pausa para empezar"),
      el("h2", { class: "feature-title" }, exercise.title),
      el("p", { class: "lead" }, exercise.description),
      el("div", { class: "feature-actions" },
        el("button", { class: "btn btn-dark", type: "button", onclick: () => playExercise(exercise) },
          "Comenzar ejercicio", icon("arrow-long-white", 18)),
        el("span", { class: "duration" }, icon("clock", 16), `${exercise.duration_min} min · Guía visual`))),
    halo());
}

// Indicador sutil para quien no tiene cuenta: la prueba gratis disponible o ya usada.
function renderTrialNote() {
  const note = $("#trial-note");
  if (session.isLoggedIn()) {
    note.hidden = true;
    return;
  }
  note.hidden = false;
  note.replaceChildren(icon("sparkles", 16), el("span", {}, trialNotice(trialUsed()), " ",
    el("a", { href: "registro.html" }, "Crear cuenta gratis")));
  note.classList.toggle("used", trialUsed());
}

async function fetchExercises() {
  if (filters.category === "favoritos") {
    const favorites = await api("/favorites");
    return favorites.filter((exercise) =>
      (!filters.max_duration || exercise.duration_min <= Number(filters.max_duration)) &&
      (!filters.q || exercise.title.toLowerCase().includes(filters.q.toLowerCase())));
  }
  return api("/exercises", { query: filters });
}

async function loadList() {
  try {
    const exercises = await fetchExercises();
    $("#count").textContent = `${exercises.length} ejercicio${exercises.length === 1 ? "" : "s"} para explorar`;
    $("#list").replaceChildren(...(exercises.length
      ? exercises.map(exerciseCard)
      : [el("p", { class: "muted" }, "No encontramos ejercicios con esos filtros. Prueba con otra palabra o quita algún filtro.")]));
  } catch (error) {
    toast(error.message, true);
  }
}

function bindFilters() {
  $("#q").addEventListener("input", (event) => {
    clearTimeout(searchTimer);
    filters.q = event.target.value.trim();
    searchTimer = setTimeout(loadList, 250);
  });
  $("#duration").addEventListener("change", (event) => {
    filters.max_duration = event.target.value;
    loadList();
  });
  document.querySelectorAll("[data-category]").forEach((chip) => {
    chip.addEventListener("click", () => {
      if (chip.dataset.category === "favoritos" && !session.isLoggedIn()) {
        toast("Inicia sesión para ver tus favoritos.");
        return;
      }
      document.querySelectorAll("[data-category]").forEach((node) => node.classList.toggle("active", node === chip));
      filters.category = chip.dataset.category;
      loadList();
    });
  });
}

async function init() {
  mountLayout();
  bindFilters();
  renderTrialNote();
  document.addEventListener("trialchange", renderTrialNote);
  try {
    const all = await api("/exercises");
    renderFeatured(all.find((exercise) => exercise.featured) || all[0]);
  } catch (error) {
    toast(error.message, true);
  }
  loadList();
}

init();
