package io.github.advaithsrinivas05.banyan.ui.phone

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.repo.PhoneSync
import io.github.advaithsrinivas05.banyan.data.system.PhoneCalendar
import io.github.advaithsrinivas05.banyan.ui.settings.ContactIcon
import io.github.advaithsrinivas05.banyan.ui.settings.SettingsGroup
import io.github.advaithsrinivas05.banyan.ui.settings.count
import io.github.advaithsrinivas05.banyan.ui.settings.rememberPermissionAsk
import io.github.advaithsrinivas05.banyan.ui.theme.BarEdge
import io.github.advaithsrinivas05.banyan.ui.theme.accentButtonColors
import io.github.advaithsrinivas05.banyan.ui.theme.pageTopAppBarColors
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class CalendarsViewModel @Inject constructor(private val settings: AppSettings, private val sync: PhoneSync) : ViewModel() {
    val chosen = settings.dateSources

    /** Null until calendar access is allowed and the calendars are read. */
    val calendars = MutableStateFlow<List<Pair<PhoneCalendar, Int>>?>(null)

    fun allowed() = sync.calendarsAllowed()

    fun contactsOn() = sync.contactsOn()

    fun load() {
        if (allowed()) viewModelScope.launch { calendars.value = sync.calendars() }
    }

    fun toggle(source: String, on: Boolean) {
        settings.setDateSources(if (on) chosen.value + source else chosen.value - source)
        viewModelScope.launch { sync.refresh() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarsScreen(onBack: () -> Unit, viewModel: CalendarsViewModel = hiltViewModel()) {
    val chosen by viewModel.chosen.collectAsStateWithLifecycle()
    val calendars by viewModel.calendars.collectAsStateWithLifecycle()
    // The first ask happens on open; after a refusal the button below can send the user to app settings.
    // Until Android answers, the page skips the "needs access" text so it doesn't flash behind the prompt.
    var asked by rememberSaveable { mutableStateOf(false) }
    val firstAsk = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        asked = true
        viewModel.load()
    }
    val ask = rememberPermissionAsk(Manifest.permission.READ_CALENDAR) { viewModel.load() }
    LaunchedEffect(Unit) { if (viewModel.allowed()) viewModel.load() else firstAsk.launch(Manifest.permission.READ_CALENDAR) }
    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("Read dates from") },
                    navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                    colors = pageTopAppBarColors()
                )
                BarEdge()
            }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(
                padding
            ).verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                "Banyan reads events that repeat yearly.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val list = calendars
            if (list == null && asked && !viewModel.allowed()) {
                Text("Banyan needs calendar access to see your calendars.", style = MaterialTheme.typography.bodyLarge)
                Button(ask, colors = accentButtonColors()) { Text("Allow calendar access") }
            }
            if (list != null || asked) SourcesCard(list.orEmpty(), chosen, viewModel.contactsOn(), viewModel::toggle)
        }
    }
}

private const val PHONE = "phone"

/** One row per account that opens to its calendars, then the phone's own sources. A lone account starts open. */
@Composable
internal fun SourcesCard(
    calendars: List<Pair<PhoneCalendar, Int>>,
    chosen: Set<String>,
    contactsOn: Boolean,
    onToggle: (String, Boolean) -> Unit
) {
    val accounts = calendars.groupBy { it.first.account }
    // The calendars arrive after the page does, and opening a lone account waits for them.
    var open by rememberSaveable(accounts.size) { mutableStateOf(accounts.keys.singleOrNull()?.let { listOf(it) }.orEmpty()) }
    val flip = { key: String -> open = if (key in open) open - key else open + key }
    SettingsGroup(null) {
        accounts.forEach { (account, cals) ->
            key(account) {
                val picked = cals.count { "cal:${it.first.id}" in chosen }
                AccountRow(
                    account,
                    if (picked ==
                        0
                    ) {
                        "None picked"
                    } else {
                        "$picked of ${cals.size} picked"
                    },
                    account in open,
                    { flip(account) }
                ) {
                    AccountLetter(account)
                }
                AnimatedVisibility(account in open) { AccountCalendars(cals, chosen, onToggle) }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
        val on = AppSettings.CONTACT_BIRTHDAYS in chosen
        AccountRow("On this phone", if (on) "Contacts' birthdays" else "None picked", PHONE in open, { flip(PHONE) }) {
            Icon(ContactIcon, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
        }
        AnimatedVisibility(PHONE in open) {
            SourceRow(
                "Contacts' birthdays",
                if (contactsOn) "From contacts not linked to anyone" else "Turn on Phone contacts first",
                on,
                contactsOn,
                below = true
            ) { onToggle(AppSettings.CONTACT_BIRTHDAYS, it) }
        }
    }
}

/** Calendars with no yearly events wait behind a button, unless picked or the account has nothing else. */
@Composable
private fun AccountCalendars(cals: List<Pair<PhoneCalendar, Int>>, chosen: Set<String>, onToggle: (String, Boolean) -> Unit) {
    var all by rememberSaveable { mutableStateOf(false) }
    // Worked out once, so unticking one doesn't make it vanish.
    val shown = remember(cals) { cals.filter { (c, n) -> n > 0 || "cal:${c.id}" in chosen }.ifEmpty { cals } }
    Column(Modifier.padding(bottom = 8.dp)) {
        (if (all) cals else shown).forEach { (c, n) ->
            val source = "cal:${c.id}"
            SourceRow(c.name, if (n == 0) "No yearly dates" else count(n, "date"), source in chosen) { onToggle(source, it) }
        }
        val rest = cals.size - shown.size
        if (!all && rest > 0) TextButton({ all = true }, Modifier.padding(start = 56.dp)) { Text("Show $rest with no yearly dates") }
    }
}

@Composable
internal fun AccountRow(title: String, detail: String, open: Boolean, onClick: () -> Unit, badge: @Composable () -> Unit) = ListItem(
    headlineContent = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
    supportingContent = { Text(detail) },
    leadingContent = {
        Box(
            Modifier.size(36.dp).background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
            contentAlignment = Alignment.Center
        ) { badge() }
    },
    trailingContent = {
        Icon(Icons.Default.KeyboardArrowDown, null, Modifier.rotate(animateFloatAsState(if (open) 180f else 0f, label = "open").value))
    },
    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    modifier = Modifier
        .clickable(onClickLabel = if (open) "Hide calendars" else "Show calendars", role = Role.Button, onClick = onClick)
        .semantics { stateDescription = if (open) "Open" else "Closed" }
)

@Composable
internal fun AccountLetter(account: String) = Text(
    account.take(1).uppercase(),
    style = MaterialTheme.typography.titleSmall,
    color = MaterialTheme.colorScheme.onSecondaryContainer
)

/** A ticked row, or with [radio] one of a set. [below] puts [detail] under the title rather than beside it. */
@Composable
internal fun SourceRow(
    title: String,
    detail: String,
    on: Boolean,
    enabled: Boolean = true,
    below: Boolean = false,
    radio: Boolean = false,
    onChange: (Boolean) -> Unit
) = Row(
    Modifier
        .fillMaxWidth()
        .then(
            if (radio) {
                Modifier.selectable(on, enabled = enabled, role = Role.RadioButton) { onChange(true) }
            } else {
                Modifier.toggleable(on, enabled, Role.Checkbox, onValueChange = onChange)
            }
        )
        .heightIn(min = 48.dp)
        .padding(start = 24.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
    Arrangement.spacedBy(22.dp),
    Alignment.CenterVertically
) {
    if (radio) RadioButton(on, null, enabled = enabled) else Checkbox(on, null, enabled = enabled)
    val note = @Composable { Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    Column(Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        if (below) note()
    }
    if (!below) note()
}
