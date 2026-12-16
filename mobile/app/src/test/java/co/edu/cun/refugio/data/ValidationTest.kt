package co.edu.cun.refugio.data

import co.edu.cun.refugio.ui.screens.moodSummary
import co.edu.cun.refugio.ui.screens.todayLabel
import co.edu.cun.refugio.ui.screens.validateAuth
import co.edu.cun.refugio.ui.screens.validateEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Casos CP-M08 a CP-M12: validaciones de formularios en el cliente móvil. */
class ValidationTest {

    @Test
    fun `CP-M08 inicio de sesión válido`() {
        assertNull(validateAuth(false, "", "ana@correo.co", "cualquiera", "", false))
    }

    @Test
    fun `CP-M09 registro exige contraseña fuerte, confirmación y términos`() {
        assertTrue(validateAuth(true, "Ana", "ana@correo.co", "corta", "corta", true)!!.contains("8 caracteres"))
        assertEquals("Las contraseñas no coinciden.", validateAuth(true, "Ana", "ana@correo.co", "clave1234", "otra1234", true))
        assertTrue(validateAuth(true, "Ana", "ana@correo.co", "clave1234", "clave1234", false)!!.contains("Términos"))
        assertNull(validateAuth(true, "Ana", "ana@correo.co", "clave1234", "clave1234", true))
    }

    @Test
    fun `CP-M10 correo inválido`() {
        assertEquals("Escribe un correo válido.", validateAuth(false, "", "ana@", "x", "", false))
    }

    @Test
    fun `CP-M11 validación de entradas del diario`() {
        assertNull(validateEntry("Título", "Texto"))
        assertEquals("Ponle un título a tu entrada.", validateEntry("  ", "Texto"))
        assertEquals("Escribe tu reflexión, aunque sea una frase.", validateEntry("Título", " "))
        assertTrue(validateEntry("Título", "a".repeat(5001))!!.contains("5000"))
    }

    @Test
    fun `CP-M13 fecha automática del diario en español`() {
        assertEquals("Hoy, 7 de diciembre de 2026", todayLabel(LocalDate.of(2026, 12, 7)))
        assertEquals("Hoy, 1 de enero de 2027", todayLabel(LocalDate.of(2027, 1, 1)))
    }

    @Test
    fun `CP-M12 resumen del historial de ánimo`() {
        assertTrue(moodSummary(emptyList()).startsWith("Aún no hay registros"))
        val summary = moodSummary(listOf(MoodLog(2, "a"), MoodLog(4, "b")))
        assertTrue(summary.startsWith("2 registros"))
        assertTrue(summary.contains("Neutral"))
    }
}
