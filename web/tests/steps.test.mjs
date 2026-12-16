// Pruebas de la lógica de tiempos de los ejercicios (web/js/steps.js).
// Ejecutar desde la raíz del proyecto: node --test "web/tests/*.test.mjs"
import assert from "node:assert/strict";
import { test } from "node:test";
import { clarifyStep, explicitDurations, parsePattern, planDurations, stepSeconds } from "../js/steps.js";

test("aclara la unidad y añade 'durante' (D-13)", () => {
  assert.equal(clarifyStep("Inclina la cabeza hacia la derecha 15 segundos."), "Inclina la cabeza hacia la derecha durante 15 segundos.");
  assert.equal(clarifyStep("Inhala por la nariz contando 4."), "Inhala por la nariz durante 4 segundos.");
  assert.equal(clarifyStep("Exhala 4"), "Exhala durante 4 segundos.");
  assert.equal(clarifyStep("Exhala durante 8 segundos."), "Exhala durante 8 segundos.");
  assert.equal(clarifyStep("Mantén la postura por 30 segundos."), "Mantén la postura por 30 segundos.");
  assert.equal(clarifyStep("Nombra 5 cosas que ves."), "Nombra 5 cosas que ves.");
});

test("lee la duración explícita en cifras o en palabras (D-13)", () => {
  assert.equal(stepSeconds("Inclina la cabeza hacia la derecha durante 15 segundos."), 15);
  assert.equal(stepSeconds("Camina durante 2 minutos."), 120);
  assert.equal(stepSeconds("Continúa cinco minutos."), 300);
  assert.equal(stepSeconds("Gira los hombros hacia atrás cinco veces."), null);
});

test("un paso con duración la usa y el resto se reparte (D-13)", () => {
  const steps = ["Inclina la cabeza hacia la derecha durante 15 segundos.", "Gira los hombros.", "Estira los brazos."];
  assert.deepEqual(planDurations(steps, 300), [15, 142, 142]);
});

test("'Repite hacia la izquierda' copia la duración del paso anterior (D-14)", () => {
  const steps = ["Inclina la cabeza hacia la derecha durante 15 segundos.", "Repite hacia la izquierda.",
    "Gira los hombros hacia atrás cinco veces.", "Estira los brazos hacia arriba y suelta."];
  assert.deepEqual(explicitDurations(steps), [15, 15, null, null]);
  assert.deepEqual(planDurations(steps, 300), [15, 15, 135, 135]);
});

test("'Repite cuatro ciclos' repite el ciclo anterior N − 1 veces (D-14)", () => {
  const steps = ["Inhala por la nariz durante 4 segundos.", "Sostén el aire durante 7 segundos.",
    "Exhala por la boca durante 8 segundos.", "Repite cuatro ciclos."];
  assert.deepEqual(explicitDurations(steps), [4, 7, 8, 57]); // (4 + 7 + 8) × 3
});

test("'Repite seis veces' tras inhalar 4 y exhalar 8 dura 5 ciclos más (D-14)", () => {
  const steps = ["Inhala durante 4 segundos.", "Exhala durante 8 segundos.", "Repite seis veces."];
  assert.deepEqual(explicitDurations(steps), [4, 8, 60]); // (4 + 8) × 5
});

test("'Repite a tu ritmo' no tiene duración y entra en el reparto (D-14)", () => {
  const steps = ["Siéntate cómodo y suelta los hombros.", "Inhala siguiendo el círculo que crece.",
    "Exhala mientras el círculo se encoge.", "Repite a tu ritmo, sin exigencias."];
  assert.deepEqual(explicitDurations(steps), [null, null, null, null]);
  assert.deepEqual(planDurations(steps, 180), [45, 45, 45, 45]);
});

test("un 'Repite N veces' sin ciclo con duración entra en el reparto (D-14)", () => {
  const steps = ["Gira los hombros hacia atrás.", "Repite tres veces."];
  assert.deepEqual(explicitDurations(steps), [null, null]);
});

test("el patrón de respiración da las fases que entiende la guía sincronizada", () => {
  assert.deepEqual(parsePattern("4-7-8").map((phase) => phase.key), ["inhala", "retener", "exhala"]);
  assert.deepEqual(parsePattern("4-6").map((phase) => `${phase.name} ${phase.duration}`), ["Inhala 4", "Exhala 6"]);
  assert.deepEqual(parsePattern("4-4-4-4").map((phase) => phase.key), ["inhala", "retener", "exhala", "pausa"]);
});
