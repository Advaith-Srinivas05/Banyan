package io.github.advaithsrinivas05.banyan.ui.settings

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation3.runtime.NavKey
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.advaithsrinivas05.banyan.BuildConfig
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.SampleFamily
import io.github.advaithsrinivas05.banyan.data.ThemeMode
import io.github.advaithsrinivas05.banyan.data.TreeLines
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.data.repo.PhoneSync
import io.github.advaithsrinivas05.banyan.data.repo.ReadResult
import io.github.advaithsrinivas05.banyan.ui.common.Avatar
import io.github.advaithsrinivas05.banyan.ui.common.displayName
import io.github.advaithsrinivas05.banyan.ui.nav.CalendarsRoute
import io.github.advaithsrinivas05.banyan.ui.nav.DatesToMatchRoute
import io.github.advaithsrinivas05.banyan.ui.nav.ImportContactsRoute
import io.github.advaithsrinivas05.banyan.ui.nav.OverdueRoute
import io.github.advaithsrinivas05.banyan.ui.nav.ReminderOptionsRoute
import io.github.advaithsrinivas05.banyan.ui.theme.BarEdge
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import io.github.advaithsrinivas05.banyan.ui.theme.pageTopAppBarColors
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
    private val phoneSync: PhoneSync
) : ViewModel() {
    val themeMode = settings.themeMode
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

    fun setTreeLines(style: TreeLines) = settings.setTreeLines(style)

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
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenPerson: (String) -> Unit,
    onOpen: (NavKey) -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val me by viewModel.me.collectAsStateWithLifecycle()
    var confirmSample by remember { mutableStateOf(false) }
    var pickTheme by remember { mutableStateOf(false) }
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    var pickLines by remember { mutableStateOf(false) }
    val treeLines by viewModel.treeLines.collectAsStateWithLifecycle()
    // 0 General, 1 Debug; release builds have no tabs.
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val toast = { text: String -> scope.launch { snackbar.showSnackbar(text, withDismissAction = true) } }
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("Settings") },
                    navigationIcon = {
                        IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                    },
                    colors = pageTopAppBarColors()
                )
                if (BuildConfig.DEBUG) {
                    SecondaryTabRow(
                        tab,
                        containerColor = LocalContrast.current.bar ?: MaterialTheme.colorScheme.surface,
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
                BarEdge()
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
                ClickRow("Theme", themeMode.label, SunIcon) { pickTheme = true }
                ClickRow("Tree lines", treeLines.label, TreeLinesIcon) { pickLines = true }
            }
            RemindersCard(viewModel) { onOpen(ReminderOptionsRoute) }
            PhoneCard(
                onImport = { onOpen(ImportContactsRoute()) },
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
            if (!BuildConfig.DEBUG) Version()
        }
    }
    if (pickTheme) {
        PickDialog("Theme", ThemeMode.entries.map { it to it.label }, themeMode, { pickTheme = false }, viewModel::setThemeMode)
    }
    if (pickLines) {
        PickDialog("Tree lines", TreeLines.entries.map { it to it.label }, treeLines, { pickLines = false }, viewModel::setTreeLines)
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

@Composable
private fun Version() = SettingsGroup("About") { SettingRow("Version", BuildConfig.VERSION_NAME) }

@Composable
private fun <T> PickDialog(title: String, options: List<Pair<T, String>>, current: T, onDismiss: () -> Unit, onPick: (T) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.selectableGroup()) {
                options.forEach { (option, label) ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .selectable(option == current, role = Role.RadioButton) {
                                onPick(option)
                                onDismiss()
                            }.padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(option == current, null)
                        Text(label, Modifier.padding(start = 16.dp))
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } }
    )
}
