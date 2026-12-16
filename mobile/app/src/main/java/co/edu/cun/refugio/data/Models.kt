package co.edu.cun.refugio.data

import org.json.JSONArray
import org.json.JSONObject

/** Estados de ánimo: el nivel coincide con el que guarda la API (1 a 5). */
enum class Mood(val level: Int, val emoji: String, val label: String) {
    AGOBIO(1, "😫", "Agobio"),
    INQUIETUD(2, "😟", "Inquietud"),
    NEUTRAL(3, "😐", "Neutral"),
    BIEN(4, "🙂", "Bien"),
    CALMA(5, "😌", "Calma");

    companion object {
        fun fromLevel(level: Int): Mood = entries.firstOrNull { it.level == level } ?: NEUTRAL
    }
}

enum class Category(val key: String, val label: String) {
    RESPIRACION("respiracion", "Respiración"),
    CALMA("calma", "Calma"),
    MOVIMIENTO("movimiento", "Movimiento suave");

    companion object {
        fun fromKey(key: String): Category = entries.firstOrNull { it.key == key } ?: CALMA
    }
}

val FORMAT_LABELS = mapOf(
    "guia_visual" to "Guía visual",
    "audio" to "Audio",
    "video" to "Video",
    "paso_a_paso" to "Guía paso a paso",
)

/** [phone] y [pendingEmail] son nulos si no hay (o si la API es anterior a la gestión de cuenta). */
data class User(
    val id: Long,
    val name: String,
    val email: String,
    val role: String,
    val phone: String? = null,
    val pendingEmail: String? = null,
)

data class Exercise(
    val id: Long,
    val title: String,
    val description: String,
    val category: Category,
    val format: String,
    val durationMin: Int,
    val steps: List<String>,
    val breathingPattern: String?,
    val featured: Boolean,
    val isFavorite: Boolean,
) {
    val formatLabel: String get() = FORMAT_LABELS[format] ?: format
}

/** Herramientas de alivio rápido de Inicio (sin "Paisaje Sonoro", que sigue en Ejercicios). */
val QUICK_TOOL_TITLES = listOf("Respiración 4-7-8", "Liberar Tensión")

/** Ejercicios del catálogo que van en "Herramientas de alivio rápido", en el orden de la web. */
fun quickTools(catalog: List<Exercise>): List<Exercise> =
    QUICK_TOOL_TITLES.mapNotNull { title -> catalog.firstOrNull { it.title == title } }

/** "1 ejercicio" o "N ejercicios": el sustantivo concuerda con el número. */
fun countLabel(count: Int, singular: String, plural: String): String =
    "$count ${if (count == 1) singular else plural}"

/** Deja el ejercicio [id] con el valor de favorito indicado, sin invertirlo (idempotente, D-22). */
fun withFavorite(list: List<Exercise>, id: Long, favorite: Boolean): List<Exercise> =
    list.map { if (it.id == id) it.copy(isFavorite = favorite) else it }

data class Recommendation(val reason: String, val exercises: List<Exercise>)

data class DiaryEntry(
    val id: Long,
    val date: String,
    val title: String,
    val mood: Mood,
    val content: String,
)

/** Una página de resultados y el total ya filtrado que informa el servidor (cabecera X-Total-Count). */
data class Page<T>(val items: List<T>, val total: Int)

/** Entradas por página en el historial del diario (igual que la web). */
const val DIARY_PAGE_SIZE = 5

/** Agrega una página al final sin repetir entradas (por si se creó o borró una entre cargas). */
fun appendPage(current: List<DiaryEntry>, next: List<DiaryEntry>): List<DiaryEntry> =
    (current + next).distinctBy { it.id }

data class MoodLog(val level: Int, val createdAt: String)

data class HelpLine(val name: String, val number: String, val description: String)

/** Fase de un patrón de respiración, por ejemplo "4-7-8" → Inhala 4, Sostén 7, Exhala 8. */
data class BreathPhase(val name: String, val seconds: Int)

fun parseBreathingPattern(pattern: String): List<BreathPhase> {
    val seconds = pattern.split("-").mapNotNull { it.trim().toIntOrNull() }
    val names = when (seconds.size) {
        3 -> listOf("Inhala", "Sostén", "Exhala")
        4 -> listOf("Inhala", "Sostén", "Exhala", "Sostén")
        else -> listOf("Inhala", "Exhala")
    }
    return seconds.take(names.size).mapIndexed { index, value -> BreathPhase(names[index], value) }
}

object Parser {
    fun user(json: JSONObject) = User(
        id = json.getLong("id"),
        name = json.getString("name"),
        email = json.getString("email"),
        role = json.getString("role"),
        phone = optionalText(json, "phone"),
        pendingEmail = optionalText(json, "pending_email"),
    )

    /** Texto opcional: null si falta, si es null en el JSON o si está vacío (tolera la API vieja). */
    fun optionalText(json: JSONObject, key: String): String? =
        if (json.isNull(key)) null else json.optString(key).ifBlank { null }

    fun exercise(json: JSONObject) = Exercise(
        id = json.getLong("id"),
        title = json.getString("title"),
        description = json.getString("description"),
        category = Category.fromKey(json.getString("category")),
        format = json.getString("format"),
        durationMin = json.getInt("duration_min"),
        steps = json.optJSONArray("steps").toStringList(),
        breathingPattern = json.optStringOrNull("breathing_pattern"),
        featured = json.optBoolean("featured"),
        isFavorite = json.optBoolean("is_favorite"),
    )

    fun exercises(array: JSONArray): List<Exercise> = array.objects().map(::exercise)

    fun recommendation(json: JSONObject) = Recommendation(
        reason = json.getString("reason"),
        exercises = exercises(json.getJSONArray("exercises")),
    )

    fun diaryEntry(json: JSONObject) = DiaryEntry(
        id = json.getLong("id"),
        date = json.getString("entry_date"),
        title = json.getString("title"),
        mood = Mood.fromLevel(json.getInt("mood")),
        content = json.getString("content"),
    )

    fun diaryEntries(array: JSONArray): List<DiaryEntry> = array.objects().map(::diaryEntry)

    fun moodLogs(array: JSONArray): List<MoodLog> =
        array.objects().map { MoodLog(it.getInt("level"), it.getString("created_at")) }

    fun helpLines(array: JSONArray): List<HelpLine> = array.objects().map {
        HelpLine(it.getString("name"), it.getString("number"), it.getString("description"))
    }
}

private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }

private fun JSONArray?.toStringList(): List<String> =
    if (this == null) emptyList() else (0 until length()).map { getString(it) }

private fun JSONObject.optStringOrNull(key: String): String? =
    if (isNull(key)) null else optString(key).ifBlank { null }
