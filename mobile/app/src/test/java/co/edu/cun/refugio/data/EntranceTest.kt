package co.edu.cun.refugio.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Casos CP-M34 a CP-M36: transición de entrada con la hojita. */
class EntranceTest {

    @Test
    fun `CP-M34 la hoja cae con vaivén y llega quieta al agua`() {
        val start = leafFrame(0)
        assertEquals(1f, start.drop, 0.001f) // arriba, fuera de la pantalla
        val falling = leafFrame(600)
        assertTrue(falling.drop in 0f..1f)
        assertTrue(falling.swayDp != 0f && falling.rotation != 0f)
        val landed = leafFrame(1500)
        assertEquals(0f, landed.drop, 0.001f)
        assertEquals(0f, landed.swayDp, 0.01f)
        assertEquals(0f, landed.rotation, 0.01f)
    }

    @Test
    fun `CP-M35 tres ondas al tocar el agua y luego el logo completo`() {
        assertTrue(ripplesAt(1400).isEmpty())
        assertEquals(3, ripplesAt(1900).size)
        assertTrue(ripplesAt(2700).isEmpty())
        assertEquals(0f, leafFrame(1800).reveal, 0.001f) // "Refugio" aparece desde 1,9 s
        assertEquals(1f, leafFrame(2400).reveal, 0.001f)
        // Termina en el color de fondo de Inicio, sin destello: nada de Mint y contenido transparente.
        val end = leafFrame(ENTRANCE_MS)
        assertEquals(0f, end.mint, 0.001f)
        assertEquals(0f, end.contentAlpha, 0.001f)
    }

    @Test
    fun `CP-M36 con animaciones reducidas solo hay un fundido corto del logo`() {
        val middle = reducedLeafFrame(ENTRANCE_REDUCED_MS / 2)
        assertEquals(1f, middle.contentAlpha, 0.001f)
        assertEquals(1f, middle.reveal, 0.001f)
        assertEquals(0f, middle.drop, 0.001f)
        assertTrue(middle.ripples.isEmpty())
        assertEquals(0f, reducedLeafFrame(ENTRANCE_REDUCED_MS).contentAlpha, 0.001f)
        assertEquals("Iniciando sesión…", Entrance.LOGIN.announcement)
        assertEquals("Creando tu espacio…", Entrance.REGISTER.announcement)
    }
}
