package co.edu.cun.refugio.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import co.edu.cun.refugio.data.Category
import co.edu.cun.refugio.data.countLabel
import co.edu.cun.refugio.ui.RefugioViewModel
import kotlinx.coroutines.delay

private val DURATIONS = listOf(null to "Cualquier duración", 3 to "≤ 3 min", 5 to "≤ 5 min", 10 to "≤ 10 min")

@Composable
fun ExercisesScreen(viewModel: RefugioViewModel, onSos: () -> Unit) {
    LaunchedEffect(viewModel.searchQuery, viewModel.categoryFilter, viewModel.maxDuration) {
        delay(300) // Espera a que la persona termine de escribir.
        viewModel.searchExercises()
    }
    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader("Un momento para volver a ti", onSos, "Respiración, calma y movimiento suave, a tu ritmo.")
            OutlinedTextField(
                value = viewModel.searchQuery,
                onValueChange = { viewModel.searchQuery = it },
                label = { Text("Buscar un ejercicio, por ejemplo: respiración") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            ExerciseFilters(viewModel)
            MutedText(countLabel(viewModel.exercises.size, "ejercicio para explorar", "ejercicios para explorar"))
        }
        if (viewModel.exercises.isEmpty() && !viewModel.loading) {
            item { InfoBox("No encontramos ejercicios con esos filtros. Prueba con otra palabra.") }
        }
        items(viewModel.exercises, key = { it.id }) { exercise ->
            ExerciseCard(
                exercise = exercise,
                onStart = { viewModel.playing = exercise },
                onFavorite = { viewModel.toggleFavorite(exercise) },
            )
        }
        item { InfoBox("No hay una forma perfecta de hacerlo. Respeta tus límites.") }
    }
}

/** Chips de categoría y de duración, con desplazamiento horizontal para que ninguno quede fuera de la pantalla. */
@Composable
private fun ExerciseFilters(viewModel: RefugioViewModel) {
    Row(
        Modifier.horizontalScroll(rememberScrollState()).padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        RefugioChip("Todos", viewModel.categoryFilter == null) { viewModel.categoryFilter = null }
        Category.entries.forEach { category ->
            RefugioChip(category.label, viewModel.categoryFilter == category) { viewModel.categoryFilter = category }
        }
    }
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        DURATIONS.forEach { (minutes, label) ->
            RefugioChip(label, viewModel.maxDuration == minutes) { viewModel.maxDuration = minutes }
        }
    }
}
