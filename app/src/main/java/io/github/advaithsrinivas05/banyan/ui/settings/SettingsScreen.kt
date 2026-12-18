package io.github.advaithsrinivas05.banyan.ui.settings

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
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
import io.github.advaithsrinivas05.banyan.ui.common.BellIcon
import io.github.advaithsrinivas05.banyan.ui.common.BellOffIcon
import io.github.advaithsrinivas05.banyan.ui.common.PeopleSearchField
import io.github.advaithsrinivas05.banyan.ui.common.TabTitle
import io.github.advaithsrinivas05.banyan.ui.common.displayName
import io.github.advaithsrinivas05.banyan.ui.common.strokeIcon
import io.github.advaithsrinivas05.banyan.ui.nav.CalendarsRoute
import io.github.advaithsrinivas05.banyan.ui.nav.DatesToMatchRoute
import io.github.advaithsrinivas05.banyan.ui.nav.OverdueRoute
import io.github.advaithsrinivas05.banyan.ui.nav.SettingsPageRoute
import io.github.advaithsrinivas05.banyan.ui.theme.BarEdge
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import io.github.advaithsrinivas05.banyan.ui.theme.accentButtonColors
import io.github.advaithsrinivas05.banyan.ui.theme.pageTopAppBarColors
import io.github.advaithsrinivas05.banyan.work.Reminders
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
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
    private val logs: PhoneLogReader
) : ViewModel() {
    val themeMode = settings.themeMode
    val themeColors = settings.themeColors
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

    val appLock = settings.appLock

    fun setAppLock(on: Boolean) = settings.setAppLock(on)

    fun setTreeLines(style: TreeLines) = settings.setTreeLines(style)

    /** False in the play build, which can't read calls or texts. */
    val logsAvailable get() = logs.available

    val grants = grants(logs.available)

    /** Turns off what [grant] is for, then hands the permission back: at once from Android 13, else on Android's page. */
    fun remove(grant: Grant) {
        change(grant.turnOff)
        if (Build.VERSION.SDK_INT >= 33) context.revokeSelfPermissionsOnKill(grant.permissions) else openAppSettings(context)
    }

    val phone = combine(
        settings.contacts,
        settings.callLog,
        settings.texts,
        settings.dateSources,
        phoneSync.dateSuggestions
    ) { contacts, calls, texts, sources, toMatch ->
        PhoneStatus(contacts, calls, texts, sources.count { it != AppSettings.CONTACT_BIRTHDAYS }, toMatch.size)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PhoneStatus())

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

/** What Banyan reads from the phone, for the main page: [calendars] is how many are picked. */
data class PhoneStatus(
    val contacts: Boolean = false,
    val calls: Boolean = false,
    val texts: Boolean = false,
    val calendars: Int = 0,
    val toMatch: Int = 0
) {
    /** Each thing that is on, with the permission it needs. */
    val reading = listOfNotNull(
        ("contacts" to Manifest.permission.READ_CONTACTS).takeIf { contacts },
        ("calls" to Manifest.permission.READ_CALL_LOG).takeIf { calls },
        ("texts" to Manifest.permission.READ_SMS).takeIf { texts },
        ((if (calendars == 1) "1 calendar" else "$calendars calendars") to Manifest.permission.READ_CALENDAR).takeIf { calendars > 0 }
    )
}

/** "Contacts, calls and 2 calendars". */
internal fun sentence(parts: List<String>) = when (parts.size) {
    0 -> ""
    1 -> parts[0]
    else -> parts.dropLast(1).joinToString(", ") + " and " + parts.last()
}.replaceFirstChar { it.uppercase() }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onOpenPerson: (String) -> Unit, onOpen: (NavKey) -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val me by viewModel.me.collectAsStateWithLifecycle()
    var confirmSample by remember { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    // Bumped to empty the search box, which keeps its own text.
    var cleared by remember { mutableIntStateOf(0) }
    BackHandler(query.isNotEmpty()) {
        query = ""
        cleared++
    }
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
                return@Column
            }
            key(cleared) {
                PeopleSearchField(
                    query,
                    { query = it },
                    Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp),
                    placeholder = "Search settings"
                )
            }
            if (query.isNotBlank()) {
                SearchResults(query, viewModel.logsAvailable) { onOpen(SettingsPageRoute(it)) }
                return@Column
            }
            PausedCard(viewModel)
            me?.let { person ->
                SettingsGroup(null) {
                    ListItem(
                        headlineContent = { Text(person.displayName, fontWeight = FontWeight.SemiBold) },
                        supportingContent = { Text("Your profile, birthday and photo") },
                        leadingContent = { Avatar(person, 48.dp) },
                        trailingContent = { Chevron() },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.clickable { onOpenPerson(person.id) }
                    )
                }
                Spacer(Modifier.height(12.dp))
            }
            Pages(viewModel) { onOpen(SettingsPageRoute(it)) }
        }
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

/** Says at the top that reminders can't go out, with the way to fix it. */
@Composable
private fun PausedCard(viewModel: SettingsViewModel) {
    val context = LocalContext.current
    val dates by viewModel.dates.collectAsStateWithLifecycle()
    val keep by viewModel.keepInTouch.collectAsStateWithLifecycle()
    val canAlarm = rememberOnResume { Reminders.canSchedule(context) }
    if (canAlarm || !(dates || keep)) return
    Card(
        Modifier.padding(bottom = 12.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
    ) {
        Row(Modifier.padding(16.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
            Icon(BellOffIcon, null, tint = MaterialTheme.colorScheme.error)
            Column(Modifier.weight(1f)) {
                Text("Reminders are paused", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    "Allow alarms so they can go out.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button({ context.startActivity(alarmSettings(context)) }, colors = accentButtonColors()) { Text("Allow") }
        }
    }
}

/** A row per page with what it's set to now, and the version. */
@Composable
private fun Pages(viewModel: SettingsViewModel, onOpen: (SettingsPage) -> Unit) {
    val context = LocalContext.current
    val mode by viewModel.themeMode.collectAsStateWithLifecycle()
    val colors by viewModel.themeColors.collectAsStateWithLifecycle()
    val lines by viewModel.treeLines.collectAsStateWithLifecycle()
    val dates by viewModel.dates.collectAsStateWithLifecycle()
    val keep by viewModel.keepInTouch.collectAsStateWithLifecycle()
    val time by viewModel.time.collectAsStateWithLifecycle()
    val phone by viewModel.phone.collectAsStateWithLifecycle()
    val lock by viewModel.appLock.collectAsStateWithLifecycle()
    val paused = !rememberOnResume { Reminders.canSchedule(context) } && (dates || keep)
    val allowed = rememberOnResume { viewModel.grants.count { it.allowed(context) } }
    val blocked = rememberOnResume(phone) { phone.reading.filterNot { hasPermission(context, it.second) }.map { it.first } }
    SettingsGroup(null) {
        PageRow(SettingsPage.LOOK, "${colors.label}, ${mode.label}, ${lines.label.lowercase()} lines", onOpen)
        PageRow(
            SettingsPage.REMINDERS,
            when {
                paused -> "Paused"
                dates || keep -> "On, at ${timeLabel(time)}"
                else -> "Off"
            },
            onOpen,
            warn = paused
        )
        PageRow(
            SettingsPage.PHONE,
            when {
                blocked.isNotEmpty() -> "${sentence(blocked)} not allowed"
                phone.toMatch == 1 -> "1 date to match"
                phone.toMatch > 1 -> "${phone.toMatch} dates to match"
                else -> sentence(phone.reading.map { it.first }).ifEmpty { "Nothing synced" }
            },
            onOpen,
            warn = blocked.isNotEmpty(),
            count = phone.toMatch
        )
        PageRow(SettingsPage.PRIVACY, "App lock ${if (lock) "on" else "off"}, $allowed of ${viewModel.grants.size} allowed", onOpen)
        IconRow(InfoIcon, "About", "Version ${BuildConfig.VERSION_NAME}")
    }
}

/** What [read] gives, read again when [key] changes and whenever the page comes back, since Android's settings can change it. */
@Composable
private fun <T> rememberOnResume(key: Any? = Unit, read: () -> T): T {
    var resumes by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        resumes++
        onPauseOrDispose {}
    }
    return remember(resumes, key) { read() }
}

@Composable
private fun PageRow(page: SettingsPage, detail: String, onOpen: (SettingsPage) -> Unit, warn: Boolean = false, count: Int = 0) =
    IconRow(page.icon, page.title, detail, Modifier.clickable { onOpen(page) }, warn) { if (count > 0) CountBadge(count) else Chevron() }

@Composable
private fun IconRow(
    icon: ImageVector,
    title: String,
    detail: String,
    modifier: Modifier = Modifier,
    warn: Boolean = false,
    trailing: (@Composable () -> Unit)? = null
) = ListItem(
    headlineContent = { Text(title, fontWeight = FontWeight.Medium) },
    supportingContent = {
        Text(detail, color = if (warn) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
    },
    leadingContent = {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center
        ) { Icon(icon, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer) }
    },
    trailingContent = trailing,
    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    modifier = modifier
)

@Composable
private fun Chevron() = Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)

/** Settings matching [query], under the page each is on; a tap opens that page. */
@Composable
internal fun SearchResults(query: String, logs: Boolean, onOpen: (SettingsPage) -> Unit) {
    val hits = remember(query, logs) { searchSettings(query, logs) }
    if (hits.isEmpty()) {
        Text("No settings match \"${query.trim()}\".", Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    val mark = SpanStyle(
        background = MaterialTheme.colorScheme.secondaryContainer,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
        fontWeight = FontWeight.SemiBold
    )
    hits.groupBy { it.page }.forEach { (page, entries) ->
        SettingsGroup(page.title) {
            entries.forEach { e ->
                val title = buildAnnotatedString {
                    append(e.title)
                    typedWords(query).mapNotNull { wordStart(it).find(e.title)?.range }.forEach { addStyle(mark, it.first, it.last + 1) }
                }
                ListItem(
                    headlineContent = { Text(title) },
                    leadingContent = { Icon(page.icon, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary) },
                    trailingContent = { Chevron() },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable { onOpen(page) }
                )
            }
        }
    }
}

/** One page of settings, opened from the main list or a search result. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsPageScreen(page: SettingsPage, onBack: () -> Unit, onOpen: (NavKey) -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val message: (String) -> Unit = { text -> scope.launch { snackbar.showSnackbar(text, withDismissAction = true) } }
    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text(page.title) },
                    navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                    colors = pageTopAppBarColors()
                )
                BarEdge()
            }
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(
            Modifier.fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp)
        ) {
            when (page) {
                SettingsPage.LOOK -> LookSettings(viewModel)
                SettingsPage.REMINDERS -> ReminderSettings(viewModel, message)
                SettingsPage.PHONE -> PhoneSettings(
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
                SettingsPage.PRIVACY -> PrivacySettings(viewModel, message)
            }
        }
    }
}

private val PhoneIcon = strokeIcon("Phone", "M8 2h8a2 2 0 0 1 2 2v16a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2M11 18h2")
private val InfoIcon = strokeIcon("About", "M21 12a9 9 0 1 1-18 0a9 9 0 1 1 18 0M12 11v5M12 8h.01")

private val SettingsPage.icon get() = when (this) {
    SettingsPage.LOOK -> PaletteIcon
    SettingsPage.REMINDERS -> BellIcon
    SettingsPage.PHONE -> PhoneIcon
    SettingsPage.PRIVACY -> ShieldIcon
}
