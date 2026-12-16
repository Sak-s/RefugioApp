// Mi espacio: evolución del ánimo, favoritos y gestión de la cuenta.
import { mountAccount } from "./account.js";
import { api, MOODS, session } from "./api.js";
import { exerciseCard } from "./exercise-card.js";
import { mountLayout, requireLogin } from "./layout.js";
import { $, confirmDialog, el, toast } from "./ui.js";

function renderChart(moods) {
  const chronological = [...moods].reverse();
  $("#mood-chart").replaceChildren(...chronological.map((mood) => el("div", {
    style: `height:${mood.level * 20}%`,
    title: `${MOODS[mood.level - 1].label} · ${new Date(mood.created_at).toLocaleDateString("es-CO")}`,
  })));
  if (!moods.length) {
    $("#mood-summary").textContent = "Aún no hay registros. Elige cómo te sientes en la pantalla de Inicio.";
    return;
  }
  const average = moods.reduce((sum, mood) => sum + mood.level, 0) / moods.length;
  const noun = moods.length === 1 ? "registro" : "registros";
  $("#mood-summary").textContent = `${moods.length} ${noun} · promedio ${average.toFixed(1)} (${MOODS[Math.round(average) - 1].label})`;
}

async function deleteAccount() {
  const confirmed = await confirmDialog({
    title: "¿Eliminar tu cuenta?",
    message: "Se borrarán para siempre tu diario, tus registros de ánimo y tus favoritos. Esta acción no se puede deshacer.",
    confirmLabel: "Eliminar mi cuenta",
    danger: true,
  });
  if (!confirmed) return;
  try {
    await api("/auth/me", { method: "DELETE" });
    session.clear();
    window.location.href = "index.html";
  } catch (error) {
    toast(error.message, true);
  }
}

async function init() {
  if (!requireLogin()) return;
  mountLayout();
  $("#logout").addEventListener("click", () => { session.clear(); window.location.href = "index.html"; });
  $("#delete").addEventListener("click", deleteAccount);
  try {
    const [user, moods, favorites] = await Promise.all([api("/auth/me"), api("/moods"), api("/favorites")]);
    $("#hello").textContent = `Hola, ${user.name}`;
    $("#admin-link").hidden = user.role !== "admin";
    mountAccount(user);
    renderChart(moods);
    $("#favorites").replaceChildren(...(favorites.length
      ? favorites.map(exerciseCard)
      : [el("p", { class: "muted" }, "Marca con ♥ los ejercicios que mejor te funcionan para tenerlos aquí.")]));
  } catch (error) {
    toast(error.message, true);
  }
}

init();
