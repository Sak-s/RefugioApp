package co.edu.cun.refugio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import co.edu.cun.refugio.data.Mood
import co.edu.cun.refugio.data.MoodLog
import co.edu.cun.refugio.data.countLabel
import co.edu.cun.refugio.ui.RefugioViewModel
import co.edu.cun.refugio.ui.theme.RefugioColors
import kotlin.math.roundToInt

/** Derechos de autor, sin nombres de integrantes. */
const val COPYRIGHT = "© 2026 Refugio. Todos los derechos reservados."

/** Resumen del historial de ánimo: cantidad, promedio y estado más cercano. */
fun moodSummary(history: List<MoodLog>): String {
    if (history.isEmpty()) return "Aún no hay registros. Elige cómo te sientes en Inicio."
    val average = history.map { it.level }.average()
    val closest = Mood.fromLevel(average.roundToInt())
    return "${countLabel(history.size, "registro", "registros")} · promedio ${"%.1f".format(average)} (${closest.label})"
}

@Composable
fun ProfileScreen(viewModel: RefugioViewModel, onSos: () -> Unit) {
    var confirmDelete by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { viewModel.refreshProfile() }

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader("Hola, ${viewModel.account?.name ?: viewModel.userName}", onSos, "Tu espacio personal")
            SectionTitle("Cómo te has sentido")
            MoodChart(viewModel.moodHistory)
            MutedText(moodSummary(viewModel.moodHistory))
        }
        item { SectionTitle("♥ Tus favoritos", Modifier.padding(top = 8.dp)) }
        if (viewModel.favorites.isEmpty()) {
            item { InfoBox("Marca con ♥ los ejercicios que mejor te funcionan para tenerlos aquí.") }
        }
        items(viewModel.favorites, key = { it.id }) { exercise ->
            ExerciseCard(exercise, onStart = { viewModel.playing = exercise }, onFavorite = { viewModel.toggleFavorite(exercise) })
        }
        item { AccountSection(viewModel) { confirmDelete = true } }
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "¿Eliminar tu cuenta?",
            message = "Se borrarán para siempre tu diario, tus registros de ánimo y tus favoritos. Esta acción no se puede deshacer.",
            confirmLabel = "Eliminar cuenta",
            onConfirm = {
                confirmDelete = false
                viewModel.deleteAccount()
            },
            onCancel = { confirmDelete = false },
        )
    }
}

@Composable
private fun MoodChart(history: List<MoodLog>) {
    Row(
        Modifier.fillMaxWidth().height(110.dp).padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        history.reversed().takeLast(20).forEach { log ->
            Box(
                Modifier
                    .width(12.dp)
                    .fillMaxHeight(log.level / 5f)
                    .background(RefugioColors.Teal, RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)),
            )
        }
    }
}
