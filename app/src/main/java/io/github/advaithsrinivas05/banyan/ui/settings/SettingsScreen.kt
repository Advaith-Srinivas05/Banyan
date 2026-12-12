package io.github.advaithsrinivas05.banyan.ui.settings

import android.content.Context
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation3.runtime.NavKey
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.advaithsrinivas05.banyan.BuildConfig
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.SampleFamily
import io.github.advaithsrinivas05.banyan.data.ThemeColors
import io.github.advaithsrinivas05.banyan.data.ThemeMode
import io.github.advaithsrinivas05.banyan.data.TreeLines
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.data.repo.PhoneSync
import io.github.advaithsrinivas05.banyan.data.repo.ReadResult
import io.github.advaithsrinivas05.banyan.data.system.PhoneLogReader
import io.github.advaithsrinivas05.banyan.ui.common.Avatar
import io.github.advaithsrinivas05.banyan.ui.common.TabTitle
import io.github.advaithsrinivas05.banyan.ui.common.displayName
import io.github.advaithsrinivas05.banyan.ui.common.strokeIcon
import io.github.advaithsrinivas05.banyan.ui.lock.AppLock
import io.github.advaithsrinivas05.banyan.ui.nav.CalendarsRoute
import io.github.advaithsrinivas05.banyan.ui.nav.DatesToMatchRoute
import io.github.advaithsrinivas05.banyan.ui.nav.OverdueRoute
import io.github.advaithsrinivas05.banyan.ui.nav.PermissionStatusRoute
import io.github.advaithsrinivas05.banyan.ui.nav.ReminderOptionsRoute
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import io.github.advaithsrinivas05.banyan.ui.theme.materialYouAvailable
import io.github.advaithsrinivas05.banyan.ui.theme.paletteFor
import io.github.advaithsrinivas05.banyan.work.Reminders
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel
@Inject
constructor(
    @ApplicationContext private val context: Context,
    people: PersonRepository,
    private val sample: SampleFamily,
    private val settings: AppSettings,
    private val phoneSync: PhoneSync,
    logs: PhoneLogReader
) : ViewModel() {
    val themeMode = settings.themeMode
    val themeColors = settings.themeColors
    val pureBlack = settings.pureBlack
    val treeLines = settings.treeLines

    val keepInTouch = settings.keepInTouchReminders
    val dates = settings.dateReminders
    val offsets = settings.reminderOffsets
    val rememberDeceased = settings.rememberDeceased
    val time = settings.reminderTime
    val style = settings.notifyStyle

    /** Applies a reminder setting, then sets the daily alarm to match. */
    fun change(apply: AppSettings.() -> Unit) {
        settings.apply()
        Reminders.schedule(context, settings)
    }

    fun runNow() {
        viewModelScope.launch { Reminders.run(context, Reminders.deps(context), force = true) }
    }

    fun setThemeMode(mode: ThemeMode) = settings.setThemeMode(mode)

    fun setThemeColors(colors: ThemeColors) = settings.setThemeColors(colors)

    fun setPureBlack(on: Boolean) = settings.setPureBlack(on)

    val appLock = settings.appLock

    fun setAppLock(on: Boolean) = settings.setAppLock(on)

    fun setTreeLines(style: TreeLines) = settings.setTreeLines(style)

    val grants = grants(logs.available)

    val me = people.me().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun readPhone(onDone: (ReadResult) -> Unit) {
        viewModelScope.launch { onDone(phoneSync.run()) }
    }

    fun showOfferAgain() = settings.setContactsOffered(false)

    fun loadSample() {
        viewModelScope.launch { sample.load() }
    }

    fun growFamily() {
        viewModelScope.launch { sample.grow() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onOpenPerson: (String) -> Unit, onOpen: (NavKey) -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val me by viewModel.me.collectAsStateWithLifecycle()
    var confirmSample by remember { mutableStateOf(false) }
    var pickTheme by remember { mutableStateOf(false) }
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    var pickColors by remember { mutableStateOf(false) }
    val themeColors by viewModel.themeColors.collectAsStateWithLifecycle()
    val pureBlack by viewModel.pureBlack.collectAsStateWithLifecycle()
    var pickLines by remember { mutableStateOf(false) }
    val treeLines by viewModel.treeLines.collectAsStateWithLifecycle()
    // 0 General, 1 Debug; release builds have no tabs.
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val toast = { text: String -> scope.launch { snackbar.showSnackbar(text, withDismissAction = true) } }
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        contentWindowInsets = WindowInsets(0),
        topBar = {
            Column {
                TabTitle("Settings")
                if (BuildConfig.DEBUG) {
                    SecondaryTabRow(
                        tab,
                        containerColor = MaterialTheme.colorScheme.background,
                        indicator = {
                            TabRowDefaults.SecondaryIndicator(
                                Modifier.tabIndicatorOffset(tab, matchContentSize = false),
                                color = LocalContrast.current.accentFill
                            )
                        }
                    ) {
                        Tab(tab == 0, { tab = 0 }, text = { Text("General") })
                        Tab(tab == 1, { tab = 1 }, text = { Text("Debug") })
                    }
                }
            }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp)
        ) {
            if (tab == 1) {
                Spacer(Modifier.height(16.dp))
                SettingsGroup(null) {
                    ClickRow("Replace data with sample family", "Deletes everyone, then adds the sample") { confirmSample = true }
                    ClickRow("Add test relatives", "About 34 relatives around your family") { viewModel.growFamily() }
                    ClickRow("Send today's reminders now", "Dates and keep in touch, even if sent today") { viewModel.runNow() }
                    ClickRow("Read the phone now", "Contacts, calls, texts and calendars") {
                        viewModel.readPhone { toast(readMessage(it)) }
                    }
                    ClickRow("Show first-run setup again", "Next time the app opens") {
                        viewModel.showOfferAgain()
                        toast("The contacts step shows next time Banyan opens")
                    }
                }
                Version()
                return@Column
            }
            Spacer(Modifier.height(16.dp))
            me?.let { person ->
                SettingsGroup(null) {
                    ListItem(
                        headlineContent = { Text(person.displayName, fontWeight = FontWeight.SemiBold) },
                        supportingContent = { Text("Your profile, birthday and photo") },
                        leadingContent = { Avatar(person, 48.dp) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.clickable { onOpenPerson(person.id) }
                    )
                }
            }
            SettingsGroup("Look") {
                ClickRow("Colours", themeColors.label, PaletteIcon) { pickColors = true }
                ClickRow("Light or dark", themeMode.label, SunIcon) { pickTheme = true }
                if (themeMode != ThemeMode.LIGHT) {
                    SwitchRow("Pure black", "Black pages in dark mode. Saves battery on OLED screens.", pureBlack, MoonIcon) {
                        viewModel.setPureBlack(it)
                    }
                }
                ClickRow("Tree lines", treeLines.label, TreeLinesIcon) { pickLines = true }
            }
            RemindersCard(viewModel) { onOpen(ReminderOptionsRoute) }
            PhoneCard(
                onCalendars = { onOpen(CalendarsRoute) },
                onDatesToMatch = { onOpen(DatesToMatchRoute) },
                onRead = { r ->
                    scope.launch {
                        val see = if (r.people > 0) "See" else null
                        if (snackbar.showSnackbar(readMessage(r), see, withDismissAction = true) == SnackbarResult.ActionPerformed) {
                            onOpen(OverdueRoute)
                        }
                    }
                }
            )
            PrivacyCard(viewModel, { toast(it) }) { onOpen(PermissionStatusRoute) }
            if (!BuildConfig.DEBUG) Version()
        }
    }
    if (pickColors) {
        val options = ThemeColors.entries.map {
            val available = it != ThemeColors.MATERIAL_YOU || materialYouAvailable()
            PickOption(it, it.label, if (available) it.detail else "Needs Android 12 or later", available) { ColoursSwatch(it) }
        }
        PickSheet("Colours", options, themeColors, { pickColors = false }) { viewModel.setThemeColors(it) }
    }
    if (pickTheme) {
        val options = ThemeMode.entries.map { PickOption(it, it.label, it.detail) { ThemeSwatch(it, themeColors) } }
        PickSheet("Light or dark", options, themeMode, { pickTheme = false }) { viewModel.setThemeMode(it) }
    }
    if (pickLines) {
        val options = TreeLines.entries.map { PickOption(it, it.label) { LinesPreview(it) } }
        PickSheet("Tree lines", options, treeLines, { pickLines = false }) { viewModel.setTreeLines(it) }
    }
    if (confirmSample) {
        AlertDialog(
            onDismissRequest = { confirmSample = false },
            title = { Text("Replace all data?") },
            text = { Text("Everyone you added, their photos and your own tags will be deleted, then a sample family is added.") },
            confirmButton = {
                TextButton({
                    confirmSample = false
                    viewModel.loadSample()
                }) { Text("Replace") }
            },
            dismissButton = { TextButton({ confirmSample = false }) { Text("Cancel") } }
        )
    }
}

/** App lock and what Android lets Banyan use. */
@Composable
private fun PrivacyCard(viewModel: SettingsViewModel, toast: (String) -> Unit, onPermissions: () -> Unit) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val grants = viewModel.grants
    val lock by viewModel.appLock.collectAsStateWithLifecycle()
    var allowed by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        allowed = grants.count { it.allowed(context) }
        onPauseOrDispose {}
    }
    SettingsGroup("Privacy") {
        SwitchRow(
            "App lock",
            if (lock) "Asks again after a minute away. Hidden in recent apps." else "Ask for your fingerprint or screen lock",
            lock,
            LockIcon
        ) { on ->
            when {
                activity == null -> Unit
                !AppLock.available(context) -> toast("Set a screen lock on your phone first")
                // Asked both ways, so nobody holding the phone can turn it off unnoticed.
                else -> AppLock.ask(activity) {
                    AppLock.unlocked = true
                    viewModel.setAppLock(on)
                }
            }
        }
        ClickRow("Permissions", "$allowed of ${grants.size} allowed", ShieldIcon, onClick = onPermissions)
    }
}

@Composable
private fun Version() = SettingsGroup("About") { SettingRow("Version", BuildConfig.VERSION_NAME) }

private val ThemeMode.detail get() = if (this == ThemeMode.SYSTEM) "Light by day, dark at night" else null

/** The page and brand colours of [mode] in [colors]; following the system shows light beside dark. */
@Composable
private fun ThemeSwatch(mode: ThemeMode, colors: ThemeColors) {
    val palette = paletteFor(colors)
    val light = palette.light
    val dark = palette.dark
    when (mode) {
        ThemeMode.SYSTEM -> Swatch(listOf(light.scheme.background, dark.brand.container))
        ThemeMode.LIGHT -> Swatch(listOf(light.scheme.background, light.brand.container))
        ThemeMode.DARK -> Swatch(listOf(dark.scheme.background, dark.brand.container))
    }
}

/** [colors] at a glance: the light page, the brand band and the dark mode's accent fill. */
@Composable
private fun ColoursSwatch(colors: ThemeColors) {
    val palette = paletteFor(colors)
    Swatch(listOf(palette.light.scheme.background, palette.light.brand.container, palette.dark.contrast.accentFill))
}

@Composable
private fun Swatch(stripes: List<Color>) {
    val shape = RoundedCornerShape(8.dp)
    Row(Modifier.size(56.dp, 40.dp).clip(shape).border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)) {
        stripes.forEach { Box(Modifier.weight(1f).fillMaxHeight().background(it)) }
    }
}

private val CurvedLinesIcon = strokeIcon("Curved", "M12 3v5c0 5-7 3-7 10M12 8c0 5 7 3 7 10")

@Composable
private fun LinesPreview(lines: TreeLines) = Box(
    Modifier.size(56.dp, 40.dp).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh),
    contentAlignment = Alignment.Center
) { Icon(if (lines == TreeLines.CURVED) CurvedLinesIcon else TreeLinesIcon, null, tint = MaterialTheme.colorScheme.primary) }
