package co.edu.cun.refugio.ui.screens

import android.provider.Settings
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.RenderVectorGroup
import androidx.compose.ui.graphics.vector.VectorConfig
import androidx.compose.ui.graphics.vector.VectorProperty
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import co.edu.cun.refugio.R
import co.edu.cun.refugio.data.BREATH_RIGS
import co.edu.cun.refugio.data.BreathPhase
import co.edu.cun.refugio.data.Guide
import co.edu.cun.refugio.data.Pose
import co.edu.cun.refugio.data.breathMomentAt
import co.edu.cun.refugio.data.guidePoses

private val GUIDE_DRAWABLES = mapOf(
    Guide.RESPIRACION to R.drawable.guide_respiracion,
    Guide.ABDOMINAL to R.drawable.guide_abdominal,
    Guide.CUELLO to R.drawable.guide_cuello,
    Guide.HOMBROS to R.drawable.guide_hombros,
    Guide.BRAZOS to R.drawable.guide_brazos,
    Guide.TORSO to R.drawable.guide_torso,
    Guide.TOBILLOS to R.drawable.guide_tobillos,
    Guide.CAMINAR to R.drawable.guide_caminar,
    Guide.RECORRIDO to R.drawable.guide_recorrido,
    Guide.SENTIDOS to R.drawable.guide_sentidos,
)

/** True si el sistema tiene las animaciones desactivadas (escala del animador en 0). */
@Composable
fun rememberReducedMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember { Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
}

/** Milisegundos desde que se mostró el composable, actualizados en cada fotograma. */
@Composable
fun rememberFrameTime(): State<Long> = produceState(0L) {
    val start = withFrameMillis { it }
    while (true) {
        withFrameMillis { value = it - start }
    }
}

/** Aplica una [Pose] a la parte del vector con ese nombre: suma rotación y traslación, multiplica escala y opacidad. */
private class PoseConfig(private val pose: Pose) : VectorConfig {
    @Suppress("UNCHECKED_CAST")
    override fun <T> getOrDefault(property: VectorProperty<T>, defaultValue: T): T {
        val value = defaultValue as? Float ?: return defaultValue
        val result = when (property) {
            VectorProperty.Rotation -> value + pose.rotation
            VectorProperty.TranslateX -> value + pose.translateX
            VectorProperty.TranslateY -> value + pose.translateY
            VectorProperty.ScaleX -> value * pose.scaleX
            VectorProperty.ScaleY -> value * pose.scaleY
            VectorProperty.FillAlpha, VectorProperty.StrokeAlpha -> value * pose.alpha
            else -> value
        }
        return result as T
    }
}

/**
 * Guía visual animada, decorativa: la instrucción es el texto del paso. Con [phases], las guías de
 * respiración siguen la fase del círculo; con animaciones reducidas queda fija.
 */
@Composable
fun GuideIllustration(
    guide: Guide,
    modifier: Modifier = Modifier,
    time: State<Long> = rememberFrameTime(),
    phases: List<BreathPhase> = emptyList(),
) {
    val still = rememberReducedMotion()
    // Cada guía con su propio pintor: si se reutilizara, Compose mezclaría las partes del dibujo anterior.
    key(guide) {
        val now = if (still) 0L else time.value
        val breath = phases.takeIf { !still && it.isNotEmpty() && guide in BREATH_RIGS }?.let { breathMomentAt(it, now) }
        AnimatedVector(GUIDE_DRAWABLES.getValue(guide), guidePoses(guide, now, breath), modifier)
    }
}

/** Dibuja el vector aplicando a cada parte nombrada su pose. */
@Composable
private fun AnimatedVector(@DrawableRes drawable: Int, poses: Map<String, Pose>, modifier: Modifier) {
    val image = ImageVector.vectorResource(drawable)
    val configs = poses.mapValues { PoseConfig(it.value) }
    val painter = rememberVectorPainter(
        defaultWidth = image.defaultWidth,
        defaultHeight = image.defaultHeight,
        viewportWidth = image.viewportWidth,
        viewportHeight = image.viewportHeight,
        name = image.name,
        tintColor = Color.Unspecified,
        tintBlendMode = BlendMode.SrcIn,
        autoMirror = false,
    ) { _, _ -> RenderVectorGroup(image.root, configs) }
    Image(
        painter,
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier.fillMaxWidth().heightIn(max = 220.dp),
    )
}

/** Ilustración de meditación: la guía "respiracion" respirando en un ciclo de 8 s (acceso y diario vacío). */
@Composable
fun MeditationIllustration(modifier: Modifier = Modifier) {
    GuideIllustration(Guide.RESPIRACION, modifier)
}
