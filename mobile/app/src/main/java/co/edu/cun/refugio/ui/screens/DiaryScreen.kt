package co.edu.cun.refugio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import co.edu.cun.refugio.R
import co.edu.cun.refugio.data.DiaryEntry
import co.edu.cun.refugio.data.Mood
import co.edu.cun.refugio.ui.RefugioViewModel
import co.edu.cun.refugio.ui.theme.RefugioColors
import co.edu.cun.refugio.ui.theme.RefugioShapes
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Zona horaria con la que el servidor fecha las entradas del diario. */
private val DIARY_ZONE: ZoneId = ZoneId.of("America/Bogota")

private val TODAY_FORMAT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("es-CO"))

/** Posición del formulario en la lista: a él se lleva el foco desde el estado vacío. */
private const val FORM_ITEM_INDEX = 1

/** Texto de solo lectura con la fecha de la entrada, p. ej. "Hoy, 7 de diciembre de 2026". */
fun todayLabel(today: LocalDate = LocalDate.now(DIARY_ZONE)): String = "Hoy, ${today.format(TODAY_FORMAT)}"

/** Máximo del título, igual que la API (schemas.py). Evita el 422 en inglés del servidor (D-23). */
const val TITLE_MAX = 120

/** Valida una entrada del diario; devuelve el mensaje de error o null si está correcta. */
fun validateEntry(title: String, content: String): String? {
    return when {
        title.isBlank() -> "Ponle un título a tu entrada."
        title.trim().length > TITLE_MAX -> "El título puede tener máximo $TITLE_MAX caracteres."
        content.isBlank() -> "Escribe tu reflexión, aunque sea una frase."
        content.length > 5000 -> "La reflexión puede tener máximo 5000 caracteres."
        else -> null
    }
}

/** Qué muestra el historial: aún cargando, diario vacío, filtro sin resultados o la lista. */
enum class DiaryHistoryState { LOADING, EMPTY, NO_RESULTS, LIST }

fun diaryHistoryState(loaded: Boolean, total: Int, filtered: Boolean, shown: Int): DiaryHistoryState = when {
    !loaded -> DiaryHistoryState.LOADING
    total == 0 && !filtered -> DiaryHistoryState.EMPTY
    shown == 0 -> DiaryHistoryState.NO_RESULTS
    else -> DiaryHistoryState.LIST
}

@Composable
fun DiaryScreen(viewModel: RefugioViewModel, onSos: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var moodFilter by rememberSaveable { mutableStateOf<Mood?>(null) }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<DiaryEntry?>(null) }
    val listState = rememberLazyListState()
    val titleFocus = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    val clearFilters = {
        query = ""
        moodFilter = null
    }

    LaunchedEffect(query, moodFilter) {
        delay(300) // Espera a que la persona termine de escribir.
        viewModel.loadDiary(query, moodFilter)
    }
    val history = diaryHistoryState(viewModel.diaryLoaded, viewModel.entriesTotal, viewModel.diaryFiltered, viewModel.entries.size)

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 20.dp),
        state = listState,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader("Diario de descarga", onSos, "Desahógate, escribe y vuelve a tus reflexiones.")
            InfoBox("Lo que sientes merece un espacio. Escríbelo sin filtrar, a tu ritmo y sin juzgarte.")
        }
        item { EntryForm(viewModel, titleFocus) }
        if (history != DiaryHistoryState.EMPTY) {
            item {
                HistoryHeader(viewModel.entriesTotal, showFilters) {
                    if (showFilters) clearFilters()
                    showFilters = !showFilters
                }
                if (showFilters) {
                    DiaryFilters(query, moodFilter, { query = it }) { moodFilter = if (moodFilter == it) null else it }
                }
            }
        }
        historyItems(viewModel, history, onDelete = { toDelete = it }, onClearFilters = clearFilters) {
            scope.launch {
                listState.animateScrollToItem(FORM_ITEM_INDEX)
                titleFocus.requestFocus()
            }
        }
        item { Spacer(Modifier.size(24.dp)) }
    }

    toDelete?.let { entry ->
        ConfirmDialog(
            title = "¿Eliminar esta entrada?",
            message = "\"${entry.title}\" se borrará para siempre. Esta acción no se puede deshacer.",
            confirmLabel = "Eliminar",
            onConfirm = {
                viewModel.deleteEntry(entry)
                toDelete = null
            },
            onCancel = { toDelete = null },
        )
    }
}

private fun LazyListScope.historyItems(
    viewModel: RefugioViewModel,
    history: DiaryHistoryState,
    onDelete: (DiaryEntry) -> Unit,
    onClearFilters: () -> Unit,
    onWriteFirst: () -> Unit,
) {
    when (history) {
        DiaryHistoryState.LOADING -> Unit
        DiaryHistoryState.EMPTY -> item { EmptyDiary(onWriteFirst) }
        DiaryHistoryState.NO_RESULTS -> item { NoResults(onClearFilters) }
        DiaryHistoryState.LIST -> {
            items(viewModel.entries, key = { it.id }) { entry -> EntryCard(entry) { onDelete(entry) } }
            if (viewModel.hasMoreEntries) {
                item {
                    RefugioButton(
                        "Ver más", { viewModel.loadMoreEntries() }, Modifier.fillMaxWidth(),
                        variant = ButtonVariant.SECONDARY, enabled = !viewModel.loading,
                    )
                }
            }
        }
    }
}

@Composable
private fun EntryForm(viewModel: RefugioViewModel, titleFocus: FocusRequester) {
    var title by rememberSaveable { mutableStateOf("") }
    var content by rememberSaveable { mutableStateOf("") }
    var mood by rememberSaveable { mutableStateOf(Mood.NEUTRAL) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle("Nueva entrada")
        MutedText(todayLabel())
        OutlinedTextField(
            title, { title = it }, label = { Text("Título") }, singleLine = true,
            modifier = Modifier.fillMaxWidth().focusRequester(titleFocus),
        )
        Text("¿Cómo te sientes ahora?", style = MaterialTheme.typography.bodyLarge, color = RefugioColors.Text2)
        MoodSelector(mood) { mood = it }
        OutlinedTextField(
            content, { if (it.length <= 5000) content = it },
            label = { Text("Tu reflexión") },
            supportingText = { Text("${content.length} caracteres · No tiene que ser perfecto.") },
            modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp),
        )
        InfoBox("¿Por dónde empezar? ¿Qué momento de hoy quieres soltar y qué puedes dejar para mañana?", RefugioColors.Lavender)
        error?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = RefugioColors.SosText) }
        RefugioButton(
            "Guardar entrada",
            onClick = {
                error = validateEntry(title, content)
                if (error == null) {
                    viewModel.createEntry(title, mood, content) {
                        title = ""
                        content = ""
                        mood = Mood.NEUTRAL
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !viewModel.loading,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_lock), null, tint = RefugioColors.Muted, modifier = Modifier.size(16.dp))
            MutedText(" Tus entradas se guardan cifradas y solo tú puedes leerlas.")
        }
    }
}

@Composable
private fun HistoryHeader(total: Int, filtersOpen: Boolean, onToggleFilters: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        SectionTitle("Tus entradas ($total)", Modifier.weight(1f))
        RefugioButton(
            if (filtersOpen) "Cerrar filtros" else "Filtrar", onToggleFilters,
            variant = ButtonVariant.GHOST, size = ButtonSize.SMALL,
        )
    }
}

/** Búsqueda y filtro por ánimo. Usa el selector de ánimos con nombre, que cabe en la pantalla. */
@Composable
private fun DiaryFilters(query: String, mood: Mood?, onQuery: (String) -> Unit, onMood: (Mood) -> Unit) {
    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            query, onQuery, label = { Text("Buscar en tus entradas") }, singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        MutedText("Filtrar por ánimo (toca de nuevo para quitarlo):")
        MoodSelector(mood, onMood)
    }
}

@Composable
private fun EmptyDiary(onWriteFirst: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(RefugioColors.Mint, RefugioShapes.Card).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        MeditationIllustration()
        SectionTitle("Tu diario te espera")
        Text(
            "Escribir lo que sientes ayuda a soltarlo. Tu primera entrada puede ser una sola frase.",
            style = MaterialTheme.typography.bodyMedium,
            color = RefugioColors.Text2,
            textAlign = TextAlign.Center,
        )
        RefugioButton("Escribir mi primera entrada", onWriteFirst)
    }
}

@Composable
private fun NoResults(onClearFilters: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        MutedText("No hay entradas con esos filtros.")
        RefugioButton("Limpiar filtros", onClearFilters, variant = ButtonVariant.GHOST)
    }
}

/** Fondo de la etiqueta de ánimo, igual que en la web (.mood-1 … .mood-5). */
fun moodBackground(mood: Mood) = when (mood.level) {
    1 -> RefugioColors.SosBackground
    2 -> RefugioColors.Peach
    3 -> RefugioColors.CardLine
    4 -> RefugioColors.Sky
    else -> RefugioColors.Mint
}

@Composable
private fun EntryCard(entry: DiaryEntry, onDelete: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    RefugioCard {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(entry.date, color = RefugioColors.Muted, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                Text(
                    "${entry.mood.emoji} ${entry.mood.label}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = RefugioColors.Text2,
                    modifier = Modifier
                        .background(moodBackground(entry.mood), RefugioShapes.Pill)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
            Text(entry.title, style = MaterialTheme.typography.titleSmall, color = RefugioColors.Text)
            Text(
                entry.content,
                style = MaterialTheme.typography.bodyMedium,
                color = RefugioColors.Muted,
                maxLines = if (expanded) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RefugioButton(
                    if (expanded) "Ver menos" else "Leer entrada", { expanded = !expanded },
                    variant = ButtonVariant.GHOST, size = ButtonSize.SMALL,
                )
                RefugioButton("Eliminar", onDelete, variant = ButtonVariant.DANGER, size = ButtonSize.SMALL)
            }
        }
    }
}
