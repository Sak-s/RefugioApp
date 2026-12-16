// Pruebas de la elección de guías visuales (web/js/guides.js) con los pasos reales del catálogo.
// Ejecutar desde la raíz del proyecto: node --test "web/tests/*.test.mjs"
import assert from "node:assert/strict";
import { existsSync } from "node:fs";
import { test } from "node:test";
import { guideFor } from "../js/guides.js";

function guidesOf(steps, category) {
  let previous = null;
  return steps.map((step) => {
    previous = guideFor(step, category, previous);
    return previous;
  });
}

test("Liberar Tensión: cuello, cuello (Repite), hombros y brazos", () => {
  const steps = ["Inclina la cabeza hacia la derecha 15 segundos.", "Repite hacia la izquierda.",
    "Gira los hombros hacia atrás cinco veces.", "Estira los brazos hacia arriba y suelta."];
  assert.deepEqual(guidesOf(steps, "movimiento"), ["cuello", "cuello", "hombros", "brazos"]);
});

test("Pausa en tu silla: respaldo de movimiento, torso, tobillos y respiración", () => {
  const steps = ["Siéntate con la espalda recta.", "Gira el torso suavemente a cada lado.",
    "Estira las piernas y mueve los tobillos.", "Termina con tres respiraciones profundas."];
  assert.deepEqual(guidesOf(steps, "movimiento"), ["brazos", "torso", "tobillos", "respiracion"]);
});

test("Recorrido por el cuerpo no se confunde con brazos ni cuello", () => {
  const steps = ["Acuéstate o siéntate cómodo.", "Lleva la atención a los pies.",
    "Sube despacio por piernas, abdomen, brazos y cabeza.", "Suelta la tensión que encuentres."];
  assert.deepEqual(guidesOf(steps, "calma"), ["recorrido", "recorrido", "recorrido", "recorrido"]);
});

test("Caminar con atención y Vuelve al presente", () => {
  assert.deepEqual(guidesOf(["Camina más despacio de lo normal.", "Siente el apoyo de cada pie."], "movimiento"),
    ["caminar", "caminar"]);
  assert.deepEqual(guidesOf(["Nombra 5 cosas que ves.", "Nombra 3 sonidos que escuchas."], "calma"),
    ["sentidos", "sentidos"]);
});

test("'Suelta los hombros' no muestra el giro de hombros", () => {
  assert.equal(guideFor("Siéntate cómodo y suelta los hombros.", "respiracion"), "respiracion");
});

test("Ejercicio creado por el admin sin palabras clave usa la categoría o la genérica", () => {
  assert.equal(guideFor("Haz una pausa.", "movimiento"), "brazos");
  assert.equal(guideFor("Haz una pausa.", "calma"), "respiracion");
  assert.equal(guideFor("Haz una pausa.", "categoria-nueva"), "respiracion");
  assert.equal(guideFor("Repite a tu ritmo.", "calma"), "respiracion");
});

test("cada guía tiene su versión animada y su versión fija", () => {
  for (const name of ["respiracion", "abdominal", "cuello", "hombros", "brazos", "torso", "tobillos", "caminar", "recorrido", "sentidos"]) {
    for (const file of [`${name}.svg`, `${name}-static.svg`]) {
      assert.ok(existsSync(new URL(`../img/guides/${file}`, import.meta.url)), file);
    }
  }
});

test("Respiración abdominal usa la guía abdominal y 4-7-8 la de respiración", () => {
  assert.equal(guideFor("Pon una mano en el pecho y otra en el abdomen.", "respiracion"), "abdominal");
  assert.equal(guideFor("Inhala por la nariz durante 4 segundos.", "respiracion"), "respiracion");
  assert.equal(guideFor("Sube despacio por piernas, abdomen, brazos y cabeza.", "calma"), "recorrido");
});
