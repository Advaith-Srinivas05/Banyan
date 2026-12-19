package io.github.advaithsrinivas05.banyan.ui.settings

import android.Manifest
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.repo.CalendarSender
import io.github.advaithsrinivas05.banyan.data.repo.PhoneSync
import io.github.advaithsrinivas05.banyan.data.repo.ReadResult
import io.github.advaithsrinivas05.banyan.data.system.ContactAccount
import io.github.advaithsrinivas05.banyan.data.system.PhoneLogReader
import io.github.advaithsrinivas05.banyan.ui.phone.AddToCalendarIcon
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class PhoneSettingsViewModel
@Inject
constructor(
    private val settings: AppSettings,
    private val sync: PhoneSync,
    private val sender: CalendarSender,
    logs: PhoneLogReader
) : ViewModel() {
    /** False in the play build, which can't read calls or texts. */
    val logsAvailable = logs.available
    val contacts = settings.contacts
    val account = settings.contactsAccount
    val accounts = MutableStateFlow<List<ContactAccount>>(emptyList())
    val readOnly = MutableStateFlow<List<String>>(emptyList())

    fun setAccount(id: String) = settings.setContactsAccount(id)
    val callLog = settings.callLog
    val texts = settings.texts
    val sources = settings.dateSources
    val toMatch = sync.dateSuggestions
    val imported = sync.importedCount.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** The chosen calendars' names; null until read. */
    val calendarNames = MutableStateFlow<String?>(null)

    /** Where dates are added: the calendar's name, or what is missing; null while that's off. */
    val addsTo = MutableStateFlow<String?>(null)

    /** Reads what the rows describe; called when the page shows, since access can change in Android settings. */
    fun refresh() {
        viewModelScope.launch {
            accounts.value = sync.contactAccounts()
            readOnly.value = sync.readOnlyAccounts()
            val sending = settings.sending.value
            addsTo.value = when {
                !sending.on -> null
                !sender.allowed() -> "Not allowed"
                else -> sender.calendars().firstOrNull { it.key == sending.calendar }?.name ?: "Pick a calendar"
            }
            val chosen = settings.dateSources.value
            val names = if (sync.calendarsAllowed()) {
                sync.calendars().filter { (c, _) -> "cal:${c.id}" in chosen }.map { it.first.name }
            } else {
                emptyList()
            }
            calendarNames.value = (names + listOfNotNull("contacts' birthdays".takeIf { AppSettings.CONTACT_BIRTHDAYS in chosen }))
                .joinToString(", ")
                .replaceFirstChar { it.uppercase() }
                .ifEmpty { null }
        }
    }

    fun setContacts(on: Boolean) {
        settings.setContacts(on)
        viewModelScope.launch {
            sync.run()
            refresh()
        }
    }

    /** Turns call or text reading on or off; turning on reads the phone at once and reports what it found. */
    fun setReading(calls: Boolean, on: Boolean, onRead: (ReadResult) -> Unit) {
        if (calls) settings.setCallLog(on) else settings.setTexts(on)
        if (on) viewModelScope.launch { onRead(sync.run()) }
    }

    fun deleteImported() {
        viewModelScope.launch { sync.deleteImported() }
    }
}

internal fun count(n: Int, one: String, many: String = one + "s") = "$n ${if (n == 1) one else many}"

/** What the first read after turning a switch on found, for a snackbar. */
fun readMessage(r: ReadResult): String {
    val who = count(r.people, "person", "people")
    return when {
        r.calls == 0 && r.texts == 0 -> "Nothing new matches anyone's number yet"
        r.texts == 0 -> "Added ${count(r.calls, "call")} for $who"
        r.calls == 0 -> "Added texts with $who"
        else -> "Added ${count(r.calls, "call")} and texts with $who"
    }
}

/** A switch backed by an Android permission: asks on the way on, and says so when Android has taken it away. */
@Composable
internal fun PermissionSwitch(title: String, detail: String, icon: ImageVector, permission: String, on: Boolean, setOn: (Boolean) -> Unit) {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(hasPermission(context, permission)) }
    LifecycleResumeEffect(Unit) {
        granted = hasPermission(context, permission)
        onPauseOrDispose {}
    }
    val ask = rememberPermissionAsk(permission) { ok ->
        granted = ok
        if (ok) setOn(true)
    }
    val blocked = on && !granted
    SwitchRow(title, if (blocked) "Not allowed. Tap to open app settings." else detail, on && granted, icon, warn = blocked) { want ->
        when {
            blocked -> openAppSettings(context)
            !want -> setOn(false)
            granted -> setOn(true)
            else -> ask()
        }
    }
}

/** Settings for everything Banyan reads from the phone, and deleting what it read. */
@Composable
internal fun PhoneSettings(
    onCalendars: () -> Unit,
    onDatesToMatch: () -> Unit,
    onAddDates: () -> Unit,
    onRead: (ReadResult) -> Unit,
    viewModel: PhoneSettingsViewModel = hiltViewModel()
) {
    val contacts by viewModel.contacts.collectAsStateWithLifecycle()
    val calls by viewModel.callLog.collectAsStateWithLifecycle()
    val texts by viewModel.texts.collectAsStateWithLifecycle()
    val sources by viewModel.sources.collectAsStateWithLifecycle()
    val toMatch by viewModel.toMatch.collectAsStateWithLifecycle()
    val imported by viewModel.imported.collectAsStateWithLifecycle()
    val calendarNames by viewModel.calendarNames.collectAsStateWithLifecycle()
    val addsTo by viewModel.addsTo.collectAsStateWithLifecycle()
    val account by viewModel.account.collectAsStateWithLifecycle()
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val readOnly by viewModel.readOnly.collectAsStateWithLifecycle()
    var pickAccount by remember { mutableStateOf(false) }
    // Picking where new people go needs Android's leave to write contacts; asked the first time.
    val askWrite = rememberPermissionAsk(Manifest.permission.WRITE_CONTACTS) { ok ->
        if (ok) {
            viewModel.refresh()
            pickAccount = true
        }
    }
    var confirmDelete by remember { mutableStateOf(false) }
    var deleting by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose {}
    }

    SettingsGroup("Contacts") {
        PermissionSwitch("Phone contacts", "Keeps linked people up to date", ContactIcon, Manifest.permission.READ_CONTACTS, contacts) {
            viewModel.setContacts(it)
        }
        if (contacts) {
            ClickRow("Account for new people", accounts.firstOrNull { it.matches(account) }?.label ?: "Pick one") {
                if (accounts.isEmpty()) askWrite() else pickAccount = true
            }
        }
    }
    SettingsGroup("Calendars") {
        ClickRow("Read dates from", calendarNames ?: "Off", CalendarIcon, onClick = onCalendars)
        if (sources.isNotEmpty()) {
            ClickRow(
                "Dates to match",
                if (toMatch.isEmpty()) "Nothing waiting" else "New or changed in your calendars",
                trailing = { if (toMatch.isNotEmpty()) CountBadge(toMatch.size) },
                onClick = onDatesToMatch
            )
        }
        ClickRow("Add dates to", addsTo ?: "Off", AddToCalendarIcon, onClick = onAddDates)
    }
    if (viewModel.logsAvailable || imported > 0) {
        SettingsGroup("Calls and texts") {
            if (viewModel.logsAvailable) {
                PermissionSwitch(
                    "Read call log",
                    "Calls show up in Activity",
                    Icons.Default.Call,
                    Manifest.permission.READ_CALL_LOG,
                    calls
                ) {
                    viewModel.setReading(calls = true, on = it, onRead = onRead)
                }
                PermissionSwitch("Read texts", "Who and when, never the words", TextIcon, Manifest.permission.READ_SMS, texts) {
                    viewModel.setReading(calls = false, on = it, onRead = onRead)
                }
            }
            if (imported > 0) {
                ClickRow("Delete what was read", "${count(imported, "entry", "entries")}. Ones you logged stay.", TrashIcon) {
                    deleting = imported
                    confirmDelete = true
                }
            }
        }
    }
    if (pickAccount) {
        val options = accounts.map { PickOption(it.id, it.label, it.detail) } +
            readOnly.map { PickOption(it, it, "Banyan can't write here", enabled = false) }
        PickSheet(
            "Account for new people",
            options,
            account.orEmpty(),
            { pickAccount = false },
            footer = "People you add in Banyan are saved to Contacts here."
        ) { viewModel.setAccount(it) }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete ${count(deleting, "entry", "entries")}?") },
            text = {
                Text(
                    if (calls || texts) {
                        "Reading is still on, so the phone's calls and texts come back the next time Banyan opens. Turn reading off first to keep them gone."
                    } else {
                        "Calls and texts read from the phone leave Activity. Ones you logged yourself stay."
                    }
                )
            },
            confirmButton = {
                TextButton({
                    viewModel.deleteImported()
                    confirmDelete = false
                }) { Text("Delete") }
            },
            dismissButton = { TextButton({ confirmDelete = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun CountBadge(n: Int) {
    Surface(shape = CircleShape, color = LocalContrast.current.accentFill, contentColor = LocalContrast.current.onAccentFill) {
        Box(Modifier.defaultMinSize(24.dp, 24.dp).padding(horizontal = 7.dp), contentAlignment = Alignment.Center) {
            Text(n.toString(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}
