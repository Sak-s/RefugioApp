package co.edu.cun.refugio.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import co.edu.cun.refugio.R
import co.edu.cun.refugio.data.quickTools
import co.edu.cun.refugio.ui.RefugioViewModel
import co.edu.cun.refugio.ui.Tab
import co.edu.cun.refugio.ui.theme.RefugioColors
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

@Composable
fun HomeScreen(viewModel: RefugioViewModel, onSos: () -> Unit) {
    val firstName = viewModel.userName.substringBefore(" ")
    val recommendation = viewModel.recommendation
    val tools = quickTools(viewModel.catalog)
    val revealed = rememberHomeReveal(viewModel)
    val still = rememberReducedMotion()
    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(Modifier.introStep(0, revealed, still)) {
                ScreenHeader(
                    title = "Hola, $firstName. ¿Cómo se siente tu mente hoy?",
                    subtitle = "Elige el estado que mejor te representa para personalizar tus recomendaciones.",
                    onSos = onSos,
                )
                MoodSelector(viewModel.selectedMood) { viewModel.selectMood(it) }
            }
        }
        if (recommendation == null) {
            item {
                RefugioButton(
                    "Iniciar ejercicio de respiración",
                    { tools.firstOrNull { it.breathingPattern == "4-7-8" }?.let { viewModel.playing = it } },
                    Modifier.introStep(1, revealed, still).padding(top = 8.dp),
                    trailingIcon = R.drawable.ic_arrow_right,
                )
            }
        } else {
            item { Box(Modifier.introStep(1, revealed, still)) { InfoBox("Te sugerimos: ${recommendation.reason}") } }
            items(recommendation.exercises, key = { "reco-${it.id}" }) { exercise ->
                Box(Modifier.introStep(2, revealed, still)) { ExerciseCard(exercise, onStart = { viewModel.playing = exercise }) }
            }
        }
        if (tools.isNotEmpty()) {
            item { SectionTitle("Herramientas de alivio rápido", Modifier.introStep(3, revealed, still).padding(top = 12.dp)) }
            items(tools, key = { "tool-${it.id}" }) { exercise ->
                Box(Modifier.introStep(4, revealed, still)) { ExerciseCard(exercise, onStart = { viewModel.playing = exercise }) }
            }
        }
        item { Box(Modifier.introStep(5, revealed, still)) { DiaryInvite { viewModel.tab = Tab.DIARY } } }
    }
}

/** Invitación al diario de descarga y aviso de que la app no reemplaza la ayuda profesional. */
@Composable
private fun DiaryInvite(onOpenDiary: () -> Unit) {
    Column(Modifier.padding(top = 12.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle("Diario de descarga")
        InfoBox("¿Qué está rondando por tu cabeza? Escríbelo sin filtros en tu diario privado.", RefugioColors.Lavender)
        RefugioButton("Escribir en mi diario", onOpenDiary, Modifier.fillMaxWidth(), icon = R.drawable.ic_lock)
        MutedText("Esta herramienta es para el bienestar diario y no reemplaza la ayuda profesional.")
    }
}

private const val HOME_DATA_WAIT_MS = 1500L
private const val INTRO_MS = 450
private const val INTRO_STAGGER_MS = 70
private val INTRO_OFFSET = 10.dp

/** Tras la transición, Inicio aparece cuando los datos cargaron o pasaron 1,5 s; si no, de una vez. */
@Composable
private fun rememberHomeReveal(viewModel: RefugioViewModel): Boolean {
    var revealed by remember { mutableStateOf(!viewModel.homeIntro) }
    LaunchedEffect(Unit) {
        if (revealed) return@LaunchedEffect
        snapshotFlow { viewModel.entrance }.first { it == null }
        withTimeoutOrNull(HOME_DATA_WAIT_MS) { snapshotFlow { viewModel.homeReady }.first { it } }
        revealed = true
        viewModel.finishHomeIntro()
    }
    return revealed
}

/** Fundido con un leve desplazamiento hacia arriba (0,45 s, 10 dp), en escalera de 70 ms por sección. */
@Composable
private fun Modifier.introStep(index: Int, revealed: Boolean, still: Boolean): Modifier {
    val spec = if (still) snap() else tween<Float>(INTRO_MS, delayMillis = index * INTRO_STAGGER_MS)
    val shown by animateFloatAsState(if (revealed) 1f else 0f, spec, label = "inicio")
    return graphicsLayer {
        alpha = shown
        translationY = (1 - shown) * INTRO_OFFSET.toPx()
    }
}
