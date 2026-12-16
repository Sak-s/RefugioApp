package co.edu.cun.refugio.ui

import android.app.Application
import android.net.Uri
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import co.edu.cun.refugio.data.ApiClient
import co.edu.cun.refugio.data.ApiException
import co.edu.cun.refugio.data.Category
import co.edu.cun.refugio.data.DiaryEntry
import co.edu.cun.refugio.data.Entrance
import co.edu.cun.refugio.data.Exercise
import co.edu.cun.refugio.data.HelpLine
import co.edu.cun.refugio.data.Mood
import co.edu.cun.refugio.data.MoodLog
import co.edu.cun.refugio.data.Recommendation
import co.edu.cun.refugio.data.SessionStore
import co.edu.cun.refugio.data.User
import co.edu.cun.refugio.data.appendPage
import co.edu.cun.refugio.data.withFavorite
import co.edu.cun.refugio.ui.screens.Notice
import co.edu.cun.refugio.ui.screens.normalizePhone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONException
import java.io.IOException

private const val EXPORT_FAILED = "No pudimos guardar el archivo. Intenta de nuevo y elige otra carpeta."
private const val UNEXPECTED_RESPONSE =
    "El servidor respondió algo inesperado. Revisa que la dirección del servidor sea la de Refugio."

enum class Tab(val label: String, val icon: String) {
    HOME("Inicio", "🏠"),
    EXERCISES("Ejercicios", "🌬️"),
    DIARY("Diario", "📖"),
    PROFILE("Mi espacio", "👤"),
}

/** Estado de la app y acciones; las pantallas solo leen el estado y llaman métodos. */
class RefugioViewModel(application: Application) : AndroidViewModel(application) {
    val session = SessionStore(application)
    private val api = ApiClient(session)

    var loggedIn by mutableStateOf(session.isLoggedIn)
        private set
    var tab by mutableStateOf(Tab.HOME)
    var loading by mutableStateOf(false)
        private set
    /** Aviso emergente actual (uno a la vez). */
    var notice by mutableStateOf<Notice?>(null)

    var selectedMood by mutableStateOf<Mood?>(null)
        private set
    var recommendation by mutableStateOf<Recommendation?>(null)
        private set
    var exercises by mutableStateOf<List<Exercise>>(emptyList())
        private set
    /** Catálogo completo, sin los filtros de Ejercicios (para Inicio). */
    var catalog by mutableStateOf<List<Exercise>>(emptyList())
        private set
    var searchQuery by mutableStateOf("")
    var categoryFilter by mutableStateOf<Category?>(null)
    var maxDuration by mutableStateOf<Int?>(null)
    var favorites by mutableStateOf<List<Exercise>>(emptyList())
        private set
    var entries by mutableStateOf<List<DiaryEntry>>(emptyList())
        private set
    /** Total de entradas con los filtros actuales (cabecera X-Total-Count). */
    var entriesTotal by mutableIntStateOf(0)
        private set
    /** Ya llegó la primera página: evita mostrar el estado vacío mientras carga. */
    var diaryLoaded by mutableStateOf(false)
        private set
    private var diaryQuery by mutableStateOf("")
    private var diaryMood by mutableStateOf<Mood?>(null)
    var moodHistory by mutableStateOf<List<MoodLog>>(emptyList())
        private set
    var helpLines by mutableStateOf<List<HelpLine>>(emptyList())
        private set
    var playing by mutableStateOf<Exercise?>(null)
    /** Datos de la cuenta para "Tu cuenta" en Mi espacio (incluye teléfono y correo pendiente). */
    var account by mutableStateOf<User?>(null)
        private set
    /** Cuándo se envió el último código de correo (para la espera de 60 s de "Reenviar código"). */
    var codeSentAt by mutableStateOf<Long?>(null)
        private set
    private var pendingExport: String? = null
    /** Transición de la hojita en curso (solo justo después de iniciar sesión o crear cuenta). */
    var entrance by mutableStateOf<Entrance?>(null)
        private set
    /** Inicio debe entrar con fundido escalonado: solo al llegar desde la transición. */
    var homeIntro by mutableStateOf(false)
        private set

    val userName: String get() = session.userName
    val hasMoreEntries: Boolean get() = entries.size < entriesTotal
    val diaryFiltered: Boolean get() = diaryQuery.isNotBlank() || diaryMood != null
    /** Ya cargó lo que muestra Inicio (herramientas de alivio), para que no se vea "armándose". */
    val homeReady: Boolean get() = catalog.isNotEmpty()

    init {
        if (loggedIn) refreshAll()
    }

    fun login(email: String, password: String) = launchSafely {
        api.login(email.trim(), password)
        onSessionStarted(Entrance.LOGIN)
    }

    fun register(name: String, email: String, password: String) = launchSafely {
        api.register(name.trim(), email.trim(), password)
        onSessionStarted(Entrance.REGISTER)
    }

    fun logout() {
        session.clear()
        loggedIn = false
        tab = Tab.HOME
        account = null
        codeSentAt = null
    }

    fun deleteAccount() = launchSafely {
        api.deleteAccount()
        logout()
        notify("Tu cuenta y tus datos fueron eliminados")
    }

    fun updateServer(url: String) {
        val error = ApiClient.serverUrlError(url)
        if (error != null) return notify(error, isError = true)
        session.serverUrl = url
        notify("Servidor actualizado")
    }

    fun finishEntrance() {
        entrance = null
    }

    fun finishHomeIntro() {
        homeIntro = false
    }

    private fun onSessionStarted(kind: Entrance) {
        entrance = kind
        homeIntro = true
        loggedIn = true
        tab = Tab.HOME
        refreshAll()
    }

    fun selectMood(mood: Mood) = launchSafely {
        selectedMood = mood
        api.logMood(mood)
        recommendation = api.recommendations(mood)
    }

    fun searchExercises() = launchSafely {
        exercises = api.exercises(searchQuery, categoryFilter?.key, maxDuration)
    }

    /** Aplica el valor pedido (no lo invierte): dos toques rápidos no desincronizan con el servidor (D-22). */
    fun toggleFavorite(exercise: Exercise) = launchSafely {
        val favorite = !exercise.isFavorite
        api.setFavorite(exercise.id, favorite)
        exercises = withFavorite(exercises, exercise.id, favorite)
        catalog = withFavorite(catalog, exercise.id, favorite)
        favorites = api.favorites()
    }

    fun finishExercise(exercise: Exercise) = launchSafely {
        api.completeExercise(exercise.id)
        playing = null
        notify("¡Bien hecho! Ejercicio registrado")
    }

    /** Carga las 5 entradas más recientes con estos filtros. */
    fun loadDiary(query: String = "", mood: Mood? = null) = launchSafely {
        diaryQuery = query
        diaryMood = mood
        reloadDiary()
    }

    /** "Ver más": trae las 5 siguientes con los mismos filtros. */
    fun loadMoreEntries() = launchSafely {
        val page = api.diaryPage(diaryQuery, diaryMood, offset = entries.size)
        entries = appendPage(entries, page.items)
        entriesTotal = page.total
    }

    fun createEntry(title: String, mood: Mood, content: String, onSaved: () -> Unit) = launchSafely {
        api.createEntry(title.trim(), mood, content.trim())
        reloadDiary()
        notify("Entrada guardada")
        onSaved()
    }

    fun deleteEntry(entry: DiaryEntry) = launchSafely {
        api.deleteEntry(entry.id)
        entries = entries.filterNot { it.id == entry.id }
        entriesTotal = (entriesTotal - 1).coerceAtLeast(0)
        notify("Entrada eliminada")
    }

    private suspend fun reloadDiary() {
        val page = api.diaryPage(diaryQuery, diaryMood, offset = 0)
        entries = page.items
        entriesTotal = page.total
        diaryLoaded = true
    }

    fun loadHelpLines() = launchSafely {
        helpLines = api.helpLines()
    }

    fun refreshProfile() = launchSafely {
        account = api.me()
        favorites = api.favorites()
        moodHistory = api.moodHistory()
    }

    fun saveProfile(name: String, phone: String) = launchSafely {
        account = api.updateProfile(name.trim(), normalizePhone(phone))
        notify("Tus datos se guardaron")
    }

    fun changePassword(current: String, new: String, onDone: () -> Unit) = launchSafely {
        account = api.changePassword(current, new)
        onDone()
        notify("Contraseña actualizada. Cerramos tus otras sesiones.")
    }

    fun requestEmailChange(newEmail: String, password: String, onSent: () -> Unit) = launchSafely {
        val message = api.requestEmailChange(newEmail.trim(), password)
        codeSentAt = SystemClock.elapsedRealtime()
        account = api.me()
        onSent()
        notify(message.ifBlank { "Te enviamos un código de 6 dígitos al correo nuevo." })
    }

    fun verifyEmailChange(code: String, onDone: () -> Unit) = launchSafely {
        account = api.verifyEmailChange(code.trim())
        codeSentAt = null
        onDone()
        notify("Tu correo ahora es ${account?.email}. Cerramos tus otras sesiones.")
    }

    fun resendEmailCode() = launchSafely {
        val message = api.resendEmailCode()
        codeSentAt = SystemClock.elapsedRealtime()
        notify(message.ifBlank { "Te enviamos un código nuevo." })
    }

    fun cancelEmailChange(onDone: () -> Unit) = launchSafely {
        api.cancelEmailChange()
        codeSentAt = null
        account = api.me()
        onDone()
        notify("Cancelamos el cambio de correo")
    }

    /** Pide los datos a la API y, cuando llegan, [onReady] abre el selector para guardarlos. */
    fun exportData(onReady: () -> Unit) = launchSafely {
        pendingExport = api.exportData()
        onReady()
    }

    /** Escribe el JSON en el archivo que eligió la persona (Storage Access Framework, sin permisos). */
    fun saveExport(uri: Uri?) = launchSafely {
        val json = pendingExport ?: return@launchSafely
        pendingExport = null
        if (uri == null) return@launchSafely
        val saved = withContext(Dispatchers.IO) { writeText(uri, json) }
        if (saved) notify("Tus datos se guardaron en el archivo") else notify(EXPORT_FAILED, isError = true)
    }

    private fun writeText(uri: Uri, text: String): Boolean = try {
        getApplication<Application>().contentResolver.openOutputStream(uri)?.use {
            it.write(text.toByteArray(Charsets.UTF_8))
            true
        } ?: false
    } catch (error: IOException) {
        false
    }

    fun notify(text: String, isError: Boolean = false) {
        notice = Notice(text, isError)
    }

    private fun refreshAll() {
        launchSafely { catalog = api.exercises() }
        searchExercises()
        loadDiary()
        refreshProfile()
    }

    /** Ejecuta una acción mostrando el estado de carga y un mensaje claro si falla. */
    private fun launchSafely(action: suspend () -> Unit) {
        viewModelScope.launch {
            loading = true
            try {
                action()
            } catch (error: ApiException) {
                notify(error.message ?: "Algo salió mal. Inténtalo de nuevo.", isError = true)
                if (error.status == 401) logout()
            } catch (error: JSONException) {
                notify(UNEXPECTED_RESPONSE, isError = true) // Respuesta con otra forma: no cerrar la app (D-21).
            } catch (error: ClassCastException) {
                notify(UNEXPECTED_RESPONSE, isError = true)
            } finally {
                loading = false
            }
        }
    }
}
