package co.edu.cun.refugio.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Casos CP-M29 a CP-M33: movimiento de las guías visuales y sincronía con la respiración (RC-07). */
class GuideMotionTest {

    private val pattern478 = parseBreathingPattern("4-7-8")
    private fun part(guide: Guide, name: String, timeMs: Long, breath: BreathMoment? = null) =
        guidePoses(guide, timeMs, breath).getValue(name)

    @Test
    fun `CP-M29 las pistas siguen los fotogramas clave del CSS`() {
        assertEquals(0f, part(Guide.CUELLO, "head", 0).rotation, 0.01f)
        assertEquals(-18f, part(Guide.CUELLO, "head", 3000).rotation, 0.01f) // 30 %: sostenida a la derecha
        assertEquals(18f, part(Guide.CUELLO, "head", 8000).rotation, 0.01f) // 80 %: sostenida a la izquierda
        assertEquals(150f, part(Guide.BRAZOS, "upper/arm-left", 3000).rotation, 0.01f)
        // A mitad de camino entre dos claves, el suavizado deja el valor en el punto medio.
        assertEquals(-9f, part(Guide.CUELLO, "head", 1600).rotation, 0.01f)
        // El ".b" va desfasado 2 s: cuando un destello brilla, el otro está tenue.
        assertEquals(1f, part(Guide.CUELLO, "spark", 2000).alpha, 0.01f)
        assertEquals(0.35f, part(Guide.CUELLO, "spark.b", 2000).alpha, 0.01f)
    }

    @Test
    fun `CP-M30 fase de respiración en cada instante del patrón 4-7-8`() {
        val start = breathMomentAt(pattern478, 0)
        assertEquals(BreathStage.INHALE, start.stage)
        assertEquals(4, start.secondsLeft)
        val hold = breathMomentAt(pattern478, 4500)
        assertEquals(BreathStage.HOLD_FULL, hold.stage)
        assertEquals(7, hold.secondsLeft)
        assertEquals(1, breathMomentAt(pattern478, 18_999).secondsLeft)
        assertEquals(BreathStage.INHALE, breathMomentAt(pattern478, 19_000).stage) // el ciclo se repite
        assertEquals(BreathStage.HOLD_EMPTY, breathMomentAt(parseBreathingPattern("4-4-4-4"), 12_500).stage)
    }

    @Test
    fun `CP-M31 el aire crece al inhalar, se mantiene al sostener y baja al exhalar`() {
        assertEquals(0.5f, fullness(breathMomentAt(pattern478, 2000)), 0.01f)
        assertEquals(1f, fullness(breathMomentAt(pattern478, 6000)), 0.01f)
        assertEquals(0.5f, fullness(breathMomentAt(pattern478, 15_000)), 0.01f)
    }

    @Test
    fun `CP-M32 la guía respiracion sigue la fase y solo muestra su señal`() {
        val inhale = breathMomentAt(pattern478, 1000)
        assertEquals(1f, part(Guide.RESPIRACION, "resp-cue.resp-in", 0, inhale).alpha, 0.01f)
        assertEquals(0f, part(Guide.RESPIRACION, "resp-cue.resp-out", 0, inhale).alpha, 0.01f)
        val held = breathMomentAt(pattern478, 6000)
        assertEquals(1.05f, part(Guide.RESPIRACION, "resp-upper/resp-chest", 0, held).scaleX, 0.001f)
        assertEquals(1f, part(Guide.RESPIRACION, "resp-cue.resp-hold", 0, held).alpha, 0.01f)
        // Sin patrón, las señales quedan ocultas y el pecho respira solo en 8 s.
        assertEquals(0f, part(Guide.RESPIRACION, "resp-cue.resp-in", 1000).alpha, 0.01f)
        assertEquals(-3f, part(Guide.RESPIRACION, "resp-upper", 4000).translateY, 0.01f)
    }

    @Test
    fun `CP-M33 cada parte animada existe con ese nombre en su dibujo`() {
        Guide.entries.forEach { guide ->
            val xml = File("src/main/res/drawable/guide_${guide.key}.xml").readText()
            val names = Regex("android:name=\"([^\"]+)\"").findAll(xml).map { it.groupValues[1] }.toSet()
            val parts = GUIDE_TRACKS.getValue(guide).map { it.part } +
                BREATH_RIGS[guide]?.let { it.expanded.keys + it.allCues }.orEmpty()
            parts.forEach { assertTrue("${guide.key}: falta la parte $it", it in names) }
        }
    }
}
