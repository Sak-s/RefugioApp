// Entrada suave después de la transición de la hojita (transition.js deja la marca "refugio_entry").
// Es un script clásico pequeño en el <head> (no inline, por la CSP) para ocultar el contenido antes
// del primer pintado; la página lo revela con revealEntry() cuando sus datos principales están listos.
// Sin la marca no hace nada, así que la carga normal no cambia.
(function () {
  try {
    if (sessionStorage.getItem("refugio_entry") !== "1") return;
    var root = document.documentElement;
    root.classList.add("entering");
    setTimeout(function () { // Respaldo: si la página no lo revela, el contenido aparece igual.
      sessionStorage.removeItem("refugio_entry");
      root.classList.add("entered");
    }, 1500);
  } catch (error) {
    // Sin sessionStorage: carga normal.
  }
})();
