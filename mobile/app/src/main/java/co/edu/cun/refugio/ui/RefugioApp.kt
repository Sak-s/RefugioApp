package co.edu.cun.refugio.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import co.edu.cun.refugio.ui.screens.AuthScreen
import co.edu.cun.refugio.ui.screens.DiaryScreen
import co.edu.cun.refugio.ui.screens.EntranceTransition
import co.edu.cun.refugio.ui.screens.ExercisesScreen
import co.edu.cun.refugio.ui.screens.HomeScreen
import co.edu.cun.refugio.ui.screens.PlayerDialog
import co.edu.cun.refugio.ui.screens.ProfileScreen
import co.edu.cun.refugio.ui.screens.RefugioToast
import co.edu.cun.refugio.ui.screens.SosDialog
import co.edu.cun.refugio.ui.theme.RefugioColors

@Composable
fun RefugioApp(viewModel: RefugioViewModel) {
    var showSos by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        MainScaffold(viewModel) {
            showSos = true
            viewModel.loadHelpLines()
        }
        viewModel.entrance?.let { EntranceTransition(it, viewModel::finishEntrance) }
    }

    if (showSos) SosDialog(viewModel.helpLines) { showSos = false }
    viewModel.playing?.let { exercise ->
        PlayerDialog(
            exercise = exercise,
            onFinish = { viewModel.finishExercise(exercise) },
            onDismiss = { viewModel.playing = null },
        )
    }
}

@Composable
private fun MainScaffold(viewModel: RefugioViewModel, onSos: () -> Unit) {
    Scaffold(
        containerColor = RefugioColors.Background,
        bottomBar = { if (viewModel.loggedIn) BottomBar(viewModel) },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            if (!viewModel.loggedIn) {
                AuthScreen(viewModel, onSos)
            } else {
                when (viewModel.tab) {
                    Tab.HOME -> HomeScreen(viewModel, onSos)
                    Tab.EXERCISES -> ExercisesScreen(viewModel, onSos)
                    Tab.DIARY -> DiaryScreen(viewModel, onSos)
                    Tab.PROFILE -> ProfileScreen(viewModel, onSos)
                }
            }
            if (viewModel.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            RefugioToast(viewModel.notice, { viewModel.notice = null }, Modifier.align(Alignment.BottomCenter))
        }
    }
}

@Composable
private fun BottomBar(viewModel: RefugioViewModel) {
    NavigationBar(containerColor = RefugioColors.Card) {
        Tab.entries.forEach { tab ->
            NavigationBarItem(
                selected = viewModel.tab == tab,
                onClick = { viewModel.tab = tab },
                icon = { Text(tab.icon, style = MaterialTheme.typography.titleMedium) },
                label = { Text(tab.label) },
            )
        }
    }
}
