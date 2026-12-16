// Tarjeta de ejercicio reutilizable (Inicio, Ejercicios y Mi espacio).
import { api, CATEGORY, EXERCISE_ICON, FORMAT, session } from "./api.js";
import { playExercise } from "./player.js";
import { el, icon, toast } from "./ui.js";

async function toggleFavorite(exercise, button) {
  if (!session.isLoggedIn()) {
    toast("Inicia sesión para guardar tus favoritos.");
    return;
  }
  const method = exercise.is_favorite ? "DELETE" : "POST";
  try {
    const { message } = await api(`/favorites/${exercise.id}`, { method });
    exercise.is_favorite = !exercise.is_favorite;
    button.classList.toggle("on", exercise.is_favorite);
    button.setAttribute("aria-pressed", String(exercise.is_favorite));
    toast(message);
  } catch (error) {
    toast(error.message, true);
  }
}

export function exerciseCard(exercise) {
  const category = CATEGORY[exercise.category];
  const favorite = el("button", {
    class: `fav-btn${exercise.is_favorite ? " on" : ""}`,
    type: "button",
    "aria-label": `Marcar ${exercise.title} como favorito`,
    "aria-pressed": String(exercise.is_favorite),
  }, "♥");
  favorite.addEventListener("click", () => toggleFavorite(exercise, favorite));

  return el("article", { class: "card ex-card" },
    el("div", { class: "ex-top" },
      el("span", { class: `ex-icon bg-${exercise.category}` }, icon(EXERCISE_ICON[exercise.title] || category.icon, 22)),
      el("span", { class: "ex-format" }, FORMAT[exercise.format], favorite)),
    el("div", { class: "ex-body" },
      el("h3", { class: "ex-title" }, exercise.title),
      el("p", { class: "ex-desc" }, exercise.description)),
    el("div", { class: "ex-meta" },
      el("span", { class: `tag tag-${exercise.category}` }, category.label),
      el("span", { "aria-hidden": "true" }, "·"),
      el("span", {}, `${exercise.duration_min} min`)),
    el("button", { class: "btn btn-secondary btn-sm btn-block", type: "button", onclick: () => playExercise(exercise) },
      "Comenzar", icon("arrow-right-teal", 14)));
}
