package co.edu.cun.refugio.data

import android.content.Context
import android.content.SharedPreferences
import co.edu.cun.refugio.BuildConfig

/** Lo que [ApiClient] necesita de la sesión; permite probar el cliente en la JVM sin Android. */
interface Session {
    val token: String?
    val serverUrl: String
    fun save(token: String, name: String)
    fun clear()
}

/**
 * Guarda el token de sesión y la dirección del servidor en las preferencias privadas
 * de la app (solo accesibles por Refugio dentro del sandbox de Android).
 */
class SessionStore(context: Context) : Session {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("refugio_session", Context.MODE_PRIVATE)

    override val token: String? get() = prefs.getString(KEY_TOKEN, null)
    val userName: String get() = prefs.getString(KEY_NAME, "").orEmpty()
    val isLoggedIn: Boolean get() = token != null

    override var serverUrl: String
        get() = prefs.getString(KEY_SERVER, BuildConfig.DEFAULT_API_URL) ?: BuildConfig.DEFAULT_API_URL
        set(value) = prefs.edit().putString(KEY_SERVER, value.trim()).apply()

    override fun save(token: String, name: String) {
        prefs.edit().putString(KEY_TOKEN, token).putString(KEY_NAME, name).apply()
    }

    override fun clear() {
        prefs.edit().remove(KEY_TOKEN).remove(KEY_NAME).apply()
    }

    private companion object {
        const val KEY_TOKEN = "token"
        const val KEY_NAME = "name"
        const val KEY_SERVER = "server"
    }
}
