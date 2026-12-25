package io.github.advaithsrinivas05.banyan

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation3.runtime.NavKey
import dagger.hilt.android.AndroidEntryPoint
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.ThemeMode
import io.github.advaithsrinivas05.banyan.data.repo.CalendarSender
import io.github.advaithsrinivas05.banyan.data.repo.PhoneSync
import io.github.advaithsrinivas05.banyan.ui.lock.AppLock
import io.github.advaithsrinivas05.banyan.ui.lock.LockScreen
import io.github.advaithsrinivas05.banyan.ui.nav.AppShell
import io.github.advaithsrinivas05.banyan.ui.nav.HomeRoute
import io.github.advaithsrinivas05.banyan.ui.nav.OverdueRoute
import io.github.advaithsrinivas05.banyan.ui.nav.PersonRoute
import io.github.advaithsrinivas05.banyan.ui.nav.PickDateRoute
import io.github.advaithsrinivas05.banyan.ui.nav.SettingsPageRoute
import io.github.advaithsrinivas05.banyan.ui.nav.UpcomingRoute
import io.github.advaithsrinivas05.banyan.ui.settings.SettingsPage
import io.github.advaithsrinivas05.banyan.ui.theme.BanyanTheme
import io.github.advaithsrinivas05.banyan.widget.Widgets
import io.github.advaithsrinivas05.banyan.work.Reminders
import javax.inject.Inject
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var settings: AppSettings

    @Inject lateinit var phoneSync: PhoneSync

    @Inject lateinit var calendarSender: CalendarSender

    // Set when a notification or widget opens the app; the shell opens that screen once.
    private var openRoute by mutableStateOf<NavKey?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        lifecycleScope.launch { calendarSender.watch() }
        lifecycleScope.launch { Widgets.watch(applicationContext) }
        if (savedInstanceState == null) openRoute = intent.route()
        setContent {
            val mode by settings.themeMode.collectAsStateWithLifecycle()
            val colors by settings.themeColors.collectAsStateWithLifecycle()
            val lockOn by settings.appLock.collectAsStateWithLifecycle()
            val locked = lockOn && !AppLock.unlocked
            // With the lock on, the recent-apps screen shows a blank card instead of the last screen.
            LaunchedEffect(lockOn) {
                if (Build.VERSION.SDK_INT >= 33) {
                    setRecentsScreenshotEnabled(!lockOn)
                } else if (lockOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }
            val dark = mode != ThemeMode.LIGHT
            // Status icons follow the app's theme; AppShell switches them to light on the edit page.
            DisposableEffect(dark) {
                enableEdgeToEdge(
                    SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                    SystemBarStyle.auto(LIGHT_SCRIM, DARK_SCRIM) { dark }
                )
                onDispose {}
            }
            BanyanTheme(darkTheme = dark, colors = colors, pureBlack = mode == ThemeMode.BLACK) {
                // The window colour shows before the first frame and comes from the phone's dark mode; match the theme.
                val page = MaterialTheme.colorScheme.background
                LaunchedEffect(page) { window.setBackgroundDrawable(ColorDrawable(page.toArgb())) }
                val focus = LocalFocusManager.current
                LaunchedEffect(locked) { if (locked) focus.clearFocus() }
                Box(if (locked) Modifier.clearAndSetSemantics {} else Modifier) {
                    AppShell(openRoute = openRoute, onRouteOpened = { openRoute = null })
                }
                if (locked) LockScreen()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        AppLock.returned(SystemClock.elapsedRealtime())
        lifecycleScope.launch {
            phoneSync.run()
            calendarSender.run()
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) AppLock.leftAt = SystemClock.elapsedRealtime()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.route()?.let { openRoute = it }
    }

    private fun Intent.route(): NavKey? = when (getStringExtra(Reminders.OPEN)) {
        Reminders.OPEN_OVERDUE -> OverdueRoute
        Reminders.OPEN_UPCOMING ->
            UpcomingRoute(getStringExtra(Reminders.MONTH), getStringExtra(Reminders.DATE), at = SystemClock.elapsedRealtime())
        Reminders.OPEN_HOME -> HomeRoute
        Reminders.OPEN_PICK_DATE -> PickDateRoute
        Reminders.OPEN_BACKUP -> SettingsPageRoute(SettingsPage.BACKUP)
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
