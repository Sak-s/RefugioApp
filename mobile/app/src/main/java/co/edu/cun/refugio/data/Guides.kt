package co.edu.cun.refugio.data

/*
 * Elección de la guía visual de cada paso (igual que web/js/guides.js).
 */

/** Las 10 guías visuales, en orden de prioridad: la primera cuyas palabras clave aparezcan gana. */
enum class Guide(val key: String, private val keywords: Regex) {
    RECORRIDO("recorrido", Regex("\\b(lleva la atencion|atencion a|sube despacio|recorrido|acuestate)")),
    CAMINAR("caminar", Regex("\\b(camina|pasos\\b|paseo|pies?\\b)")),
    SENTIDOS("sentidos", Regex("\\b(nombra|sentidos\\b|sonidos?\\b|olores\\b|sabor)")),
    TOBILLOS("tobillos", Regex("\\b(tobillos|piernas)\\b")),
    TORSO("torso", Regex("\\b(torso|tronco)\\b")),
    HOMBROS("hombros", Regex("\\b(gira|rueda|sube|eleva|mueve)(\\s+\\w+)?\\s+los\\s+hombros\\b")),
    BRAZOS("brazos", Regex("\\bbrazos\\b")),
    CUELLO("cuello", Regex("\\b(cuello|cabeza)\\b")),
    ABDOMINAL("abdominal", Regex("\\b(abdomen|abdominal|barriga|vientre)\\b")),
    RESPIRACION("respiracion", Regex("\\b(inhala|exhala|respira|aire\\b)"));

    fun matches(normalizedStep: String): Boolean = keywords.containsMatchIn(normalizedStep)
}

/** Guía por palabras clave del paso, o null si ninguna coincide. */
fun keywordGuide(step: String): Guide? {
    val text = normalizeText(step)
    return Guide.entries.firstOrNull { it.matches(text) }
}

/** Guía de respaldo según la categoría: Respiración y Calma → respiracion; Movimiento suave → brazos. */
fun categoryGuide(category: Category): Guide =
    if (category == Category.MOVIMIENTO) Guide.BRAZOS else Guide.RESPIRACION

/**
 * Guía de cada paso: por palabras clave; un "Repite…" sin palabras clave conserva la del paso anterior;
 * si no, la de la categoría del ejercicio.
 */
fun guidesFor(steps: List<String>, category: Category): List<Guide> {
    var previous: Guide? = null
    return steps.map { step ->
        val isRepeat = normalizeText(step.trim()).startsWith("repite")
        val guide = keywordGuide(step) ?: previous.takeIf { isRepeat } ?: categoryGuide(category)
        previous = guide
        guide
    }
}
