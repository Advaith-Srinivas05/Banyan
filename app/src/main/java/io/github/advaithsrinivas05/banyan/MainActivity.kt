package io.github.advaithsrinivas05.banyan

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation3.runtime.NavKey
import dagger.hilt.android.AndroidEntryPoint
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.ThemeMode
import io.github.advaithsrinivas05.banyan.data.repo.PhoneSync
import io.github.advaithsrinivas05.banyan.ui.nav.AppShell
import io.github.advaithsrinivas05.banyan.ui.nav.OverdueRoute
import io.github.advaithsrinivas05.banyan.ui.nav.PersonRoute
import io.github.advaithsrinivas05.banyan.ui.nav.UpcomingRoute
import io.github.advaithsrinivas05.banyan.ui.theme.BanyanTheme
import io.github.advaithsrinivas05.banyan.work.Reminders
import javax.inject.Inject
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var settings: AppSettings

    @Inject lateinit var phoneSync: PhoneSync

    // Set when a notification opens the app; the shell opens that screen once.
    private var openRoute by mutableStateOf<NavKey?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) openRoute = intent.route()
        setContent {
            val mode by settings.themeMode.collectAsStateWithLifecycle()
            val colors by settings.themeColors.collectAsStateWithLifecycle()
            val black by settings.pureBlack.collectAsStateWithLifecycle()
            val dark =
                when (mode) {
                    ThemeMode.SYSTEM -> isSystemInDarkTheme()
                    ThemeMode.LIGHT -> false
                    ThemeMode.DARK -> true
                }
            // Status icons follow the app's theme; AppShell switches them to light on the edit page.
            DisposableEffect(dark) {
                enableEdgeToEdge(
                    SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                    SystemBarStyle.auto(LIGHT_SCRIM, DARK_SCRIM) { dark }
                )
                onDispose {}
            }
            BanyanTheme(darkTheme = dark, colors = colors, pureBlack = black) {
                // The window colour shows before the first frame and comes from the phone's dark mode; match the theme.
                val page = MaterialTheme.colorScheme.background
                LaunchedEffect(page) { window.setBackgroundDrawable(ColorDrawable(page.toArgb())) }
                AppShell(openRoute = openRoute, onRouteOpened = { openRoute = null })
            }
        }
    }

    override fun onStart() {
        super.onStart()
        lifecycleScope.launch { phoneSync.run() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.route()?.let { openRoute = it }
    }

    private fun Intent.route(): NavKey? = when (getStringExtra(Reminders.OPEN)) {
        Reminders.OPEN_OVERDUE -> OverdueRoute
        Reminders.OPEN_UPCOMING -> UpcomingRoute
        Reminders.OPEN_PERSON -> getStringExtra(Reminders.PERSON)?.let {
            PersonRoute(it, activity = getBooleanExtra(Reminders.ACTIVITY, false), log = getBooleanExtra(Reminders.LOG, false))
        }
        else -> null
    }

    private companion object {
        // The scrims enableEdgeToEdge uses by default for 3-button navigation.
        val LIGHT_SCRIM = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
        val DARK_SCRIM = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
    }
}
