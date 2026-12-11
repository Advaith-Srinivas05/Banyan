package io.github.advaithsrinivas05.banyan.ui.phone

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.repo.PhoneSync
import io.github.advaithsrinivas05.banyan.data.system.PhoneCalendar
import io.github.advaithsrinivas05.banyan.ui.settings.CalendarIcon
import io.github.advaithsrinivas05.banyan.ui.settings.ContactIcon
import io.github.advaithsrinivas05.banyan.ui.settings.SettingRow
import io.github.advaithsrinivas05.banyan.ui.settings.SettingsGroup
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

private fun yearly(n: Int) = when (n) {
    0 -> "No yearly events"
    1 -> "1 yearly event"
    else -> "$n yearly events"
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
                    title = { Text("Sync dates from calendars") },
                    navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                    colors = pageTopAppBarColors()
                )
                BarEdge()
            }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                "Banyan reads events that repeat every year. Your calendar app keeps these calendars in sync, so there's no sign-in.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            @Composable
            fun Pick(title: String, detail: String, source: String, enabled: Boolean = true) {
                val on = source in chosen
                SettingRow(
                    title,
                    detail,
                    if (source == AppSettings.CONTACT_BIRTHDAYS) ContactIcon else CalendarIcon,
                    modifier = Modifier.toggleable(on, enabled, Role.Checkbox) { viewModel.toggle(source, it) }
                ) { Checkbox(on, null, enabled = enabled) }
            }
            val list = calendars
            if (list == null && asked && !viewModel.allowed()) {
                Text("Banyan needs calendar access to see your calendars.", style = MaterialTheme.typography.bodyLarge)
                Button(ask, colors = accentButtonColors()) { Text("Allow calendar access") }
            } else if (list != null) {
                list.groupBy { it.first.account }.forEach { (account, cals) ->
                    SettingsGroup(account) {
                        cals.forEach { (c, n) -> Pick(c.name, yearly(n), "cal:${c.id}") }
                    }
                }
            }
            SettingsGroup("On this phone") {
                val contacts = viewModel.contactsOn()
                Pick(
                    "Contacts' birthdays",
                    if (contacts) "From contacts not linked to anyone" else "Turn on Phone contacts in Settings first",
                    AppSettings.CONTACT_BIRTHDAYS,
                    enabled = contacts
                )
            }
        }
    }
}
