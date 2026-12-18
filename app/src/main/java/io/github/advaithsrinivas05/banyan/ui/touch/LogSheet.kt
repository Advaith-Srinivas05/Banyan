package io.github.advaithsrinivas05.banyan.ui.touch

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.advaithsrinivas05.banyan.data.db.Interaction
import io.github.advaithsrinivas05.banyan.data.db.InteractionSource
import io.github.advaithsrinivas05.banyan.data.db.InteractionType
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.newId
import io.github.advaithsrinivas05.banyan.data.repo.KeepInTouchRepository
import io.github.advaithsrinivas05.banyan.data.repo.PhoneSync
import io.github.advaithsrinivas05.banyan.domain.since
import io.github.advaithsrinivas05.banyan.ui.common.strokeIcon
import io.github.advaithsrinivas05.banyan.ui.theme.accentButtonColors
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

val MeetIcon =
    strokeIcon("Met up", "M11 8a3 3 0 1 1-6 0a3 3 0 1 1 6 0M19 8a3 3 0 1 1-6 0a3 3 0 1 1 6 0M2 20c0-4 12-4 12 0M10 20c0-4 12-4 12 0")
val NoteIcon = strokeIcon("Note", "M6 3h9l4 4v14H6zM9 12h7M9 16h5")
val OtherIcon = strokeIcon("Other", "M7 12h.01M12 12h.01M17 12h.01")
val LogIcon = strokeIcon("Log", "M3 4h12v8H8.5L5.5 15v-3H3zM18 9h3v8h-2v3l-3-3h-5.5v-2")

/** What can be logged by hand, in the order offered. Texts read from the phone (Stage 7) show as SMS. */
enum class LogKind(val type: InteractionType, val label: String, val icon: ImageVector) {
    CALL(InteractionType.CALL, "Call", Icons.Default.Call),
    MESSAGE(InteractionType.MESSAGE, "Message", Icons.AutoMirrored.Filled.Send),
    MEET(InteractionType.MEET, "Met up", MeetIcon),
    OTHER(InteractionType.OTHER, "Other", OtherIcon),
    NOTE(InteractionType.NOTE, "Note", NoteIcon)
}

fun InteractionType.label() = when (this) {
    InteractionType.SMS -> "Text"
    else -> LogKind.entries.first { it.type == this }.label
}

fun InteractionType.icon() = LogKind.entries.firstOrNull { it.type == this }?.icon ?: Icons.AutoMirrored.Filled.Send

/** "Talked today", "Talked 3 days ago", or "Nothing logged yet". */
fun talkedLabel(last: Long?, now: Long = System.currentTimeMillis()) = when (val s = last?.let { since(it, now) }) {
    null -> "Nothing logged yet"
    "today", "yesterday" -> "Talked $s"
    else -> "Talked $s ago"
}

@HiltViewModel
class LogViewModel
@Inject
constructor(private val repo: KeepInTouchRepository, private val sync: PhoneSync) : ViewModel() {
    val last = repo.lastContacts.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    fun save(i: Interaction) {
        viewModelScope.launch { repo.log(i) }
    }

    fun delete(id: String) {
        viewModelScope.launch { repo.delete(id) }
    }

    /** Undoes deleting a phone entry, which also forgets it was deleted. */
    fun restore(i: Interaction) {
        viewModelScope.launch { sync.restore(i) }
    }
}

/** A call or text read from the phone: it can't be edited, only deleted, and a deleted one stays gone. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhoneEntrySheet(
    entry: Interaction,
    onDismiss: () -> Unit,
    onDeleted: (undo: () -> Unit) -> Unit,
    viewModel: LogViewModel = hiltViewModel()
) {
    ModalBottomSheet(onDismiss) {
        Column(
            Modifier.navigationBarsPadding().padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(entry.title(), style = MaterialTheme.typography.titleLarge)
            Text(whenLabel(entry), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                if (entry.source == InteractionSource.CALL_LOG) {
                    "From your phone's call log. Banyan read only the number, time and length."
                } else {
                    "From your phone's texts. Banyan read only who texted and when, never the message."
                },
                Modifier.padding(vertical = 8.dp),
                style = MaterialTheme.typography.bodyMedium
            )
            TextButton({
                viewModel.delete(entry.id)
                onDeleted { viewModel.restore(entry) }
                onDismiss()
            }) { Text("Delete from Activity", color = MaterialTheme.colorScheme.error) }
            Text(
                "It won't come back the next time the phone is read.",
                Modifier.padding(start = 12.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Logs a catch-up with [person], or edits [editing]. The date is required and the time optional: without one, today's
 * entry is stamped now (so it sorts by when it was logged) and an earlier day's at noon. [onDeleted] gets an undo. With
 * [also], the same new entry is logged for each of them too.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LogSheet(
    person: Person,
    onDismiss: () -> Unit,
    editing: Interaction? = null,
    onDeleted: (undo: () -> Unit) -> Unit = {},
    also: List<Person> = emptyList(),
    viewModel: LogViewModel = hiltViewModel()
) {
    val zone = ZoneId.systemDefault()
    val start = editing?.let { LocalDateTime.ofInstant(Instant.ofEpochMilli(it.timestamp), zone) }
    var kind by rememberSaveable { mutableStateOf(LogKind.entries.firstOrNull { it.type == editing?.type } ?: LogKind.CALL) }
    var date by rememberSaveable { mutableStateOf(start?.toLocalDate() ?: LocalDate.now()) }
    var time by rememberSaveable { mutableStateOf(start?.toLocalTime()?.takeIf { editing?.timeKnown == true }) }
    var note by rememberSaveable { mutableStateOf(editing?.note.orEmpty()) }
    var pickDate by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf(false) }
    val today = LocalDate.now()
    val name = if (also.isEmpty()) person.firstName ?: person.nicknames ?: person.lastName.orEmpty() else "${also.size + 1} people"

    ModalBottomSheet(onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                if (editing ==
                    null
                ) {
                    "Log a catch-up with $name"
                } else {
                    "Edit catch-up with $name"
                },
                style = MaterialTheme.typography.titleLarge
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LogKind.entries.forEach { k ->
                    FilterChip(kind == k, { kind = k }, { Text(k.label) }, leadingIcon = { Icon(k.icon, null, Modifier.size(18.dp)) })
                }
            }
            if (kind == LogKind.NOTE) {
                Text(
                    "Notes don't count as talking.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text("When", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(date == today, { date = today }, { Text("Today") })
                FilterChip(date == today.minusDays(1), { date = today.minusDays(1) }, { Text("Yesterday") })
                val other = date.isBefore(today.minusDays(1))
                FilterChip(
                    other,
                    { pickDate = true },
                    { Text(if (other) date.format(DateTimeFormatter.ofPattern("d MMM yyyy")) else "Pick a date") },
                    leadingIcon = { Icon(Icons.Default.DateRange, null, Modifier.size(18.dp)) }
                )
                val t = time
                if (t == null) {
                    AssistChip({ pickTime = true }, { Text("Add time") })
                } else {
                    InputChip(true, { pickTime = true }, { Text(t.format(DateTimeFormatter.ofPattern("HH:mm"))) })
                    IconButton({ time = null }) { Icon(Icons.Default.Close, "Remove time") }
                }
            }
            OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), label = { Text("Note (optional)") }, minLines = 2)
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (editing != null) {
                    TextButton({
                        viewModel.delete(editing.id)
                        onDeleted { viewModel.save(editing) }
                        onDismiss()
                    }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                }
                Spacer(Modifier.weight(1f))
                Button(
                    {
                        val t = time
                        val at = when {
                            t != null -> date.atTime(t)
                            date == today -> LocalDateTime.now()
                            else -> date.atTime(LocalTime.NOON)
                        }.atZone(zone).toInstant().toEpochMilli()
                        val i = (editing ?: Interaction(personId = person.id, type = kind.type, timestamp = at))
                            .copy(type = kind.type, timestamp = at, timeKnown = t != null, note = note.trim().ifEmpty { null })
                        viewModel.save(i)
                        also.forEach { viewModel.save(i.copy(id = newId(), personId = it.id)) }
                        onDismiss()
                    },
                    colors = accentButtonColors()
                ) { Text("Save") }
            }
        }
    }

    if (pickDate) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) =
                    !Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate().isAfter(LocalDate.now())

                override fun isSelectableYear(year: Int) = year <= LocalDate.now().year
            }
        )
        DatePickerDialog(
            { pickDate = false },
            confirmButton = {
                TextButton({
                    state.selectedDateMillis?.let { date = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }
                    pickDate = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton({ pickDate = false }) { Text("Cancel") } }
        ) { DatePicker(state) }
    }
    if (pickTime) {
        val now = time ?: LocalTime.now()
        val state = rememberTimePickerState(now.hour, now.minute)
        AlertDialog(
            { pickTime = false },
            confirmButton = {
                TextButton({
                    time = LocalTime.of(state.hour, state.minute)
                    pickTime = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton({ pickTime = false }) { Text("Cancel") } },
            text = { TimePicker(state) }
        )
    }
}
