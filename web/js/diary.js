// Diario de descarga: crear, buscar, filtrar y eliminar entradas propias.
// Las entradas no se editan. La fecha la pone el servidor (hoy): aquí solo se muestra.
import { api, apiPage, MOODS } from "./api.js";
import { guidePicture } from "./guides.js";
import { mountLayout, requireLogin, revealEntry } from "./layout.js";
import { $, confirmDialog, el, formatDate, formatLongDate, icon, toast, todayISO, withBusy } from "./ui.js";

const PAGE_SIZE = 5;
let selectedMood = 3;
let searchTimer;
let shown = 0;

function renderMoodPicker() {
  $("#entry-moods").replaceChildren(...MOODS.map((mood) => el("button", {
    class: `mood-option${mood.level === selectedMood ? " active" : ""}`,
    type: "button", "aria-pressed": String(mood.level === selectedMood),
    onclick: () => { selectedMood = mood.level; renderMoodPicker(); markDirty(); },
  }, mood.emoji, el("span", {}, mood.label))));
}

function markDirty() {
  $("#save-state").textContent = "Sin guardar";
}

function resetForm() {
  $("#entry-form").reset();
  $("#entry-date-text").textContent = `Hoy, ${formatLongDate(todayISO())}`;
  $("#chars").textContent = "0 caracteres";
  $("#entry-error").textContent = "";
  selectedMood = 3;
  renderMoodPicker();
}

function readForm() {
  return {
    title: $("#entry-title").value.trim(),
    mood: selectedMood,
    content: $("#entry-content").value.trim(),
  };
}

function validate(entry) {
  if (!entry.title) return "Ponle un título a tu entrada.";
  if (!entry.content) return "Escribe tu reflexión, aunque sea una frase.";
  return "";
}

async function saveEntry(event) {
  event.preventDefault();
  const entry = readForm();
  const problem = validate(entry);
  $("#entry-error").textContent = problem;
  if (problem) return;
  await withBusy($("#entry-save"), async () => {
    try {
      await api("/diary", { method: "POST", body: entry });
      toast("Entrada guardada 🌿");
      $("#save-state").textContent = "Guardado";
      resetForm();
      loadEntries();
    } catch (error) {
      $("#entry-error").textContent = error.message;
    }
  });
}

async function deleteEntry(entry) {
  const confirmed = await confirmDialog({
    title: "¿Eliminar esta entrada?",
    message: `"${entry.title}" se borrará de tu diario. Esta acción no se puede deshacer.`,
    confirmLabel: "Eliminar entrada",
    danger: true,
  });
  if (!confirmed) return;
  try {
    await api(`/diary/${entry.id}`, { method: "DELETE" });
    toast("Entrada eliminada");
    loadEntries();
  } catch (error) {
    toast(error.message, true);
  }
}

function entryCard(entry) {
  const mood = MOODS[entry.mood - 1];
  const card = el("article", { class: "entry" },
    el("header", {}, el("span", { class: "tiny" }, formatDate(entry.entry_date)),
      el("span", { class: `tag mood-${entry.mood}` }, `${mood.emoji} ${mood.label}`)),
    el("div", {}, el("h3", {}, entry.title), el("p", {}, entry.content)));
  const label = el("span", {}, "Leer entrada");
  const toggle = el("button", { class: "entry-toggle", type: "button", "aria-expanded": "false" }, label, icon("arrow-teal-long", 18));
  toggle.addEventListener("click", () => {
    const open = card.classList.toggle("open");
    label.textContent = open ? "Ver menos" : "Leer entrada";
    toggle.setAttribute("aria-expanded", String(open));
  });
  card.append(toggle, el("div", { class: "entry-actions" },
    el("button", { class: "btn btn-danger btn-sm", type: "button", onclick: () => deleteEntry(entry) }, "Eliminar")));
  return card;
}

function currentFilters() {
  return { q: $("#entry-q").value.trim(), mood: $("#filter-mood").value, month: $("#filter-month").value };
}

function hasFilters() {
  return Object.values(currentFilters()).some(Boolean);
}

// Sin ninguna entrada: ilustración e invitación a escribir la primera.
function emptyState() {
  return el("div", { class: "diary-empty" },
    guidePicture("respiracion", "diary-empty-art"),
    el("h3", {}, "Tu diario te espera"),
    el("p", { class: "small muted" }, "Escribe cómo te sientes hoy. Puede ser una sola frase, y solo tú podrás leerla."),
    el("button", { class: "btn btn-primary btn-sm", type: "button", onclick: () => $("#entry-title").focus() }, "Escribir mi primera entrada"));
}

function clearFilters() {
  $("#history-filters").querySelectorAll("input, select").forEach((field) => { field.value = ""; });
  loadEntries();
}

// Hay entradas, pero los filtros no encuentran ninguna.
function noResults() {
  return el("div", { class: "diary-no-results" },
    el("p", { class: "small muted" }, "No hay entradas con esos filtros. Prueba con otra palabra o quita algún filtro."),
    el("button", { class: "btn btn-ghost btn-sm", type: "button", onclick: clearFilters }, "Limpiar filtros"));
}

function showEntries(cards, append) {
  const isEmpty = !append && !cards.length && !hasFilters();
  $("#filter-toggle").hidden = isEmpty;
  $("#entry-summary").parentElement.hidden = isEmpty;
  if (append) $("#entries").append(...cards);
  else $("#entries").replaceChildren(...(cards.length ? cards : [hasFilters() ? noResults() : emptyState()]));
}

function renderSummary(total, hasMore) {
  const count = total ?? `${shown}${hasMore ? "+" : ""}`;
  $("#entry-count").textContent = count;
  const plural = total === 1 ? "" : "s";
  const found = hasFilters() ? ` encontrada${plural}` : "";
  $("#entry-summary").textContent = `Mostrando ${shown} de ${count} entrada${plural}${found}`;
}

// Carga la primera página (append = false) o la siguiente (append = true), de 5 en 5.
async function loadEntries(append = false) {
  try {
    const offset = append ? shown : 0;
    const { items, hasMore, total } = await apiPage("/diary", { query: currentFilters(), limit: PAGE_SIZE, offset });
    shown = offset + items.length;
    showEntries(items.map(entryCard), append);
    $("#entries-more").hidden = !hasMore;
    renderSummary(total, hasMore);
  } catch (error) {
    toast(error.message, true);
  }
}

function toggleFilters() {
  const panel = $("#history-filters");
  const open = panel.hidden;
  panel.hidden = !open;
  $("#filter-toggle").setAttribute("aria-expanded", String(open));
  if (open) {
    $("#entry-q").focus();
    return;
  }
  if (hasFilters()) clearFilters();
}

function bindEvents() {
  $("#entry-form").addEventListener("submit", saveEntry);
  $("#entry-form").addEventListener("input", markDirty);
  $("#entry-content").addEventListener("input", (event) => {
    $("#chars").textContent = `${event.target.value.length} caracteres`;
  });
  $("#entry-q").addEventListener("input", () => {
    clearTimeout(searchTimer);
    searchTimer = setTimeout(() => loadEntries(), 250);
  });
  $("#filter-mood").addEventListener("change", () => loadEntries());
  $("#filter-month").addEventListener("change", () => loadEntries());
  $("#filter-toggle").addEventListener("click", toggleFilters);
  $("#entries-more").addEventListener("click", () => loadEntries(true));
}

function init() {
  if (!requireLogin()) return;
  mountLayout({ waitForData: true });
  $("#filter-mood").append(...MOODS.map((mood) => el("option", { value: mood.level }, `${mood.emoji} ${mood.label}`)));
  resetForm();
  const draft = sessionStorage.getItem("refugio_draft");
  if (draft) {
    $("#entry-content").value = draft;
    $("#entry-title").value = "Descarga rápida";
    sessionStorage.removeItem("refugio_draft");
  }
  bindEvents();
  loadEntries().finally(revealEntry);
}

init();
