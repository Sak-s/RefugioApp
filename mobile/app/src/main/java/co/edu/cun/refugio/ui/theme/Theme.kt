package co.edu.cun.refugio.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Tokens del diseño de Figma (mismos valores que web/css/styles.css; ver docs/diseno/tokens.md). */
object RefugioColors {
    val Background = Color(0xFFF8FAFC)
    val Card = Color.White
    val CardLine = Color(0xFFF1F5F9)
    val Line = Color(0xFFE2E8F0)
    val Text = Color(0xFF1E293B)
    val Text2 = Color(0xFF334155)
    val Muted = Color(0xFF64748B)
    val Teal = Color(0xFF0A7F74) // #0d9488 de Figma oscurecido para contraste AA con texto blanco.
    val TealAccent = Color(0xFF0D9488)
    val Mint = Color(0xFFE6F6F2)
    val Navy = Color(0xFF1E293B)
    val Sky = Color(0xFFE0F2FE)
    val SkyText = Color(0xFF1D4ED8)
    val Lavender = Color(0xFFECEFFD)
    val Indigo = Color(0xFF4F46E5)
    val Peach = Color(0xFFFFEDD5)
    val Orange = Color(0xFFC2410C)
    val SosBackground = Color(0xFFFFE4E6)
    val SosText = Color(0xFFBE123C)
    val FavoriteOn = Color(0xFFE11D48)
    val FocusRing = Color(0xFF5EEAD4) // Anillo de foco visible (teclado o lector de pantalla).
    val OnDark = Color.White
}

/** Radios del diseño: tarjetas 24, bloques internos 16, campos 12, botones y chips en píldora. */
object RefugioShapes {
    val Card = RoundedCornerShape(24.dp)
    val Block = RoundedCornerShape(16.dp)
    val Field = RoundedCornerShape(12.dp)
    val Pill = RoundedCornerShape(999.dp)
}

private val LightColors = lightColorScheme(
    primary = RefugioColors.Teal,
    onPrimary = Color.White,
    secondary = RefugioColors.Navy,
    onSecondary = Color.White,
    secondaryContainer = RefugioColors.Mint,
    onSecondaryContainer = RefugioColors.Teal,
    background = RefugioColors.Background,
    surface = RefugioColors.Card,
    surfaceVariant = RefugioColors.Background,
    onBackground = RefugioColors.Text,
    onSurface = RefugioColors.Text,
    onSurfaceVariant = RefugioColors.Muted,
    outline = RefugioColors.Line,
    outlineVariant = RefugioColors.CardLine,
    error = RefugioColors.SosText,
)

/** Escala tipográfica única (docs/diseno/tokens.md); fuera de ella solo van los emojis de ánimo. */
private val RefugioTypography = Typography(
    displaySmall = TextStyle(fontSize = 36.sp, lineHeight = 44.sp, fontWeight = FontWeight.ExtraBold),
    headlineMedium = TextStyle(fontSize = 28.sp, lineHeight = 36.sp, fontWeight = FontWeight.ExtraBold),
    titleLarge = TextStyle(fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.ExtraBold),
    titleMedium = TextStyle(fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold),
    titleSmall = TextStyle(fontSize = 18.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold),
    labelMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold),
    labelSmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold),
)

/** Tamaño de los emojis de ánimo: única excepción a la escala tipográfica. */
val MoodEmojiSize = 26.sp

private val RefugioMaterialShapes = Shapes(
    small = RefugioShapes.Field,
    medium = RefugioShapes.Block,
    large = RefugioShapes.Card,
)

@Composable
fun RefugioTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = RefugioTypography,
        shapes = RefugioMaterialShapes,
        content = content,
    )
}
