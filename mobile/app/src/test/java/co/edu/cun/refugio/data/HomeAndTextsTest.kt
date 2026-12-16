package co.edu.cun.refugio.data

import co.edu.cun.refugio.ui.screens.COPYRIGHT
import co.edu.cun.refugio.ui.screens.moodSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Casos CP-M26 a CP-M28: Inicio sin Paisaje Sonoro, textos en singular o plural y derechos de autor. */
class HomeAndTextsTest {

    private fun exercise(id: Long, title: String) =
        Exercise(id, title, "", Category.CALMA, "audio", 5, emptyList(), null, featured = false, isFavorite = false)

    @Test
    fun `CP-M26 herramientas de alivio rápido sin Paisaje Sonoro`() {
        val catalog = listOf(exercise(3, "Paisaje Sonoro"), exercise(4, "Liberar Tensión"), exercise(2, "Respiración 4-7-8"))
        assertEquals(listOf("Respiración 4-7-8", "Liberar Tensión"), quickTools(catalog).map { it.title })
        assertEquals(emptyList<Exercise>(), quickTools(emptyList()))
    }

    @Test
    fun `CP-M27 el sustantivo concuerda con el número`() {
        assertEquals("1 ejercicio", countLabel(1, "ejercicio", "ejercicios"))
        assertEquals("0 ejercicios", countLabel(0, "ejercicio", "ejercicios"))
        assertTrue(moodSummary(listOf(MoodLog(4, "a"))).startsWith("1 registro ·"))
    }

    @Test
    fun `CP-M28 derechos de autor sin nombres de integrantes`() {
        assertEquals("© 2026 Refugio. Todos los derechos reservados.", COPYRIGHT)
    }
}
