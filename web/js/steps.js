// Lógica pura de tiempos de los ejercicios (sin DOM): patrones de respiración,
// textos de los pasos y duración de cada paso. La usa el reproductor y la prueban
// las pruebas de web/tests (node --test "web/tests/*.test.mjs").

// name: texto para la persona; key: fase que entiende la guía visual sincronizada (data-phase).
const PHASES = {
  inhala: "Inhala", retener: "Sostén el aire", exhala: "Exhala", pausa: "Sostén el aire",
};
const PHASE_KEYS = {
  2: ["inhala", "exhala"],
  3: ["inhala", "retener", "exhala"],
  4: ["inhala", "retener", "exhala", "pausa"],
};

export function parsePattern(pattern) {
  const seconds = pattern.split("-").map(Number);
  const keys = PHASE_KEYS[seconds.length] || PHASE_KEYS[2];
  return seconds.map((duration, index) => ({ key: keys[index], name: PHASES[keys[index]], duration }));
}

export function secondsLabel(seconds) {
  return `${seconds} ${seconds === 1 ? "segundo" : "segundos"}`;
}

// Los pasos pueden decir "contando 4", "Exhala 4" o "hacia la derecha 15 segundos":
// se aclara que la unidad son segundos y que es una duración ("durante 15 segundos").
export function clarifyStep(text) {
  return text
    .replace(/\bcontando (\d+)/gi, (_, count) => `durante ${secondsLabel(Number(count))}`)
    .replace(/^(Inhala|Exhala|Sostén(?: el aire)?) (\d+)\.?$/i, (_, verb, count) => `${verb} durante ${secondsLabel(Number(count))}.`)
    .replace(/(?<!\b(?:durante|por|cada|de|unos|los) )\b(\d+) (segundos?|minutos?)\b/gi, "durante $1 $2");
}

const UNIT_SECONDS = { segundo: 1, segundos: 1, minuto: 60, minutos: 60 };
const NUMBER_WORDS = { un: 1, uno: 1, dos: 2, tres: 3, cuatro: 4, cinco: 5, seis: 6, siete: 7, ocho: 8, nueve: 9, diez: 10, quince: 15, veinte: 20, treinta: 30 };
const NUMBER = `(\\d+|${Object.keys(NUMBER_WORDS).join("|")})`;
const DURATION = new RegExp(`\\b${NUMBER} (segundos?|minutos?)\\b`, "i");
const REPEAT = /^repite\b/i;
const REPEAT_COUNT = new RegExp(`\\b${NUMBER} (veces|ciclos?|vueltas?)\\b`, "i");
const SIDE = /\b(hacia|lado|izquierda|derecha|otro|otra)\b/i;

function toNumber(value) {
  return NUMBER_WORDS[value.toLowerCase()] ?? Number(value);
}

// Duración explícita del paso en segundos ("durante 15 segundos", "cinco minutos"); null si no la trae.
// Las repeticiones ("cinco veces") no son una duración: esos pasos se reparten el tiempo restante.
export function stepSeconds(text) {
  const match = text.match(DURATION);
  return match ? toNumber(match[1]) * UNIT_SECONDS[match[2].toLowerCase()] : null;
}

export function formatClock(seconds) {
  return `${Math.floor(seconds / 60)}:${String(seconds % 60).padStart(2, "0")}`;
}

// Suma de los pasos con duración inmediatamente anteriores: el "ciclo" que se repite.
function cycleSeconds(fixed, index) {
  let sum = 0;
  for (let i = index - 1; i >= 0 && fixed[i] !== null; i -= 1) sum += fixed[i];
  return sum;
}

// Pasos "Repite…" sin duración propia:
// - "Repite cuatro ciclos" / "Repite seis veces": el ciclo anterior se repite N − 1 veces más.
// - "Repite hacia la izquierda" (lado o dirección): dura lo mismo que el paso anterior.
// - "Repite a tu ritmo": sin duración, entra en el reparto.
function repeatSeconds(text, fixed, index) {
  const count = text.match(REPEAT_COUNT);
  if (count) return cycleSeconds(fixed, index) * (toNumber(count[1]) - 1) || null;
  return SIDE.test(text) && index > 0 ? fixed[index - 1] : null;
}

export function explicitDurations(texts) {
  const fixed = [];
  texts.forEach((text, index) => {
    const own = stepSeconds(text);
    fixed.push(own ?? (REPEAT.test(text) ? repeatSeconds(text, fixed, index) : null));
  });
  return fixed;
}

const MIN_STEP_SECONDS = 10;

// Los pasos con duración explícita (o deducida de un "Repite") la usan; el resto se reparte el tiempo que queda.
export function planDurations(texts, totalSeconds) {
  const fixed = explicitDurations(texts);
  const freeCount = fixed.filter((value) => value === null).length;
  const used = fixed.reduce((sum, value) => sum + (value || 0), 0);
  const share = freeCount ? Math.max(MIN_STEP_SECONDS, Math.floor((totalSeconds - used) / freeCount)) : 0;
  return fixed.map((value) => value ?? share);
}
