package co.edu.cun.refugio.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import org.json.JSONTokener
import java.io.IOException
import java.net.HttpURLConnection
import java.net.MalformedURLException
import java.net.URL
import java.net.URLEncoder

/** Error con un mensaje listo para mostrar a la persona usuaria. */
class ApiException(message: String, val status: Int = 0) : Exception(message)

/**
 * Cliente de la API Refugio sin librerías externas (HttpURLConnection + org.json).
 * Todas las llamadas se hacen fuera del hilo principal.
 */
class ApiClient(private val session: Session) {
    suspend fun login(email: String, password: String): User {
        val body = JSONObject().put("email", email).put("password", password).put("remember", REMEMBER_SESSION)
        return saveSession(request("POST", "/api/auth/login", body) as JSONObject)
    }

    suspend fun register(name: String, email: String, password: String): User {
        val body = JSONObject().put("name", name).put("email", email)
            .put("password", password).put("accept_terms", true)
        return saveSession(request("POST", "/api/auth/register", body) as JSONObject)
    }

    suspend fun deleteAccount() {
        request("DELETE", "/api/auth/me")
        session.clear()
    }

    suspend fun me(): User = Parser.user(request("GET", "/api/auth/me") as JSONObject)

    /** Cambia nombre y teléfono; [phone] nulo o vacío borra el teléfono. Actualiza el nombre guardado. */
    suspend fun updateProfile(name: String, phone: String?): User {
        val body = JSONObject().put("name", name).put("phone", phone?.ifBlank { null } ?: JSONObject.NULL)
        val user = Parser.user(request("PATCH", "/api/auth/me", body) as JSONObject)
        session.token?.let { session.save(it, user.name) }
        return user
    }

    /** Responde un token nuevo (las demás sesiones se cierran): se guarda para seguir conectado. */
    suspend fun changePassword(current: String, new: String): User =
        saveSession(request("POST", "/api/auth/me/password", passwordChangeBody(current, new)) as JSONObject)

    /** Envía el código al correo nuevo; devuelve el mensaje del servidor ("Te enviamos un código…"). */
    suspend fun requestEmailChange(newEmail: String, currentPassword: String): String {
        val body = JSONObject().put("new_email", newEmail).put("current_password", currentPassword)
        return message(request("POST", "/api/auth/me/email", body))
    }

    /** Confirma el correo con el código; responde un token nuevo con el correo ya cambiado. */
    suspend fun verifyEmailChange(code: String): User =
        saveSession(request("POST", "/api/auth/me/email/verify", emailCodeBody(code)) as JSONObject)

    suspend fun resendEmailCode(): String = message(request("POST", "/api/auth/me/email/resend"))

    suspend fun cancelEmailChange() {
        request("DELETE", "/api/auth/me/email/pending")
    }

    /** Todos los datos de la persona (perfil, ánimo, diario, favoritos, completados) como JSON legible. */
    suspend fun exportData(): String = when (val json = request("GET", "/api/auth/me/export")) {
        is JSONObject -> json.toString(2)
        is JSONArray -> json.toString(2)
        else -> json.toString()
    }

    private fun message(json: Any): String = (json as? JSONObject)?.optString("message").orEmpty()

    private fun saveSession(json: JSONObject): User {
        val user = Parser.user(json.getJSONObject("user"))
        session.save(json.getString("access_token"), user.name)
        return user
    }

    suspend fun exercises(query: String = "", category: String? = null, maxDuration: Int? = null): List<Exercise> {
        val params = buildQuery("q" to query, "category" to category, "max_duration" to maxDuration?.toString())
        return Parser.exercises(request("GET", "/api/exercises$params") as JSONArray)
    }

    suspend fun recommendations(mood: Mood): Recommendation =
        Parser.recommendation(request("GET", "/api/exercises/recommendations?mood=${mood.level}") as JSONObject)

    suspend fun completeExercise(id: Long) {
        request("POST", "/api/exercises/$id/complete")
    }

    suspend fun favorites(): List<Exercise> = Parser.exercises(request("GET", "/api/favorites") as JSONArray)

    suspend fun setFavorite(id: Long, favorite: Boolean) {
        request(if (favorite) "POST" else "DELETE", "/api/favorites/$id")
    }

    suspend fun logMood(mood: Mood) {
        request("POST", "/api/moods", JSONObject().put("level", mood.level))
    }

    suspend fun moodHistory(): List<MoodLog> = Parser.moodLogs(request("GET", "/api/moods") as JSONArray)

    /** Una página del historial (de 5 en 5), con el total filtrado de la cabecera X-Total-Count. */
    suspend fun diaryPage(query: String, mood: Mood?, offset: Int, limit: Int = DIARY_PAGE_SIZE): Page<DiaryEntry> {
        val params = buildQuery(
            "q" to query, "mood" to mood?.level?.toString(),
            "limit" to limit.toString(), "offset" to offset.toString(),
        )
        val response = send("GET", "/api/diary$params")
        val entries = Parser.diaryEntries(response.json as JSONArray)
        return Page(entries, parseTotalCount(response.totalCount, offset + entries.size))
    }

    /** Crea una entrada. La fecha la pone el servidor (hoy, hora de Colombia); las entradas no se editan. */
    suspend fun createEntry(title: String, mood: Mood, content: String): DiaryEntry {
        val body = JSONObject().put("title", title).put("mood", mood.level).put("content", content)
        return Parser.diaryEntry(request("POST", "/api/diary", body) as JSONObject)
    }

    suspend fun deleteEntry(id: Long) {
        request("DELETE", "/api/diary/$id")
    }

    suspend fun helpLines(): List<HelpLine> = Parser.helpLines(request("GET", "/api/help-lines") as JSONArray)

    /** Respuesta ya leída: el JSON y la cabecera X-Total-Count, si vino. */
    private class HttpResult(val json: Any, val totalCount: String?)

    private suspend fun request(method: String, path: String, body: JSONObject? = null): Any = send(method, path, body).json

    private suspend fun send(method: String, path: String, body: JSONObject? = null): HttpResult =
        withContext(Dispatchers.IO) {
            val connection = openConnection(method, path)
            try {
                if (body != null) {
                    connection.doOutput = true
                    connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                }
                readResponse(connection)
            } catch (error: IOException) {
                throw ApiException("No hay conexión con el servidor. Revisa la dirección en Mi espacio.")
            } finally {
                connection.disconnect()
            }
        }

    /** Abre la conexión; una dirección mal escrita se informa como [ApiException] y no cierra la app (D-21). */
    private fun openConnection(method: String, path: String): HttpURLConnection {
        val base = session.serverUrl.trim().trimEnd('/')
        if (serverUrlError(base) != null) throw ApiException(INVALID_SERVER_MESSAGE)
        val connection = URL(base + path).openConnection() as HttpURLConnection
        connection.requestMethod = method
        connection.connectTimeout = TIMEOUT_MS
        connection.readTimeout = TIMEOUT_MS
        connection.setRequestProperty("Accept", "application/json")
        session.token?.let { connection.setRequestProperty("Authorization", "Bearer $it") }
        return connection
    }

    private fun readResponse(connection: HttpURLConnection): HttpResult {
        val status = connection.responseCode
        val stream = if (status >= 400) connection.errorStream else connection.inputStream
        val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        val json = parseJson(text)
        if (status == HttpURLConnection.HTTP_UNAUTHORIZED && session.token != null) session.clear()
        if (status >= 400) {
            val detail = (json as? JSONObject)?.optString("detail").orEmpty()
            throw ApiException(detail.ifBlank { "Algo salió mal. Inténtalo de nuevo." }, status)
        }
        return HttpResult(json, connection.getHeaderField(TOTAL_HEADER))
    }

    companion object {
        private const val TIMEOUT_MS = 10_000
        private const val TOTAL_HEADER = "X-Total-Count"
        /** La app siempre recuerda la sesión: los tokens nuevos duran 30 días, como al iniciar sesión. */
        private const val REMEMBER_SESSION = true

        fun passwordChangeBody(current: String, new: String): JSONObject =
            JSONObject().put("current_password", current).put("new_password", new).put("remember", REMEMBER_SESSION)

        fun emailCodeBody(code: String): JSONObject = JSONObject().put("code", code).put("remember", REMEMBER_SESSION)

        const val INVALID_SERVER_MESSAGE =
            "La dirección del servidor no es válida. Escríbela completa, por ejemplo http://10.0.2.2:8000."

        /** Revisa la dirección del servidor; devuelve el mensaje de error o null si sirve. */
        fun serverUrlError(url: String): String? {
            val parsed = try {
                URL(url.trim())
            } catch (error: MalformedURLException) {
                null
            }
            val valid = parsed != null && parsed.protocol in setOf("http", "https") && parsed.host.isNotBlank()
            return if (valid) null else INVALID_SERVER_MESSAGE
        }

        /** Total de la cabecera X-Total-Count; si falta o no es un número válido, usa [fallback]. */
        fun parseTotalCount(header: String?, fallback: Int): Int =
            header?.trim()?.toIntOrNull()?.takeIf { it >= 0 } ?: fallback

        fun parseJson(text: String): Any = try {
            if (text.isBlank()) JSONObject() else JSONTokener(text).nextValue()
        } catch (error: JSONException) {
            throw ApiException("Respuesta no válida del servidor")
        }

        fun buildQuery(vararg params: Pair<String, String?>): String {
            val parts = params.filter { !it.second.isNullOrBlank() }
                .map { (key, value) -> "$key=${URLEncoder.encode(value, "UTF-8")}" }
            return if (parts.isEmpty()) "" else parts.joinToString("&", prefix = "?")
        }
    }
}
