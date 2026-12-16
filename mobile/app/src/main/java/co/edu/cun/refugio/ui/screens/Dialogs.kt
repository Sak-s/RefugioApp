package co.edu.cun.refugio.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import co.edu.cun.refugio.R
import co.edu.cun.refugio.data.BreathPhase
import co.edu.cun.refugio.data.Exercise
import co.edu.cun.refugio.data.HelpLine
import co.edu.cun.refugio.data.PlayerPosition
import co.edu.cun.refugio.data.breathMomentAt
import co.edu.cun.refugio.data.clarifyStep
import co.edu.cun.refugio.data.formatClock
import co.edu.cun.refugio.data.fullness
import co.edu.cun.refugio.data.guidesFor
import co.edu.cun.refugio.data.parseBreathingPattern
import co.edu.cun.refugio.data.phaseInstruction
import co.edu.cun.refugio.data.planDurations
import co.edu.cun.refugio.data.positionAt
import co.edu.cun.refugio.data.secondsWord
import co.edu.cun.refugio.ui.theme.RefugioColors
import co.edu.cun.refugio.ui.theme.RefugioShapes

private val FALLBACK_LINES = listOf(
    HelpLine("Línea 106 · Salud mental", "106", "Orientación en salud mental, gratuita y confidencial, 24/7."),
    HelpLine("Línea de emergencias", "123", "Si tú u otra persona están en peligro inmediato."),
)

private const val CIRCLE_SMALL = 0.6f

/** Botón SOS: líneas de ayuda con acceso directo a la llamada. */
@Composable
fun SosDialog(lines: List<HelpLine>, onDismiss: () -> Unit) {
    val context = LocalContext.current
    RefugioDialog(
        title = "¿Necesitas ayuda ahora?",
        onDismiss = onDismiss,
        actions = { RefugioButton("Cerrar", onDismiss, Modifier.weight(1f), variant = ButtonVariant.GHOST) },
    ) {
        Text(
            "No estás solo. Si sientes que estás en riesgo, comunícate con una línea de atención.",
            style = MaterialTheme.typography.bodyLarge,
            color = RefugioColors.Text2,
        )
        lines.ifEmpty { FALLBACK_LINES }.forEach { line ->
            Column(
                Modifier.fillMaxWidth().background(RefugioColors.Background, RefugioShapes.Block).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(line.name, style = MaterialTheme.typography.titleSmall, color = RefugioColors.Text)
                MutedText(line.description)
                RefugioButton(
                    "Llamar al ${line.number}",
                    { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${line.number}"))) },
                    Modifier.fillMaxWidth(),
                    variant = ButtonVariant.DANGER,
                    icon = R.drawable.ic_phone,
                )
            }
        }
        MutedText("Refugio es una herramienta de bienestar y no reemplaza la ayuda profesional.")
    }
}

/** Reproductor: guía animada, cuenta regresiva por paso, barra de avance, tiempo total y círculo de respiración si hay patrón. */
@Composable
fun PlayerDialog(exercise: Exercise, onFinish: () -> Unit, onDismiss: () -> Unit) {
    val plan = remember(exercise.id) { planDurations(exercise.steps, exercise.durationMin * 60) }
    val steps = remember(exercise.id) { exercise.steps.map(::clarifyStep) }
    val guides = remember(exercise.id) { guidesFor(exercise.steps, exercise.category) }
    val phases = remember(exercise.id) { exercise.breathingPattern?.let(::parseBreathingPattern).orEmpty() }
    // Un solo reloj para el círculo, la guía y la cuenta de pasos, así no se desfasan.
    val time = rememberFrameTime()
    val elapsed by remember(exercise.id) { derivedStateOf { (time.value / 1000).toInt().coerceAtMost(plan.sum()) } }

    RefugioDialog(
        title = exercise.title,
        onDismiss = onDismiss,
        actions = {
            RefugioButton("Salir", onDismiss, variant = ButtonVariant.GHOST)
            RefugioButton("Terminé", onFinish, Modifier.weight(1f))
        },
    ) {
        MutedText(exercise.description)
        if (phases.isNotEmpty()) BreathingCircle(phases, time)
        if (steps.isNotEmpty()) {
            val position = positionAt(plan, elapsed)
            GuideIllustration(guides[position.step], time = time, phases = phases)
            StepCountdown(position, steps)
            StepList(steps, position.step)
        }
        MutedText("A tu ritmo, sin exigencias. Cuando acabes, toca «Terminé» para registrarlo.")
    }
}

/** Paso actual: "PASO 1 DE 4", su texto, los segundos que faltan, la barra de avance y el tiempo total restante. */
@Composable
private fun StepCountdown(position: PlayerPosition, steps: List<String>) {
    Column(
        Modifier.fillMaxWidth().background(RefugioColors.Background, RefugioShapes.Block).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            "PASO ${position.step + 1} DE ${steps.size}",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = RefugioColors.Teal,
        )
        Text(steps[position.step], style = MaterialTheme.typography.titleSmall, color = RefugioColors.Text, textAlign = TextAlign.Center)
        Text("${position.stepRemaining}", style = MaterialTheme.typography.displaySmall, color = RefugioColors.Text)
        Text(secondsWord(position.stepRemaining), style = MaterialTheme.typography.labelSmall, color = RefugioColors.Muted)
        LinearProgressIndicator(
            progress = { position.progress },
            modifier = Modifier.fillMaxWidth().height(8.dp),
            color = RefugioColors.TealAccent,
            trackColor = RefugioColors.Mint,
        )
        MutedText(if (position.finished) "¡Terminaste! Buen trabajo." else "Tiempo total restante: ${formatClock(position.totalRemaining)}")
    }
}

/** Lista numerada de pasos con el actual resaltado en Teal. */
@Composable
private fun StepList(steps: List<String>, current: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        steps.forEachIndexed { index, step ->
            val isCurrent = index == current
            Text(
                "${index + 1}. $step",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                color = if (isCurrent) RefugioColors.Teal else RefugioColors.Text2,
            )
        }
    }
}

/** Círculo que crece al inhalar y se encoge al exhalar, con los segundos de la fase dentro y su instrucción debajo. */
@Composable
private fun BreathingCircle(phases: List<BreathPhase>, time: State<Long>) {
    val moment = breathMomentAt(phases, time.value)
    val scale = CIRCLE_SMALL + (1 - CIRCLE_SMALL) * fullness(moment)
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(170.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.size(170.dp).scale(scale).background(RefugioColors.Mint, CircleShape))
            Text("${moment.secondsLeft}", style = MaterialTheme.typography.displaySmall, color = RefugioColors.Teal)
        }
        Text(
            phaseInstruction(phases[moment.phaseIndex]),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            color = RefugioColors.Text2,
        )
    }
}
