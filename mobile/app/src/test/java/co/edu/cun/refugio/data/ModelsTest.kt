package co.edu.cun.refugio.data

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Casos CP-M01 a CP-M07: modelos y conversión JSON de la app móvil. */
class ModelsTest {

    private val exerciseJson = """
        {"id": 2, "title": "Respiración 4-7-8", "description": "Ritmo pausado", "category": "respiracion",
         "format": "guia_visual", "duration_min": 3, "steps": ["Inhala 4", "Sostén 7", "Exhala 8"],
         "breathing_pattern": "4-7-8", "featured": false, "active": true, "reviewed_at": "2026-11-28",
         "is_favorite": true}
    """.trimIndent()

    @Test
    fun `CP-M01 patrón de tres tiempos`() {
        val phases = parseBreathingPattern("4-7-8")
        assertEquals(listOf("Inhala", "Sostén", "Exhala"), phases.map { it.name })
        assertEquals(listOf(4, 7, 8), phases.map { it.seconds })
    }

    @Test
    fun `CP-M02 patrones de dos y cuatro tiempos`() {
        assertEquals(listOf("Inhala", "Exhala"), parseBreathingPattern("4-8").map { it.name })
        assertEquals(4, parseBreathingPattern("4-4-4-4").size)
    }

    @Test
    fun `CP-M03 ejercicio desde JSON`() {
        val exercise = Parser.exercise(JSONObject(exerciseJson))
        assertEquals(2L, exercise.id)
        assertEquals(Category.RESPIRACION, exercise.category)
        assertEquals("Guía visual", exercise.formatLabel)
        assertEquals(3, exercise.steps.size)
        assertTrue(exercise.isFavorite)
    }

    @Test
    fun `CP-M04 patrón nulo se convierte en null`() {
        val json = JSONObject(exerciseJson).put("breathing_pattern", JSONObject.NULL)
        assertNull(Parser.exercise(json).breathingPattern)
    }

    @Test
    fun `CP-M05 entrada del diario y estado de ánimo`() {
        val json = JSONArray("""[{"id": 7, "entry_date": "2026-11-20", "title": "Pausa", "mood": 5, "content": "Caminé"}]""")
        val entry = Parser.diaryEntries(json).single()
        assertEquals(Mood.CALMA, entry.mood)
        assertEquals("2026-11-20", entry.date)
    }

    @Test
    fun `CP-M06 nivel de ánimo desconocido usa Neutral`() {
        assertEquals(Mood.NEUTRAL, Mood.fromLevel(9))
        assertEquals(Category.CALMA, Category.fromKey("otra"))
    }

    @Test
    fun `CP-M07 parámetros de consulta codificados`() {
        assertEquals("", ApiClient.buildQuery("q" to "", "category" to null))
        assertEquals("?q=respiraci%C3%B3n+lenta&max_duration=5", ApiClient.buildQuery("q" to "respiración lenta", "max_duration" to "5"))
        assertFalse(ApiClient.buildQuery("mood" to "2").contains("null"))
    }
}
