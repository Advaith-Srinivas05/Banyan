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
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import io.github.advaithsrinivas05.banyan.data.CalendarSending
import io.github.advaithsrinivas05.banyan.data.KindSettings
import io.github.advaithsrinivas05.banyan.data.NotifyKind
import io.github.advaithsrinivas05.banyan.data.SampleFamily
import io.github.advaithsrinivas05.banyan.data.Sound
import io.github.advaithsrinivas05.banyan.data.repo.CalendarSender
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.data.repo.PhoneSync
import io.github.advaithsrinivas05.banyan.data.repo.ReadResult
import io.github.advaithsrinivas05.banyan.data.system.PhoneLogReader
import io.github.advaithsrinivas05.banyan.domain.listed
import io.github.advaithsrinivas05.banyan.ui.common.Avatar
import io.github.advaithsrinivas05.banyan.ui.common.BellIcon
import io.github.advaithsrinivas05.banyan.ui.common.BellOffIcon
import io.github.advaithsrinivas05.banyan.ui.common.PeopleSearchField
import io.github.advaithsrinivas05.banyan.ui.common.TabBanner
import io.github.advaithsrinivas05.banyan.ui.common.displayName
import io.github.advaithsrinivas05.banyan.ui.common.strokeIcon
import io.github.advaithsrinivas05.banyan.ui.nav.AddDatesRoute
import io.github.advaithsrinivas05.banyan.ui.nav.CalendarsRoute
import io.github.advaithsrinivas05.banyan.ui.nav.DatesToMatchRoute
import io.github.advaithsrinivas05.banyan.ui.nav.HelpTopicRoute
import io.github.advaithsrinivas05.banyan.ui.nav.KeepInTouchRoute
import io.github.advaithsrinivas05.banyan.ui.nav.LicenceRoute
import io.github.advaithsrinivas05.banyan.ui.nav.NotifyKindRoute
import io.github.advaithsrinivas05.banyan.ui.nav.SettingsPageRoute
import io.github.advaithsrinivas05.banyan.ui.start.ThemeScreen
import io.github.advaithsrinivas05.banyan.ui.theme.BarEdge
import io.github.advaithsrinivas05.banyan.ui.theme.accentButtonColors
import io.github.advaithsrinivas05.banyan.ui.theme.pageTopAppBarColors
import io.github.advaithsrinivas05.banyan.work.Reminders
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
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
    private val logs: PhoneLogReader,
    private val sender: CalendarSender
) : ViewModel() {
    val themeMode = settings.themeMode
    val themeColors = settings.themeColors

    val notificationsOn = settings.notificationsOn
    val kinds = settings.kinds
    val rememberDeceased = settings.rememberDeceased
    val time = settings.reminderTime

    /** Whether notifications are on and any kind is too. */
    val anyOn = combine(settings.notificationsOn, settings.kinds) { on, kinds -> on && kinds.values.any { it.on } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), settings.anyOn())

    /** Applies a notification setting, then sets the alarm to match. */
    fun change(apply: AppSettings.() -> Unit) {
        settings.apply()
        Reminders.schedule(context, settings)
    }

    fun setKind(k: NotifyKind, change: (KindSettings) -> KindSettings) = change { setKind(k, change) }

    fun setSound(k: NotifyKind, sound: Sound) = Reminders.changeSound(context, settings, k, sound)

    fun channelSound(k: NotifyKind) = Reminders.channelSound(context, k)

    fun sendTest() = Reminders.sendTest(context, settings)

    fun runNow() {
        viewModelScope.launch { Reminders.run(context, Reminders.deps(context), force = true) }
    }

    val appLock = settings.appLock
    val widgetNames = settings.widgetNames
    val lastBackup = settings.lastBackup
    val autoBackup = settings.autoBackup

    fun setAppLock(on: Boolean) = settings.setAppLock(on)

    fun setWidgetNames(on: Boolean) = settings.setWidgetNames(on)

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
        phoneSync.dateSuggestions,
        settings.sending
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        PhoneStatus(
            values[0] as Boolean,
            values[1] as Boolean,
            values[2] as Boolean,
            (values[3] as Set<String>).count { it != AppSettings.CONTACT_BIRTHDAYS },
            (values[4] as List<*>).size,
            (values[5] as CalendarSending).on
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PhoneStatus())

    /** The calendar dates are added to, for the main page's line; null while that's off or can't be read. */
    val addsTo = MutableStateFlow<String?>(null)

    fun refreshAddsTo() {
        viewModelScope.launch {
            val sending = settings.sending.value
            addsTo.value = if (sending.on && sender.allowed()) sender.calendars().firstOrNull { it.key == sending.calendar }?.name else null
        }
    }

    val me = people.me().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun readPhone(onDone: (ReadResult) -> Unit) {
        viewModelScope.launch { onDone(phoneSync.run()) }
    }

    fun showTutorialsAgain() = settings.forgetTutorials()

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
    val toMatch: Int = 0,
    val adding: Boolean = false
) {
    /** Each thing that is on, with the permission it needs. */
    val reading = listOfNotNull(
        ("contacts" to Manifest.permission.READ_CONTACTS).takeIf { contacts },
        ("calls" to Manifest.permission.READ_CALL_LOG).takeIf { calls },
        ("texts" to Manifest.permission.READ_SMS).takeIf { texts },
        ((if (calendars == 1) "1 calendar" else "$calendars calendars") to Manifest.permission.READ_CALENDAR).takeIf { calendars > 0 }
    )
}

/** The one fact for the main page: the first that's true of what's [blocked], waiting, added to [addsTo], then read. */
internal fun PhoneStatus.line(blocked: List<String>, addsTo: String?) = when {
    blocked.size == 1 -> "${sentence(blocked)} not allowed"
    blocked.size > 1 -> "${blocked.size} permissions missing"
    toMatch == 1 -> "1 date to match"
    toMatch > 1 -> "$toMatch dates to match"
    adding -> "Adding to ${addsTo ?: "a calendar"}"
    calendars == 1 -> "Reading 1 calendar"
    calendars > 1 -> "Reading $calendars calendars"
    contacts -> "Contacts on"
    calls || texts -> sentence(listOfNotNull("calls".takeIf { calls }, "texts".takeIf { texts })) + " on"
    else -> "Off"
}

/** "Contacts, calls and 2 calendars". */
internal fun sentence(parts: List<String>) = listed(parts).replaceFirstChar { it.uppercase() }

@Composable
fun SettingsScreen(onOpenPerson: (String) -> Unit, onOpen: (NavKey) -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val me by viewModel.me.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    // Bumped to empty the search box, which keeps its own text.
    var cleared by remember { mutableIntStateOf(0) }
    BackHandler(query.isNotEmpty()) {
        query = ""
        cleared++
    }
    Scaffold(contentWindowInsets = WindowInsets(0), topBar = {
        TabBanner("Settings", remindersLine(viewModel)) {
            key(cleared) {
                PeopleSearchField(
                    query,
                    { query = it },
                    Modifier.fillMaxWidth(),
                    placeholder = "Search settings",
                    // The pill around it is its outline.
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent
                    )
                )
            }
        }
    }) { padding ->
        Column(
            Modifier.fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp)
        ) {
            if (query.isNotBlank()) {
                SearchResults(query, viewModel.logsAvailable) { onOpen(SettingsPageRoute(it)) }
                return@Column
            }
            PausedCard(viewModel)
            me?.let { person ->
                SettingsGroup(null) {
                    ListItem(
                        headlineContent = { Text(person.displayName, fontWeight = FontWeight.SemiBold) },
                        supportingContent = { Text("Profile, birthday, photo") },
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
}

/** "Notifications on, at 10:00", for the banner. */
@Composable
private fun remindersLine(viewModel: SettingsViewModel): String {
    val context = LocalContext.current
    val on by viewModel.anyOn.collectAsStateWithLifecycle()
    val time by viewModel.time.collectAsStateWithLifecycle()
    val canAlarm = rememberOnResume { Reminders.canSchedule(context) }
    return when {
        !on -> "Notifications off"
        !canAlarm -> "Notifications paused"
        else -> "Notifications on, at ${timeLabel(time)}"
    }
}

/** Says at the top that reminders can't go out, with the way to fix it. */
@Composable
private fun PausedCard(viewModel: SettingsViewModel) {
    val context = LocalContext.current
    val on by viewModel.anyOn.collectAsStateWithLifecycle()
    val canAlarm = rememberOnResume { Reminders.canSchedule(context) }
    if (canAlarm || !on) return
    Card(
        Modifier.padding(bottom = 12.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
    ) {
        Row(Modifier.padding(16.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
            Icon(BellOffIcon, null, tint = MaterialTheme.colorScheme.error)
            Column(Modifier.weight(1f)) {
                Text("Notifications are paused", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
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
    val on by viewModel.anyOn.collectAsStateWithLifecycle()
    val time by viewModel.time.collectAsStateWithLifecycle()
    val phone by viewModel.phone.collectAsStateWithLifecycle()
    val lock by viewModel.appLock.collectAsStateWithLifecycle()
    val lastBackup by viewModel.lastBackup.collectAsStateWithLifecycle()
    val auto by viewModel.autoBackup.collectAsStateWithLifecycle()
    val paused = !rememberOnResume { Reminders.canSchedule(context) } && on
    val allowed = rememberOnResume { viewModel.grants.count { it.allowed(context) } }
    val addsTo by viewModel.addsTo.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        viewModel.refreshAddsTo()
        onPauseOrDispose {}
    }
    val blocked = rememberOnResume(phone) { phone.reading.filterNot { hasPermission(context, it.second) }.map { it.first } }
    SettingsGroup(null) {
        PageRow(SettingsPage.LOOK, "${colors.label}, ${mode.label}", onOpen)
        PageRow(
            SettingsPage.NOTIFICATIONS,
            when {
                paused -> "Paused"
                on -> "On, at ${timeLabel(time)}"
                else -> "Off"
            },
            onOpen,
            warn = paused
        )
        PageRow(
            SettingsPage.PHONE,
            phone.line(blocked, addsTo),
            onOpen,
            warn = blocked.isNotEmpty(),
            count = phone.toMatch
        )
        PageRow(
            SettingsPage.BACKUP,
            when {
                auto.on && auto.failed -> "Automatic backup failed"
                auto.on -> "${auto.often.label}, last ${auto.last?.let { dayOf(it, "d MMM") } ?: "none yet"}"
                else -> lastBackup?.let { "Last saved ${dayOf(it)}" } ?: "Nothing saved yet"
            },
            onOpen,
            warn = auto.on && auto.failed
        )
        PageRow(SettingsPage.PRIVACY, "App lock ${if (lock) "on" else "off"}, $allowed of ${viewModel.grants.size} allowed", onOpen)
        PageRow(SettingsPage.HELP, "Tree, groups, dates and more", onOpen)
        PageRow(SettingsPage.ABOUT, "Version ${BuildConfig.VERSION_NAME}", onOpen)
    }
    if (BuildConfig.DEBUG) {
        Spacer(Modifier.height(12.dp))
        SettingsGroup(null) { PageRow(SettingsPage.DEBUG, "Only in test builds", onOpen) }
    }
}

/** What [read] gives, read again when [key] changes and whenever the page comes back, since Android's settings can change it. */
@Composable
internal fun <T> rememberOnResume(key: Any? = Unit, read: () -> T): T {
    var resumes by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        resumes++
        onPauseOrDispose {}
    }
    return remember(resumes, key) { read() }
}

@Composable
private fun PageRow(page: SettingsPage, detail: String, onOpen: (SettingsPage) -> Unit, warn: Boolean = false, count: Int = 0) = ListItem(
    headlineContent = { Text(page.title, fontWeight = FontWeight.Medium) },
    supportingContent = {
        Text(
            detail,
            color = if (warn) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    },
    leadingContent = {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center
        ) { Icon(page.icon, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer) }
    },
    trailingContent = { if (count > 0) CountBadge(count) else Chevron() },
    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    modifier = Modifier.clickable { onOpen(page) }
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
@Composable
fun SettingsPageScreen(page: SettingsPage, onBack: () -> Unit, onOpen: (NavKey) -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    if (page == SettingsPage.LOOK) return ThemeScreen(onBack, inSettings = true)
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val message: (String) -> Unit = { text -> scope.launch { snackbar.showSnackbar(text, withDismissAction = true) } }
    SettingsFrame(page.title, onBack, snackbar) {
        when (page) {
            SettingsPage.LOOK -> Unit
            SettingsPage.NOTIFICATIONS -> NotificationSettings(viewModel, message) { onOpen(NotifyKindRoute(it)) }
            SettingsPage.PHONE -> PhoneSettings(
                onCalendars = { onOpen(CalendarsRoute) },
                onDatesToMatch = { onOpen(DatesToMatchRoute) },
                onAddDates = { onOpen(AddDatesRoute) },
                onRead = { r ->
                    scope.launch {
                        val see = if (r.people > 0) "See" else null
                        if (snackbar.showSnackbar(readMessage(r), see, withDismissAction = true) == SnackbarResult.ActionPerformed) {
                            onOpen(KeepInTouchRoute)
                        }
                    }
                }
            )
            SettingsPage.BACKUP -> BackupPage(snackbar, onOpen)
            SettingsPage.PRIVACY -> PrivacySettings(viewModel, message)
            SettingsPage.HELP -> HelpPage(
                onTutorials = {
                    viewModel.showTutorialsAgain()
                    message("Tutorials will show again")
                }
            ) { onOpen(HelpTopicRoute(it)) }
            SettingsPage.ABOUT -> AboutPage { onOpen(LicenceRoute(it)) }
            SettingsPage.DEBUG -> if (BuildConfig.DEBUG) DebugSettings(viewModel, message)
        }
    }
}

/** A settings page's bar and column, with [snackbar] for its messages. Without [scrolls] the page's own parts fit the screen. */
@Composable
internal fun SettingsFrame(
    title: String,
    onBack: () -> Unit,
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
    scrolls: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) = Scaffold(
    topBar = {
        Column {
            TopAppBar(
                title = { Text(title) },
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
            .then(if (scrolls) Modifier.verticalScroll(rememberScrollState()) else Modifier)
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        content = content
    )
}

private val BugIcon = strokeIcon(
    "Debug",
    "M12 20a5 5 0 0 1-5-5v-3a5 5 0 0 1 10 0v3a5 5 0 0 1-5 5zM12 11v9M9 7.5a3 3 0 0 1 6 0M7 13H3M21 13h-4M7.5 9L4.5 6.5M16.5 9l3-2.5M7.5 17l-3 2.5M16.5 17l3 2.5"
)
private val InfoIcon = strokeIcon("About", "M21 12a9 9 0 1 1-18 0a9 9 0 1 1 18 0M12 11v5M12 8h.01")

private val HelpIcon =
    strokeIcon("How to use Banyan", "M21 12a9 9 0 1 1-18 0a9 9 0 1 1 18 0M9.5 9.5a2.5 2.5 0 1 1 3.6 2.2c-.8.4-1.1.9-1.1 1.8M12 16.5h.01")

private val SettingsPage.icon get() = when (this) {
    SettingsPage.LOOK -> PaletteIcon
    SettingsPage.NOTIFICATIONS -> BellIcon
    SettingsPage.PHONE -> ContactIcon
    SettingsPage.BACKUP -> SaveIcon
    SettingsPage.PRIVACY -> ShieldIcon
    SettingsPage.HELP -> HelpIcon
    SettingsPage.ABOUT -> InfoIcon
    SettingsPage.DEBUG -> BugIcon
}
