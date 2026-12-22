package be.ap.nowaste

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import be.ap.nowaste.data.settings.ThemeMode
import be.ap.nowaste.ui.navigation.AppViewModel
import be.ap.nowaste.ui.navigation.NoWasteApp
import be.ap.nowaste.ui.theme.NoWasteTheme

class MainActivity : ComponentActivity() {
    companion object {
        /** Set by the pickup reminder: open the Orders tab, where the pickup code is. */
        const val EXTRA_OPEN_ORDERS = "openOrders"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val appViewModel: AppViewModel = viewModel()
            val themeMode by appViewModel.themeMode.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            // The status bar icons follow the theme of the app, not the one of the phone
            LaunchedEffect(darkTheme) {
                val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            NoWasteTheme(darkTheme = darkTheme) {
                // Surface sets the theme's text color, so screens without a Scaffold (login, register) are readable in dark mode
                Surface(modifier = Modifier.fillMaxSize()) {
                    NoWasteApp(appViewModel)
                }
            }
        }
    }
}
