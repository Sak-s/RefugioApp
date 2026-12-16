package co.edu.cun.refugio.data

import java.text.Normalizer

/* Tiempos y textos de los pasos de un ejercicio, igual que web/js/steps.js. Funciones puras. */

/** Mínimo de segundos para un paso sin duración escrita. */
const val MIN_STEP_SECONDS = 10

private val NUMBER_WORDS = mapOf(
    "un" to 1, "uno" to 1, "una" to 1, "dos" to 2, "tres" to 3, "cuatro" to 4, "cinco" to 5,
    "seis" to 6, "siete" to 7, "ocho" to 8, "nueve" to 9, "diez" to 10, "quince" to 15,
    "veinte" to 20, "treinta" to 30, "cuarenta" to 40, "sesenta" to 60,
)
private val NUMBER = "(\\d+|${NUMBER_WORDS.keys.joinToString("|")})"
private val DURATION = Regex("\\b$NUMBER\\s+(segundos?|minutos?)\\b", RegexOption.IGNORE_CASE)
private val REPEAT_TIMES = Regex("^repite\\s+$NUMBER\\s+(veces|ciclos|vueltas)", RegexOption.IGNORE_CASE)
private val REPEAT_SIDE = Regex("^repite\\b.*\\b(izquierda|derecha|lado|hacia)\\b", RegexOption.IGNORE_CASE)
private val COUNTING = Regex("\\bcontando\\s+(\\d+)\\b", RegexOption.IGNORE_CASE)
private val BARE_BREATH = Regex(
    "^(.*\\b(?:inhala|exhala|sostén|retén|mantén)\\b[^\\d]*?)\\s(\\d+)(\\s*[.,;!]?)$",
    RegexOption.IGNORE_CASE,
)
private val MISSING_DURING = Regex(
    "(?<!\\bdurante|\\bpor|\\bcada|\\bde|\\bunos|\\blos)(\\s)$NUMBER(\\s+(?:segundos?|minutos?)\\b)",
    RegexOption.IGNORE_CASE,
)
private val SINGULAR = Regex("\\b(1|un|uno)\\s+(segundo|minuto)s\\b", RegexOption.IGNORE_CASE)

private fun numberValue(word: String): Int? = word.toIntOrNull() ?: NUMBER_WORDS[word.lowercase()]

/** Texto sin tildes y en minúsculas, para comparar palabras clave. */
fun normalizeText(text: String): String =
    Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")

/**
 * Aclara la unidad de un paso: "Exhala 4." → "Exhala durante 4 segundos.".
 * No duplica "durante" ni lo pone tras por, cada, de, unos o los.
 */
fun clarifyStep(step: String): String {
    var text = COUNTING.replace(step) { "durante ${it.groupValues[1]} segundos" }
    text = BARE_BREATH.replace(text) { "${it.groupValues[1]} durante ${it.groupValues[2]} segundos${it.groupValues[3]}" }
    text = MISSING_DURING.replace(text) { "${it.groupValues[1]}durante ${it.groupValues[2]}${it.groupValues[3]}" }
    return SINGULAR.replace(text) { "${it.groupValues[1]} ${it.groupValues[2]}" }
}

/** Duración escrita en el paso, en segundos ("15 segundos", "cinco minutos"), o null si no la trae. */
fun explicitSeconds(step: String): Int? {
    val match = DURATION.find(step) ?: return null
    val amount = numberValue(match.groupValues[1]) ?: return null
    return if (match.groupValues[2].lowercase().startsWith("minuto")) amount * 60 else amount
}

/** Duración de un paso "Repite…" según los pasos anteriores ya planeados, o null si entra en el reparto. */
private fun repeatSeconds(step: String, planned: List<Int?>): Int? {
    REPEAT_TIMES.find(step.trim())?.let { match ->
        val times = numberValue(match.groupValues[1]) ?: return null
        val cycle = planned.asReversed().takeWhile { it != null }.sumOf { it ?: 0 }
        return if (cycle > 0 && times > 1) cycle * (times - 1) else null
    }
    return if (REPEAT_SIDE.containsMatchIn(step.trim())) planned.lastOrNull() else null
}

/** Reparte el tiempo que sobra entre los pasos sin duración, con un mínimo de 10 s cada uno. */
private fun shareRemaining(planned: List<Int?>, totalSeconds: Int): List<Int> {
    val missing = planned.count { it == null }
    if (missing == 0) return planned.map { it ?: 0 }
    val remaining = (totalSeconds - planned.sumOf { it ?: 0 }).coerceAtLeast(0)
    val base = remaining / missing
    var extra = remaining % missing
    return planned.map { seconds ->
        seconds ?: (base + if (extra-- > 0) 1 else 0).coerceAtLeast(MIN_STEP_SECONDS)
    }
}

/**
 * Segundos de cada paso: la duración escrita, la de lo que se repite o, si no hay,
 * una parte del tiempo que queda del ejercicio (mínimo 10 s).
 */
fun planDurations(steps: List<String>, totalSeconds: Int): List<Int> {
    val planned = mutableListOf<Int?>()
    steps.map(::clarifyStep).forEach { step -> // "contando 4" también cuenta como 4 segundos.
        val isRepeat = normalizeText(step.trim()).startsWith("repite")
        planned += if (isRepeat) repeatSeconds(step, planned) else explicitSeconds(step)
    }
    return shareRemaining(planned, totalSeconds)
}

/** Posición del reproductor en un instante: paso actual, sus segundos, el total que falta y el avance (0 a 1). */
data class PlayerPosition(val step: Int, val stepRemaining: Int, val totalRemaining: Int, val progress: Float) {
    val finished: Boolean get() = totalRemaining == 0
}

/** Calcula la posición tras [elapsed] segundos sobre el plan de duraciones. */
fun positionAt(plan: List<Int>, elapsed: Int): PlayerPosition {
    val total = plan.sum()
    val clamped = elapsed.coerceIn(0, total)
    var start = 0
    plan.forEachIndexed { index, seconds ->
        if (clamped < start + seconds) {
            return PlayerPosition(index, start + seconds - clamped, total - clamped, clamped / total.toFloat())
        }
        start += seconds
    }
    return PlayerPosition((plan.size - 1).coerceAtLeast(0), 0, 0, 1f)
}

/** Reloj "m:ss", por ejemplo 298 → "4:58". */
fun formatClock(seconds: Int): String = "%d:%02d".format(seconds / 60, seconds % 60)

/** "1 segundo" o "N segundos". */
fun secondsWord(seconds: Int): String = if (seconds == 1) "segundo" else "segundos"

/** Texto de la fase de respiración: "Inhala durante 4 segundos", "Sostén el aire durante 7 segundos"… */
fun phaseInstruction(phase: BreathPhase): String {
    val verb = if (phase.name == "Sostén") "Sostén el aire" else phase.name
    return "$verb durante ${phase.seconds} ${secondsWord(phase.seconds)}"
}
