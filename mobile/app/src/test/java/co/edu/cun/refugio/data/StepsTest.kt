package co.edu.cun.refugio.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Casos CP-M18 a CP-M25: pasos, duraciones y guías del reproductor (RC-04, RC-07). */
class StepsTest {

    private val liberarTension = listOf(
        "Inclina la cabeza hacia la derecha 15 segundos",
        "Repite hacia la izquierda.",
        "Gira los hombros hacia atrás cinco veces.",
        "Estira los brazos hacia arriba y suelta.",
    )

    @Test
    fun `CP-M18 el texto del paso aclara la unidad`() {
        assertEquals("Inhala durante 4 segundos", clarifyStep("Inhala contando 4"))
        assertEquals("Exhala durante 4 segundos.", clarifyStep("Exhala 4."))
        assertEquals(
            "Inclina la cabeza hacia la derecha durante 15 segundos",
            clarifyStep("Inclina la cabeza hacia la derecha 15 segundos"),
        )
        assertEquals("Sostén el aire durante 1 segundo.", clarifyStep("Sostén el aire 1 segundos."))
    }

    @Test
    fun `CP-M19 no duplica durante ni lo pone tras por, cada o unos`() {
        val already = "Exhala por la boca durante 8 segundos."
        assertEquals(already, clarifyStep(already))
        assertEquals("Descansa por 10 segundos.", clarifyStep("Descansa por 10 segundos."))
        assertEquals("Cambia cada 30 segundos.", clarifyStep("Cambia cada 30 segundos."))
        assertEquals("Quédate unos 20 segundos.", clarifyStep("Quédate unos 20 segundos."))
    }

    @Test
    fun `CP-M20 Liberar Tensión dura 15, 15, 135 y 135 segundos`() {
        assertEquals(listOf(15, 15, 135, 135), planDurations(liberarTension, 300))
    }

    @Test
    fun `CP-M21 Repite N ciclos repite el ciclo anterior`() {
        val steps = listOf(
            "Inhala por la nariz durante 4 segundos.",
            "Sostén el aire durante 7 segundos.",
            "Exhala por la boca durante 8 segundos.",
            "Repite cuatro ciclos.",
        )
        assertEquals(listOf(4, 7, 8, 57), planDurations(steps, 180))
        val oldSeed = listOf("Inhala contando 4", "Sostén contando 7", "Exhala contando 8", "Repite cuatro ciclos.")
        assertEquals(listOf(4, 7, 8, 57), planDurations(oldSeed, 180))
    }

    @Test
    fun `CP-M22 veces no es duración y los pasos sin duración tienen mínimo 10 s`() {
        assertNull(explicitSeconds("Gira los hombros hacia atrás cinco veces."))
        assertEquals(300, explicitSeconds("Continúa cinco minutos."))
        assertEquals(listOf(60, 10), planDurations(listOf("Camina 1 minuto", "Respira a tu ritmo"), 60))
    }

    @Test
    fun `CP-M23 posición del reproductor y reloj`() {
        val position = positionAt(listOf(15, 15, 135, 135), 20)
        assertEquals(1, position.step)
        assertEquals(10, position.stepRemaining)
        assertEquals(280, position.totalRemaining)
        assertTrue(positionAt(listOf(15, 15), 99).finished)
        assertEquals("4:58", formatClock(298))
        assertEquals("Sostén el aire durante 7 segundos", phaseInstruction(BreathPhase("Sostén", 7)))
        assertEquals("Inhala durante 1 segundo", phaseInstruction(BreathPhase("Inhala", 1)))
    }

    @Test
    fun `CP-M24 guía visual de Liberar Tensión`() {
        assertEquals(
            listOf(Guide.CUELLO, Guide.CUELLO, Guide.HOMBROS, Guide.BRAZOS),
            guidesFor(liberarTension, Category.MOVIMIENTO),
        )
    }

    @Test
    fun `CP-M25 prioridad de palabras clave y respaldos`() {
        assertEquals(Guide.RECORRIDO, keywordGuide("Lleva la atención a los pies."))
        assertEquals(Guide.CAMINAR, keywordGuide("Respira acompasando los pasos."))
        assertEquals(Guide.SENTIDOS, keywordGuide("Nombra 3 sonidos que escuchas."))
        assertEquals(Guide.TOBILLOS, keywordGuide("Estira las piernas y mueve los tobillos."))
        assertEquals(Guide.TORSO, keywordGuide("Gira el torso suavemente a cada lado."))
        assertEquals(Guide.ABDOMINAL, keywordGuide("Pon una mano en el pecho y otra en el abdomen."))
        assertEquals(Guide.RESPIRACION, keywordGuide("Termina con tres respiraciones profundas."))
        assertNull(keywordGuide("Siéntate cómodo y suelta los hombros."))
        assertEquals(listOf(Guide.RESPIRACION), guidesFor(listOf("Busca un lugar tranquilo."), Category.CALMA))
        assertEquals(listOf(Guide.BRAZOS), guidesFor(listOf("Siéntate con la espalda recta."), Category.MOVIMIENTO))
    }
}
