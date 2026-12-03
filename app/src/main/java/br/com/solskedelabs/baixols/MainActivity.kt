package br.com.solskedelabs.baixols

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.solskedelabs.baixols.core.design.BaiXolsTheme
import br.com.solskedelabs.baixols.domain.repository.UserSettings
import br.com.solskedelabs.baixols.feature.home.HomeViewModel
import br.com.solskedelabs.baixols.navigation.BaiXolsAppShell

class MainActivity : ComponentActivity() {

    private var pendingSharedText by mutableStateOf<String?>(null)

    private val homeViewModel: HomeViewModel by lazy {
        val app = application as BaiXolsApp
        ViewModelProvider(
            this,
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return HomeViewModel(app.container) as T
                }
            },
        )[HomeViewModel::class.java]
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        captureShareIntent(intent)

        val app = application as BaiXolsApp
        setContent {
            val settings by app.container.settingsRepository.settings.collectAsStateWithLifecycle(
                initialValue = UserSettings()
            )
            BaiXolsTheme(
                themeMode = settings.themeMode,
                language = settings.language,
            ) {
                BaiXolsAppShell(
                    container = app.container,
                    homeViewModel = homeViewModel,
                    incomingSharedText = pendingSharedText,
                    onConsumedSharedText = { pendingSharedText = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureShareIntent(intent)
    }

    private fun captureShareIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val shared = intent.getStringExtra(Intent.EXTRA_TEXT)
                ?: intent.getStringExtra(Intent.EXTRA_SUBJECT)
            if (!shared.isNullOrBlank()) {
                pendingSharedText = shared
            }
        }
    }
}
