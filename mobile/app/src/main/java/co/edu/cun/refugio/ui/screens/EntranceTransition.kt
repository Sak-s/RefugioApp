package co.edu.cun.refugio.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import co.edu.cun.refugio.R
import co.edu.cun.refugio.data.ENTRANCE_MS
import co.edu.cun.refugio.data.ENTRANCE_REDUCED_MS
import co.edu.cun.refugio.data.Entrance
import co.edu.cun.refugio.data.LeafFrame
import co.edu.cun.refugio.data.Ripple
import co.edu.cun.refugio.data.leafFrame
import co.edu.cun.refugio.data.reducedLeafFrame
import co.edu.cun.refugio.ui.theme.RefugioColors
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private val LEAF_SIZE = 56.dp
private val RIPPLE_WIDTH = 150.dp
private val RIPPLE_HEIGHT = 34.dp

/**
 * Transición de entrada con la hoja del logo: cae con vaivén, forma ondas en el agua y se desliza
 * para revelar "Refugio". Un toque la salta; al terminar (o si algo falla) se llama [onDone] igual.
 */
@Composable
fun EntranceTransition(entrance: Entrance, onDone: () -> Unit) {
    val reduced = rememberReducedMotion()
    val finish by rememberUpdatedState(onDone)
    val time by rememberFrameTime()
    LaunchedEffect(Unit) {
        delay(if (reduced) ENTRANCE_REDUCED_MS else ENTRANCE_MS)
        finish()
    }
    val frame = if (reduced) reducedLeafFrame(time) else leafFrame(time)
    Box(
        Modifier
            .fillMaxSize()
            .background(lerp(RefugioColors.Background, RefugioColors.Mint, frame.mint))
            .clickable(remember { MutableInteractionSource() }, indication = null) { finish() }
            .semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = entrance.announcement
            },
        contentAlignment = Alignment.Center,
    ) {
        Ripples(frame.ripples)
        FallingLogo(frame)
    }
}

/** Ondas elípticas concéntricas donde cae la hoja. */
@Composable
private fun Ripples(ripples: List<Ripple>) {
    Canvas(Modifier.size(RIPPLE_WIDTH * 2, RIPPLE_HEIGHT * 2).padding(top = LEAF_SIZE / 2)) {
        ripples.forEach { ripple ->
            val size = Size(RIPPLE_WIDTH.toPx() * ripple.scale, RIPPLE_HEIGHT.toPx() * ripple.scale)
            drawOval(
                color = RefugioColors.TealAccent.copy(alpha = ripple.alpha),
                topLeft = Offset((this.size.width - size.width) / 2, (this.size.height - size.height) / 2),
                size = size,
                style = Stroke(width = 2.dp.toPx()),
            )
        }
    }
}

/** La hoja (en su caída) y el texto "Refugio", que al crecer empuja la hoja a la izquierda hasta formar el logo. */
@Composable
private fun FallingLogo(frame: LeafFrame) {
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val fallDistance: Dp = maxHeight / 2 + LEAF_SIZE
        Row(Modifier.graphicsLayer { alpha = frame.contentAlpha }, verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painterResource(R.drawable.ic_leaf),
                contentDescription = null,
                tint = RefugioColors.TealAccent,
                modifier = Modifier.size(LEAF_SIZE).graphicsLayer {
                    translationX = frame.swayDp.dp.toPx()
                    translationY = -frame.drop * fallDistance.toPx() + frame.bobDp.dp.toPx()
                    rotationZ = frame.rotation
                },
            )
            Text(
                "Refugio",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = RefugioColors.Text,
                modifier = Modifier.revealWidth(frame.reveal).padding(start = 12.dp),
            )
        }
    }
}

/** Muestra solo la fracción [fraction] del ancho, de izquierda a derecha. */
private fun Modifier.revealWidth(fraction: Float) = clipToBounds()
    .graphicsLayer { alpha = fraction }
    .layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        layout((placeable.width * fraction).roundToInt(), placeable.height) { placeable.place(0, 0) }
    }
