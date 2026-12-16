package co.edu.cun.refugio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import co.edu.cun.refugio.ui.RefugioApp
import co.edu.cun.refugio.ui.RefugioViewModel
import co.edu.cun.refugio.ui.theme.RefugioTheme

class MainActivity : ComponentActivity() {
    private val viewModel: RefugioViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            RefugioTheme {
                RefugioApp(viewModel)
            }
        }
    }
}
