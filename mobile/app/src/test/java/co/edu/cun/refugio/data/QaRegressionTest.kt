package co.edu.cun.refugio.data

import co.edu.cun.refugio.ui.screens.NAME_MAX
import co.edu.cun.refugio.ui.screens.TITLE_MAX
import co.edu.cun.refugio.ui.screens.validateAuth
import co.edu.cun.refugio.ui.screens.validateEntry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Sesión en memoria para probar [ApiClient] en la JVM. */
private class FakeSession(override val serverUrl: String) : Session {
    override val token: String? = null
    override fun save(token: String, name: String) = Unit
    override fun clear() = Unit
}

/** Casos CP-QA01 a CP-QA05: regresión de los defectos D-21, D-22 y D-23. */
class QaRegressionTest {

    private fun apiErrorFor(serverUrl: String): ApiException? = try {
        runBlocking { ApiClient(FakeSession(serverUrl)).exercises() }
        null
    } catch (error: ApiException) {
        error
    }

    @Test
    fun `CP-QA01 D-21 dirección del servidor mal escrita da un mensaje y no cierra la app`() {
        for (url in listOf("10.0.2.2:8001", "localhost:8000", "http//10.0.2.2:8000", "", "ftp://10.0.2.2")) {
            assertEquals(url, ApiClient.INVALID_SERVER_MESSAGE, apiErrorFor(url)?.message)
        }
    }

    @Test
    fun `CP-QA02 D-21 validación de la dirección al guardarla`() {
        assertNull(ApiClient.serverUrlError("http://10.0.2.2:8000"))
        assertNull(ApiClient.serverUrlError(" https://refugio.example.co/ "))
        assertNotNull(ApiClient.serverUrlError("10.0.2.2:8000"))
        assertNotNull(ApiClient.serverUrlError("http://"))
        assertNotNull(ApiClient.serverUrlError("file:///etc/hosts"))
    }

    @Test
    fun `CP-QA03 D-21 servidor apagado sigue mostrando el mensaje de conexión`() {
        assertTrue(apiErrorFor("http://127.0.0.1:1")!!.message!!.startsWith("No hay conexión"))
    }

    @Test
    fun `CP-QA04 D-22 marcar favorito dos veces deja el mismo estado que el servidor`() {
        val exercise = Exercise(1, "Respira", "d", Category.RESPIRACION, "audio", 3, emptyList(), null, false, false)
        val list = listOf(exercise, exercise.copy(id = 2))
        val twice = withFavorite(withFavorite(list, 1, true), 1, true)
        assertTrue(twice.first { it.id == 1L }.isFavorite)
        assertFalse(twice.first { it.id == 2L }.isFavorite)
        assertFalse(withFavorite(twice, 1, false).first { it.id == 1L }.isFavorite)
    }

    @Test
    fun `CP-QA05 D-23 límites de título y nombre iguales a los de la API`() {
        assertNull(validateEntry("a".repeat(TITLE_MAX), "Texto"))
        assertEquals("El título puede tener máximo 120 caracteres.", validateEntry("a".repeat(TITLE_MAX + 1), "Texto"))
        assertNull(validateAuth(true, "a".repeat(NAME_MAX), "ana@correo.co", "clave1234", "clave1234", true))
        assertEquals(
            "El nombre puede tener máximo 80 caracteres.",
            validateAuth(true, "a".repeat(NAME_MAX + 1), "ana@correo.co", "clave1234", "clave1234", true),
        )
    }
}
