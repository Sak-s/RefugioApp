// Pruebas de las reglas de la prueba gratis sin cuenta (web/js/trial-rules.js).
// Ejecutar desde la raíz del proyecto: node --test "web/tests/*.test.mjs"
import assert from "node:assert/strict";
import { test } from "node:test";
import { isValidAnonId, trialDecision, trialNotice, trialOutcome } from "../js/trial-rules.js";

test("con cuenta siempre se puede iniciar el ejercicio", () => {
  assert.equal(trialDecision({ loggedIn: true, trialUsed: false }), "play");
  assert.equal(trialDecision({ loggedIn: true, trialUsed: true }), "play");
});

test("sin cuenta, el primer ejercicio pide la prueba y el segundo se bloquea", () => {
  assert.equal(trialDecision({ loggedIn: false, trialUsed: false }), "request");
  assert.equal(trialDecision({ loggedIn: false, trialUsed: true }), "blocked");
});

test("respuesta del servidor a la prueba", () => {
  assert.equal(trialOutcome(201), "play");
  assert.equal(trialOutcome(403), "blocked");
  assert.equal(trialOutcome(429), "error");
  assert.equal(trialOutcome(0), "error");
  assert.equal(trialOutcome(404), "error");
});

test("el identificador anónimo debe ser un UUID v4", () => {
  assert.ok(isValidAnonId("3f2b8c1e-9a4d-4b7e-8f21-0c6d5e4a3b21"));
  assert.ok(!isValidAnonId("3f2b8c1e-9a4d-1b7e-8f21-0c6d5e4a3b21"));
  assert.ok(!isValidAnonId("no-es-un-uuid"));
  assert.ok(!isValidAnonId(null));
});

test("indicador de Ejercicios antes y después de usar la prueba", () => {
  assert.match(trialNotice(false), /1 ejercicio de prueba gratis/);
  assert.match(trialNotice(true), /Ya usaste tu prueba/);
});
