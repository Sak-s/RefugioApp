package co.edu.cun.refugio.data

import kotlin.math.PI
import kotlin.math.sin

/* Fotogramas de la transición de entrada con la hoja: dónde están la hoja, las ondas y el logo. */

/** Cómo se llegó: el anuncio para TalkBack cambia. */
enum class Entrance(val announcement: String) {
    LOGIN("Iniciando sesión…"),
    REGISTER("Creando tu espacio…"),
}

/** Duración total de la transición y de su versión con animaciones reducidas. */
const val ENTRANCE_MS = 2800L
const val ENTRANCE_REDUCED_MS = 700L

/** Onda elíptica en el agua: escala relativa y opacidad. */
data class Ripple(val scale: Float, val alpha: Float)

/**
 * Un fotograma. [drop]: 1 = hoja fuera de la pantalla, 0 = en el agua; [reveal]: cuánto se ve "Refugio";
 * [mint]: cuánto del fondo es Mint.
 */
data class LeafFrame(
    val drop: Float,
    val swayDp: Float,
    val bobDp: Float,
    val rotation: Float,
    val ripples: List<Ripple>,
    val reveal: Float,
    val mint: Float,
    val contentAlpha: Float,
)

private fun progress(timeMs: Long, startMs: Long, durationMs: Long): Float =
    ((timeMs - startMs).toFloat() / durationMs).coerceIn(0f, 1f)

private fun easeOut(t: Float) = 1 - (1 - t) * (1 - t)

private const val FALL_START = 200L
private const val FALL_MS = 1300L
private const val LAND = FALL_START + FALL_MS
private const val FLOAT_MS = 400L
private const val LOGO_START = 1900L
private const val LOGO_MS = 500L
private const val FADE_START = 2400L
private const val FADE_MS = 400L

/** Tres ondas que nacen al tocar el agua, una cada 150 ms, crecen y se desvanecen. */
fun ripplesAt(timeMs: Long): List<Ripple> = (0..2).mapNotNull { index ->
    val t = progress(timeMs, LAND + index * 150L, 900L)
    if (t <= 0f || t >= 1f) null else Ripple(0.3f + 1.5f * easeOut(t), 0.5f * (1 - t))
}

/** Fotograma de la transición completa (unos 2,8 s). */
fun leafFrame(timeMs: Long): LeafFrame {
    val fall = progress(timeMs, FALL_START, FALL_MS)
    val swing = sin(fall * 3 * PI).toFloat() * (1 - fall)
    val floating = progress(timeMs, LAND, FLOAT_MS)
    val fade = progress(timeMs, FADE_START, FADE_MS)
    return LeafFrame(
        drop = 1 - easeInOut(fall),
        swayDp = 28f * swing,
        bobDp = -3f * sin(floating * PI).toFloat(),
        rotation = 30f * swing,
        ripples = ripplesAt(timeMs),
        reveal = easeInOut(progress(timeMs, LOGO_START, LOGO_MS)),
        mint = progress(timeMs, 0L, 300L) * (1 - fade),
        contentAlpha = 1 - fade,
    )
}

/** Con animaciones reducidas: solo un fundido corto del logo completo, sin caída ni ondas. */
fun reducedLeafFrame(timeMs: Long): LeafFrame {
    val fadeIn = progress(timeMs, 0L, 250L)
    val fadeOut = progress(timeMs, ENTRANCE_REDUCED_MS - 250L, 250L)
    return LeafFrame(0f, 0f, 0f, 0f, emptyList(), reveal = 1f, mint = 0f, contentAlpha = fadeIn * (1 - fadeOut))
}
