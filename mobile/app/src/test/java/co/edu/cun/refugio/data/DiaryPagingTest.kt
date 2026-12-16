package co.edu.cun.refugio.data

import co.edu.cun.refugio.ui.screens.DiaryHistoryState
import co.edu.cun.refugio.ui.screens.diaryHistoryState
import org.junit.Assert.assertEquals
import org.junit.Test

/** Casos CP-M14 a CP-M17: historial del diario de 5 en 5 (RC-09). */
class DiaryPagingTest {

    private fun entry(id: Long) = DiaryEntry(id, "2026-12-07", "Entrada $id", Mood.BIEN, "Texto")

    @Test
    fun `CP-M14 total desde la cabecera X-Total-Count`() {
        assertEquals(12, ApiClient.parseTotalCount("12", 5))
        assertEquals(12, ApiClient.parseTotalCount(" 12 ", 5))
        assertEquals(5, ApiClient.parseTotalCount(null, 5))
        assertEquals(5, ApiClient.parseTotalCount("doce", 5))
        assertEquals(5, ApiClient.parseTotalCount("-1", 5))
    }

    @Test
    fun `CP-M15 Ver más agrega la página sin repetir entradas`() {
        val first = (1L..5L).map(::entry)
        val next = (5L..9L).map(::entry)
        assertEquals((1L..9L).toList(), appendPage(first, next).map { it.id })
    }

    @Test
    fun `CP-M16 consulta paginada con filtros`() {
        val query = ApiClient.buildQuery("q" to "", "mood" to "5", "limit" to "5", "offset" to "10")
        assertEquals("?mood=5&limit=5&offset=10", query)
        assertEquals(5, DIARY_PAGE_SIZE)
    }

    @Test
    fun `CP-M17 estado vacío solo sin entradas ni filtros`() {
        assertEquals(DiaryHistoryState.LOADING, diaryHistoryState(loaded = false, total = 0, filtered = false, shown = 0))
        assertEquals(DiaryHistoryState.EMPTY, diaryHistoryState(loaded = true, total = 0, filtered = false, shown = 0))
        assertEquals(DiaryHistoryState.NO_RESULTS, diaryHistoryState(loaded = true, total = 0, filtered = true, shown = 0))
        assertEquals(DiaryHistoryState.LIST, diaryHistoryState(loaded = true, total = 12, filtered = false, shown = 5))
    }
}
