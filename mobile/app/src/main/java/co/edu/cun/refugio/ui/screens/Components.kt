package co.edu.cun.refugio.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import co.edu.cun.refugio.R
import co.edu.cun.refugio.data.Category
import co.edu.cun.refugio.data.Exercise
import co.edu.cun.refugio.data.Mood
import co.edu.cun.refugio.ui.theme.MoodEmojiSize
import co.edu.cun.refugio.ui.theme.RefugioColors
import co.edu.cun.refugio.ui.theme.RefugioShapes
import kotlinx.coroutines.delay

/** Las 4 variantes de botón de la web (.btn-primary, .btn-secondary, .btn-ghost, .btn-danger). */
enum class ButtonVariant { PRIMARY, SECONDARY, GHOST, DANGER }

/** Los 3 tamaños de botón de la web: pequeño 36, mediano 48 y grande 56. */
enum class ButtonSize(val height: Dp, val padding: Dp) { SMALL(36.dp, 16.dp), MEDIUM(48.dp, 24.dp), LARGE(56.dp, 28.dp) }

private fun variantColors(variant: ButtonVariant): Pair<Color, Color> = when (variant) {
    ButtonVariant.PRIMARY -> RefugioColors.Teal to RefugioColors.OnDark
    ButtonVariant.SECONDARY -> RefugioColors.Mint to RefugioColors.Teal
    ButtonVariant.GHOST -> Color.Transparent to RefugioColors.Text2
    ButtonVariant.DANGER -> RefugioColors.SosBackground to RefugioColors.SosText
}

/** Anillo de foco visible de 3 dp (teclado o lector de pantalla). */
fun Modifier.focusRing(focused: Boolean, shape: Shape = RefugioShapes.Pill): Modifier =
    if (focused) border(3.dp, RefugioColors.FocusRing, shape) else this

/** Único botón de la app: siempre píldora, texto visible en peso 700 y opacidad 0,55 si está deshabilitado. */
@Composable
fun RefugioButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: ButtonVariant = ButtonVariant.PRIMARY,
    size: ButtonSize = ButtonSize.MEDIUM,
    @DrawableRes icon: Int? = null,
    @DrawableRes trailingIcon: Int? = null,
    enabled: Boolean = true,
) {
    val (container, content) = variantColors(variant)
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(size.height).alpha(if (enabled) 1f else 0.55f).focusRing(focused),
        shape = RefugioShapes.Pill,
        colors = ButtonDefaults.buttonColors(container, content, container, content),
        border = if (variant == ButtonVariant.GHOST) BorderStroke(1.dp, RefugioColors.Line) else null,
        elevation = null,
        contentPadding = PaddingValues(horizontal = size.padding),
        interactionSource = interaction,
    ) {
        icon?.let { ButtonIcon(it, end = true) }
        val style = if (size == ButtonSize.SMALL) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge
        Text(text, style = style)
        trailingIcon?.let { ButtonIcon(it, end = false) }
    }
}

@Composable
private fun ButtonIcon(@DrawableRes icon: Int, end: Boolean) {
    val spacing = if (end) Modifier.padding(end = 8.dp) else Modifier.padding(start = 8.dp)
    Icon(painterResource(icon), contentDescription = null, modifier = spacing.size(18.dp))
}

/** Chip de filtro: píldora de 38 de alto; activo con fondo Mint, borde Teal y texto Teal. */
@Composable
fun RefugioChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    Box(
        Modifier
            .minimumInteractiveComponentSize()
            .height(38.dp)
            .focusRing(focused)
            .background(if (selected) RefugioColors.Mint else RefugioColors.Card, RefugioShapes.Pill)
            .border(1.dp, if (selected) RefugioColors.TealAccent else RefugioColors.Line, RefugioShapes.Pill)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = if (selected) RefugioColors.Teal else RefugioColors.Text2)
    }
}

/** Encabezado común: logo, título de la pantalla y botón SOS siempre visible. */
@Composable
fun ScreenHeader(title: String, onSos: () -> Unit, subtitle: String? = null) {
    Column(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_leaf), null, tint = RefugioColors.TealAccent, modifier = Modifier.size(24.dp))
            Text(" Refugio", style = MaterialTheme.typography.titleMedium, color = RefugioColors.Text2)
            Spacer(Modifier.weight(1f))
            RefugioButton("SOS", onSos, variant = ButtonVariant.DANGER, size = ButtonSize.SMALL, icon = R.drawable.ic_phone)
        }
        Spacer(Modifier.size(20.dp))
        Text(
            title,
            style = MaterialTheme.typography.headlineMedium,
            color = RefugioColors.Text,
            modifier = Modifier.semantics { heading() },
        )
        subtitle?.let {
            Text(it, style = MaterialTheme.typography.bodyLarge, color = RefugioColors.Muted, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

/** Título de sección (18/26, peso 700). */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = RefugioColors.Text,
        modifier = modifier.semantics { heading() },
    )
}

/** Texto secundario pequeño (14/20) en color atenuado. */
@Composable
fun MutedText(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = RefugioColors.Muted, modifier = modifier)
}

/** Selector de ánimo: emoji con su nombre visible debajo. [selected] nulo = ninguno elegido. */
@Composable
fun MoodSelector(selected: Mood?, onSelect: (Mood) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Mood.entries.forEach { mood ->
            MoodOption(mood, mood == selected, Modifier.weight(1f)) { onSelect(mood) }
        }
    }
}

@Composable
private fun MoodOption(mood: Mood, isSelected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .background(if (isSelected) RefugioColors.Mint else RefugioColors.Background, RefugioShapes.Block)
            .border(
                if (isSelected) 1.5.dp else 1.dp,
                if (isSelected) RefugioColors.TealAccent else RefugioColors.CardLine,
                RefugioShapes.Block,
            )
            .clickable(onClickLabel = mood.label, onClick = onClick)
            .padding(vertical = 10.dp),
    ) {
        Text(mood.emoji, fontSize = MoodEmojiSize)
        Text(
            mood.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = if (isSelected) RefugioColors.Teal else RefugioColors.Muted,
            maxLines = 1,
        )
    }
}

/** Color de texto de la categoría (etiquetas e iconos). */
fun categoryColor(category: Category): Color = when (category) {
    Category.RESPIRACION -> RefugioColors.SkyText
    Category.CALMA -> RefugioColors.Indigo
    Category.MOVIMIENTO -> RefugioColors.Orange
}

/** Color de fondo del símbolo de la categoría. */
fun categoryBackground(category: Category): Color = when (category) {
    Category.RESPIRACION -> RefugioColors.Sky
    Category.CALMA -> RefugioColors.Lavender
    Category.MOVIMIENTO -> RefugioColors.Peach
}

/** Icono de la categoría (viento, audífonos y estiramiento, de Figma). */
@DrawableRes
fun categoryIcon(category: Category): Int = when (category) {
    Category.RESPIRACION -> R.drawable.ic_category_breathing
    Category.CALMA -> R.drawable.ic_category_calm
    Category.MOVIMIENTO -> R.drawable.ic_category_movement
}

/** Tarjeta blanca del diseño: radio 24, borde suave y sin elevación. */
@Composable
fun RefugioCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Card(
        shape = RefugioShapes.Card,
        colors = CardDefaults.cardColors(containerColor = RefugioColors.Card),
        border = BorderStroke(1.dp, RefugioColors.CardLine),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier.fillMaxWidth(),
    ) { content() }
}

/** Cuadro con el icono de la categoría sobre su color de fondo. */
@Composable
fun CategoryBadge(category: Category) {
    Box(
        Modifier.size(44.dp).background(categoryBackground(category), RefugioShapes.Block),
        contentAlignment = Alignment.Center,
    ) { Icon(painterResource(categoryIcon(category)), null, tint = categoryColor(category), modifier = Modifier.size(22.dp)) }
}

@Composable
fun ExerciseCard(exercise: Exercise, onStart: () -> Unit, onFavorite: (() -> Unit)? = null) {
    RefugioCard {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CategoryBadge(exercise.category)
                Spacer(Modifier.weight(1f))
                Text(exercise.formatLabel, style = MaterialTheme.typography.labelSmall, color = RefugioColors.Muted)
                onFavorite?.let { FavoriteButton(exercise, it) }
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(exercise.title, style = MaterialTheme.typography.titleSmall, color = RefugioColors.Text)
                MutedText(exercise.description)
            }
            Row {
                Text(
                    exercise.category.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = categoryColor(exercise.category),
                )
                Text("  ·  ${exercise.durationMin} min", style = MaterialTheme.typography.labelSmall, color = RefugioColors.Muted)
            }
            RefugioButton(
                "Comenzar", onStart, Modifier.fillMaxWidth(),
                variant = ButtonVariant.SECONDARY, size = ButtonSize.SMALL, trailingIcon = R.drawable.ic_arrow_right,
            )
        }
    }
}

/** Botón ♥ de solo icono, con su descripción para lectores de pantalla. */
@Composable
private fun FavoriteButton(exercise: Exercise, onClick: () -> Unit) {
    val label = if (exercise.isFavorite) "Quitar de favoritos" else "Agregar a favoritos"
    IconButton(onClick = onClick) {
        Icon(
            painterResource(if (exercise.isFavorite) R.drawable.ic_heart_filled else R.drawable.ic_heart),
            contentDescription = label,
            tint = if (exercise.isFavorite) RefugioColors.FavoriteOn else RefugioColors.Muted,
        )
    }
}

@Composable
fun InfoBox(text: String, background: Color = RefugioColors.Mint) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = RefugioColors.Text2,
        modifier = Modifier.fillMaxWidth().background(background, RefugioShapes.Block).padding(16.dp),
    )
}

/** Único diálogo con el estilo de Refugio: fondo blanco, radio 24, título 20/28 y botón ×. Se cierra con atrás, × o tocando afuera. */
@Composable
fun RefugioDialog(
    title: String,
    onDismiss: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.padding(20.dp).fillMaxWidth()
                .background(RefugioColors.Card, RefugioShapes.Card)
                .padding(start = 24.dp, end = 12.dp, top = 12.dp, bottom = 24.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    color = RefugioColors.Text,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                IconButton(onClick = onDismiss, modifier = Modifier.semantics { contentDescription = "Cerrar" }) {
                    Text("×", style = MaterialTheme.typography.titleLarge, color = RefugioColors.Muted)
                }
            }
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content,
            )
            Row(
                Modifier.fillMaxWidth().padding(top = 20.dp, end = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                content = actions,
            )
        }
    }
}

/** Confirmación con el estilo propio. Si [danger], el botón de confirmar va en variante peligro. */
@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    danger: Boolean = true,
) {
    RefugioDialog(
        title = title,
        onDismiss = onCancel,
        actions = {
            RefugioButton("Cancelar", onCancel, Modifier.weight(1f), variant = ButtonVariant.GHOST)
            RefugioButton(
                confirmLabel, onConfirm, Modifier.weight(1f),
                variant = if (danger) ButtonVariant.DANGER else ButtonVariant.PRIMARY,
            )
        },
    ) { Text(message, style = MaterialTheme.typography.bodyLarge, color = RefugioColors.Text2) }
}

/** Aviso emergente: uno a la vez. Normal = fondo oscuro 3,2 s; error = fondo SOS 5 s. */
data class Notice(val text: String, val isError: Boolean = false) {
    val durationMs: Long get() = if (isError) 5_000L else 3_200L
}

@Composable
fun RefugioToast(notice: Notice?, onDone: () -> Unit, modifier: Modifier = Modifier) {
    notice ?: return
    LaunchedEffect(notice) {
        delay(notice.durationMs)
        onDone()
    }
    Text(
        notice.text,
        style = MaterialTheme.typography.bodyMedium,
        color = RefugioColors.OnDark,
        modifier = modifier
            .padding(16.dp)
            .background(if (notice.isError) RefugioColors.SosText else RefugioColors.Text, RefugioShapes.Block)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .semantics { liveRegion = if (notice.isError) LiveRegionMode.Assertive else LiveRegionMode.Polite },
    )
}
