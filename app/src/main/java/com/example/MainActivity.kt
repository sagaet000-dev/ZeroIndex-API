package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.DeveloperApiScreen
import com.example.ui.screens.SettingsAboutScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.ZeroIndexTheme
import com.example.ui.viewmodel.DeveloperApiViewModel
import com.example.ui.viewmodel.ZeroIndexViewModel

private enum class AppDestination {
    SPLASH,
    CHAT,
    SETTINGS_ABOUT,
    DEVELOPER_API
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or ViewModel init
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            ZeroIndexApp()
        }
    }
}

@Composable
private fun ZeroIndexApp(
    viewModel: ZeroIndexViewModel = viewModel(),
    developerApiViewModel: DeveloperApiViewModel = viewModel()
) {
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    var destination by rememberSaveable { mutableStateOf(AppDestination.SPLASH) }

    ZeroIndexTheme(themeMode = themeMode) {
        Surface(modifier = Modifier.fillMaxSize()) {
            Crossfade(
                targetState = destination,
                animationSpec = tween(durationMillis = 280),
                label = "zero_index_navigation"
            ) { current ->
                when (current) {
                    AppDestination.SPLASH -> {
                        SplashScreen(
                            onFinished = { destination = AppDestination.CHAT }
                        )
                    }

                    AppDestination.CHAT -> {
                        ChatScreen(
                            viewModel = viewModel,
                            onOpenSettingsAbout = { destination = AppDestination.SETTINGS_ABOUT },
                            onOpenDeveloperApi = { destination = AppDestination.DEVELOPER_API }
                        )
                    }

                    AppDestination.SETTINGS_ABOUT -> {
                        SettingsAboutScreen(
                            currentThemeMode = themeMode,
                            onThemeModeSelected = { mode -> viewModel.setThemeMode(mode) },
                            onClearAllHistory = { viewModel.clearAllHistory() },
                            onOpenDeveloperApi = { destination = AppDestination.DEVELOPER_API },
                            onBack = { destination = AppDestination.CHAT }
                        )
                    }

                    AppDestination.DEVELOPER_API -> {
                        DeveloperApiScreen(
                            viewModel = developerApiViewModel,
                            onBack = { destination = AppDestination.CHAT }
                        )
                    }
                }
            }
        }
    }
}
