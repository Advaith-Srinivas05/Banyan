package io.github.advaithsrinivas05.banyan.ui.phone

import android.Manifest
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.CalendarSending
import io.github.advaithsrinivas05.banyan.data.repo.CalendarSender
import io.github.advaithsrinivas05.banyan.data.system.PhoneCalendar
import io.github.advaithsrinivas05.banyan.domain.SendKind
import io.github.advaithsrinivas05.banyan.ui.common.strokeIcon
import io.github.advaithsrinivas05.banyan.ui.settings.SettingsGroup
import io.github.advaithsrinivas05.banyan.ui.settings.SwitchRow
import io.github.advaithsrinivas05.banyan.ui.settings.openAppSettings
import io.github.advaithsrinivas05.banyan.ui.theme.BarEdge
import io.github.advaithsrinivas05.banyan.ui.theme.pageTopAppBarColors
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

val AddToCalendarIcon = strokeIcon(
    "Add to a calendar",
    "M5 5h14a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2zM3 10h18M8 3v4M16 3v4M12 12.5v5M9.5 15h5"
)

private val PERMISSIONS = arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)

@HiltViewModel
class AddDatesViewModel @Inject constructor(private val settings: AppSettings, private val sender: CalendarSender) : ViewModel() {
    val sending = settings.sending
    val calendars = MutableStateFlow<List<PhoneCalendar>>(emptyList())

    /** How many dates of each kind there are to add. */
    val counts = MutableStateFlow<Map<SendKind, Int>>(emptyMap())
    val allowed = MutableStateFlow(sender.allowed())

    /** Called whenever the page shows, since access can change in Android's settings. */
    fun refresh() {
        allowed.value = sender.allowed()
        viewModelScope.launch {
            val remember = settings.rememberDeceased.value
            counts.value = sender.dates().filter { it.eligible(remember) }.groupingBy { it.kind }.eachCount()
            if (allowed.value) calendars.value = sender.calendars()
        }
    }

    fun change(change: (CalendarSending) -> CalendarSending) = settings.setSending(change)
}

/** Whether Banyan's dates go to a calendar, which one, and what is added. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddDatesScreen(onBack: () -> Unit, viewModel: AddDatesViewModel = hiltViewModel()) {
    val activity = LocalActivity.current
    val sending by viewModel.sending.collectAsStateWithLifecycle()
    val calendars by viewModel.calendars.collectAsStateWithLifecycle()
    val counts by viewModel.counts.collectAsStateWithLifecycle()
    val allowed by viewModel.allowed.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose {}
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { answers ->
        viewModel.refresh()
        val denied = answers.filterValues { !it }.keys
        when {
            denied.isEmpty() -> viewModel.change { it.copy(on = true) }
            // Android stops asking after two refusals; its settings are the only way left.
            activity != null &&
                denied.none {
                    ActivityCompat.shouldShowRequestPermissionRationale(activity, it)
                } -> openAppSettings(activity)
        }
    }
    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("Add dates to") },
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
            ).verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp)
        ) {
            AddDates(sending, calendars, counts, allowed, {
                if (allowed) viewModel.change { it.copy(on = true) } else ask.launch(PERMISSIONS)
            }, viewModel::change)
        }
    }
}

@Composable
internal fun AddDates(
    sending: CalendarSending,
    calendars: List<PhoneCalendar>,
    counts: Map<SendKind, Int>,
    allowed: Boolean,
    onTurnOn: () -> Unit,
    onChange: ((CalendarSending) -> CalendarSending) -> Unit
) {
    val on = sending.on && allowed
    val blocked = sending.on && !allowed
    val unset = on && sending.calendar == null
    SettingsGroup(null) {
        SwitchRow(
            "Add Banyan's dates",
            when {
                blocked -> "Not allowed. Tap to fix."
                unset -> "Pick a calendar below"
                else -> "Yearly, in your calendar"
            },
            on,
            AddToCalendarIcon,
            warn = blocked || unset
        ) { want -> if (want) onTurnOn() else onChange { it.copy(on = false) } }
    }
    if (on) {
        SettingsGroup("Calendar") {
            CalendarChoice(calendars, sending.calendar) { key -> onChange { it.copy(calendar = key) } }
        }
        SettingsGroup("What to add") {
            SendKind.entries.forEach { kind ->
                SourceRow(kind.label, (counts[kind] ?: 0).toString(), kind in sending.kinds) { tick ->
                    onChange { it.copy(kinds = if (tick) it.kinds + kind else it.kinds - kind) }
                }
            }
        }
        Text(
            "Google Calendar may already show birthdays your contacts have. Dates that came from a calendar aren't added again. " +
                "You can pick another calendar for any date when you edit someone. Turning this off removes what Banyan added.",
            Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** One row per account that opens to its calendars, to pick one. [usual] is marked as such. */
@Composable
internal fun CalendarChoice(calendars: List<PhoneCalendar>, picked: String?, usual: String? = null, onPick: (String) -> Unit) {
    val accounts = calendars.groupBy { it.account }
    val start = calendars.firstOrNull { it.key == picked }?.account ?: accounts.keys.singleOrNull()
    // The calendars arrive after the page does, and opening the right one waits for them.
    var open by rememberSaveable(accounts.keys.size) { mutableStateOf(listOfNotNull(start)) }
    accounts.entries.forEachIndexed { i, (account, cals) ->
        key(account) {
            if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            val detail = cals.firstOrNull { it.key == picked }?.name ?: if (cals.size == 1) "1 calendar" else "${cals.size} calendars"
            AccountRow(account, detail, account in open, { open = if (account in open) open - account else open + account }) {
                AccountLetter(account)
            }
            AnimatedVisibility(account in open) {
                Column(Modifier.padding(bottom = 8.dp)) {
                    cals.sortedBy { !it.canAdd }.forEach { c ->
                        val note = when {
                            !c.canAdd -> "Can't add here"
                            c.key == usual -> "Usual"
                            else -> ""
                        }
                        SourceRow(c.name, note, c.key == picked, enabled = c.canAdd, radio = true) { onPick(c.key) }
                    }
                }
            }
        }
    }
}

/** Picks the calendar for one date; [what] is "birthday", "anniversary" or "date". Null means it isn't added. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CalendarSheet(
    what: String,
    calendars: List<PhoneCalendar>,
    picked: String?,
    usual: String?,
    onDismiss: () -> Unit,
    onPick: (String?) -> Unit
) = ModalBottomSheet(onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
    Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 16.dp)) {
        Text(
            "Calendar for this $what",
            Modifier.padding(start = 24.dp, end = 24.dp, bottom = 8.dp),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        fun pick(key: String?) {
            onPick(key)
            onDismiss()
        }
        SourceRow("Don't add it", "", picked == null, radio = true) { pick(null) }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        CalendarChoice(calendars, picked, usual, ::pick)
        Text(
            "The usual calendar is set in Settings.",
            Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
