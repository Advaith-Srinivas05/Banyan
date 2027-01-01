package io.github.advaithsrinivas05.banyan.ui.touch

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.advaithsrinivas05.banyan.R
import io.github.advaithsrinivas05.banyan.data.db.Interaction
import io.github.advaithsrinivas05.banyan.data.db.InteractionSource
import io.github.advaithsrinivas05.banyan.data.db.InteractionType
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.repo.KeepInTouchRepository
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.data.repo.PhoneSync
import io.github.advaithsrinivas05.banyan.domain.ago
import io.github.advaithsrinivas05.banyan.ui.common.Avatar
import io.github.advaithsrinivas05.banyan.ui.common.clockTime
import io.github.advaithsrinivas05.banyan.ui.common.shortName
import io.github.advaithsrinivas05.banyan.ui.common.strokeIcon
import io.github.advaithsrinivas05.banyan.ui.people.NewPersonIcon
import io.github.advaithsrinivas05.banyan.ui.people.PeoplePick
import io.github.advaithsrinivas05.banyan.ui.people.PeoplePicker
import io.github.advaithsrinivas05.banyan.ui.settings.CalendarIcon
import io.github.advaithsrinivas05.banyan.ui.settings.ClockIcon
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import io.github.advaithsrinivas05.banyan.ui.theme.accentButtonColors
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

val MeetIcon =
    strokeIcon("Met up", "M11 8a3 3 0 1 1-6 0a3 3 0 1 1 6 0M19 8a3 3 0 1 1-6 0a3 3 0 1 1 6 0M2 20c0-4 12-4 12 0M10 20c0-4 12-4 12 0")
val NoteIcon = strokeIcon("Note", "M6 3h9l4 4v14H6zM9 12h7M9 16h5")
val OtherIcon = strokeIcon(
    "Other",
    "M6 12a.5.5 0 1 0 1 0a.5.5 0 1 0-1 0M11.5 12a.5.5 0 1 0 1 0a.5.5 0 1 0-1 0M17 12a.5.5 0 1 0 1 0a.5.5 0 1 0-1 0"
)
val LogIcon = strokeIcon("Log", "M3 4h12v8H8.5L5.5 15v-3H3zM18 9h3v8h-2v3l-3-3h-5.5v-2")

/** What can be logged by hand, in the order offered. */
enum class LogKind(val type: InteractionType, val label: String, val icon: ImageVector) {
    CALL(InteractionType.CALL, "Call", Icons.Default.Call),
    MESSAGE(InteractionType.MESSAGE, "Message", Icons.AutoMirrored.Filled.Send),
    MEET(InteractionType.MEET, "Met up", MeetIcon),
    OTHER(InteractionType.OTHER, "Other", OtherIcon)
}

fun InteractionType.label() = when (this) {
    InteractionType.SMS -> "Text"
    InteractionType.NOTE -> "Note"
    else -> LogKind.entries.first { it.type == this }.label
}

fun InteractionType.icon() = when (this) {
    InteractionType.NOTE -> NoteIcon
    else -> LogKind.entries.firstOrNull { it.type == this }?.icon ?: Icons.AutoMirrored.Filled.Send
}

/** "Talked today", "Talked 3 days ago", or "Nothing logged yet". */
fun talkedLabel(last: Long?, now: Long = System.currentTimeMillis()) = last?.let { "Talked ${ago(it, now)}" } ?: "Nothing logged yet"

@HiltViewModel
class LogViewModel
@Inject
constructor(private val repo: KeepInTouchRepository, private val sync: PhoneSync, persons: PersonRepository) :
    ViewModel() {
    val last = repo.lastContacts.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** Everyone in Banyan by id, for the drawer's names; null until read. */
    val people = persons.people().map { all -> all.associateBy { it.id } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    suspend fun together(i: Interaction) = repo.together(i)

    /** Logs [what] with [people], in place of [old] when editing; [onDone] gets what was saved. */
    fun save(what: Interaction, people: List<String>, old: List<Interaction>, onDone: (List<Interaction>) -> Unit) {
        viewModelScope.launch { onDone(repo.logTogether(what, people, old)) }
    }

    fun deleteTogether(entries: List<Interaction>) {
        viewModelScope.launch { repo.deleteTogether(entries) }
    }

    fun restoreTogether(entries: List<Interaction>) {
        viewModelScope.launch { repo.restoreTogether(entries) }
    }

    fun delete(id: String) {
        viewModelScope.launch { repo.delete(id) }
    }

    /** Undoes deleting a phone entry, which also forgets it was deleted. */
    fun restore(i: Interaction) {
        viewModelScope.launch { sync.restore(i) }
    }
}

/** What [LogFlow] has open, if anything. */
@Stable
class Logging {
    internal sealed interface Step {
        data object Who : Step

        data class New(val people: List<String>) : Step

        data class Entry(val entry: Interaction) : Step
    }

    internal var step by mutableStateOf<Step?>(null)

    /** Asks who it was with first. */
    fun pick() {
        step = Step.Who
    }

    /** Opens the drawer for a new catch-up with [people]. */
    fun log(people: List<String>) {
        step = Step.New(people)
    }

    /** Opens the drawer on [entry], along with everyone who shares it. */
    fun edit(entry: Interaction) {
        step = Step.Entry(entry)
    }
}

/** "4 people", or the one person's first name. */
private fun whom(ids: List<String>, people: Map<String, Person>) =
    if (ids.size == 1) people[ids.first()]?.shortName.orEmpty() else "${ids.size} people"

/**
 * Logging from start to end: who with, the drawer, then a message on [snackbar] to edit it from, or undo deleting it.
 * [onClose] is called whenever the drawer closes.
 */
@Composable
fun LogFlow(logging: Logging, snackbar: SnackbarHostState, onClose: () -> Unit = {}, viewModel: LogViewModel = hiltViewModel()) {
    val scope = rememberCoroutineScope()
    val people = viewModel.people.collectAsStateWithLifecycle().value ?: return
    fun say(text: String, action: String, onAction: () -> Unit) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val result = snackbar.showSnackbar(text, action, withDismissAction = true, duration = SnackbarDuration.Long)
            if (result == SnackbarResult.ActionPerformed) onAction()
        }
    }
    val close = {
        logging.step = null
        onClose()
    }

    @Composable
    fun Sheet(with: List<String>, old: List<Interaction>) = LogSheet(
        with,
        people,
        old,
        onSave = { what, ids ->
            close()
            viewModel.save(what, ids, old) { saved ->
                val said = if (old.isEmpty()) "Logged for ${whom(ids, people)}" else "Catch-up changed"
                say(said, "Edit") { logging.edit(saved.first()) }
            }
        },
        onDelete = {
            close()
            viewModel.deleteTogether(old)
            say(if (old.size > 1) "Catch-up deleted for ${old.size} people" else "Catch-up deleted", "Undo") {
                viewModel.restoreTogether(old)
            }
        },
        onDismiss = close
    )

    when (val step = logging.step) {
        null -> Unit
        Logging.Step.Who -> WhoPicker(people, emptyList(), { if (it == 1) "Log for 1 person" else "Log for $it people" }, close) {
            logging.log(it)
        }
        is Logging.Step.New -> Sheet(step.people, emptyList())
        is Logging.Step.Entry -> if (step.entry.source == InteractionSource.MANUAL) {
            val old by produceState<List<Interaction>?>(null, step.entry) { value = viewModel.together(step.entry) }
            old?.let { all -> Sheet(all.map { it.personId }.sortedBy { people[it]?.shortName?.lowercase() }, all) }
        } else {
            PhoneEntrySheet(step.entry, close, onDeleted = { undo -> say("Deleted from Activity", "Undo", undo) }, viewModel)
        }
    }
}

/** The People list with [ticked] picked, to say who a catch-up was with. */
@Composable
private fun WhoPicker(
    people: Map<String, Person>,
    ticked: List<String>,
    button: (Int) -> String,
    onDismiss: () -> Unit,
    onPick: (List<String>) -> Unit
) {
    val me = people.values.firstOrNull { it.isMe }?.id
    PeoplePicker(PeoplePick.Many("Who was it?", button, ticked, me), "log", onDismiss, onPickMany = onPick)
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

/** The drawer's rows that open in place. */
private enum class LogRow { WHO, HOW, WHEN, NOTE }

private val DAY = DateTimeFormatter.ofPattern("d MMM")

private fun dayName(date: LocalDate, today: LocalDate) = when {
    date == today -> "Today"
    date == today.minusDays(1) -> "Yesterday"
    date.year == today.year -> date.format(DAY)
    else -> date.format(DateTimeFormatter.ofPattern("d MMM yyyy"))
}

/**
 * Logs a catch-up with [with], or edits the one in [editing]: a row each for who, how, when, the time and a note. The
 * time is optional: without one, today's entry is stamped now (so it sorts by when it was logged) and an earlier day's at
 * noon. [onSave] gets the entry to copy for everyone, and who they are.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LogSheet(
    with: List<String>,
    people: Map<String, Person>,
    editing: List<Interaction>,
    onSave: (Interaction, List<String>) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        LogDrawer(with, people, editing, onSave, onDelete)
    }
}

/** What's inside [LogSheet]. */
@Composable
internal fun LogDrawer(
    with: List<String>,
    people: Map<String, Person>,
    editing: List<Interaction>,
    onSave: (Interaction, List<String>) -> Unit,
    onDelete: () -> Unit,
    today: LocalDate = LocalDate.now()
) {
    val zone = ZoneId.systemDefault()
    val old = editing.firstOrNull()
    val start = old?.let { LocalDateTime.ofInstant(Instant.ofEpochMilli(it.timestamp), zone) }
    var who by rememberSaveable { mutableStateOf(with) }
    // Null until picked: a call with one person, a meet-up with several.
    var picked by rememberSaveable { mutableStateOf(old?.type) }
    val type = picked ?: if (who.size > 1) InteractionType.MEET else InteractionType.CALL
    var way by rememberSaveable { mutableStateOf(old?.way.orEmpty()) }
    var date by rememberSaveable { mutableStateOf(start?.toLocalDate() ?: today) }
    var time by rememberSaveable { mutableStateOf(start?.toLocalTime()?.takeIf { old.timeKnown }) }
    var note by rememberSaveable { mutableStateOf(old?.note.orEmpty()) }
    var open by rememberSaveable { mutableStateOf(LogRow.HOW.takeIf { old == null }) }
    var pickWho by remember { mutableStateOf(false) }
    var pickDate by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val locale = LocalConfiguration.current.locales[0]
    fun tap(row: LogRow) {
        focus.clearFocus()
        open = if (open == row) null else row
    }

    Column(
        Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(Modifier.padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    if (old == null) "Log a catch-up" else "Edit catch-up",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                if (editing.size > 1) {
                    Text(
                        "Changes it for everyone in it",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (old != null) {
                IconButton(onDelete) { Icon(Icons.Default.Delete, "Delete", tint = MaterialTheme.colorScheme.error) }
            }
        }
        Card(
            Modifier.weight(1f, fill = false),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.onSurface),
            border = LocalContrast.current.cardBorder
        ) {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                val names = who.map { people[it]?.shortName.orEmpty() }
                val whoText = when (names.size) {
                    1 -> names[0]
                    2 -> "${names[0]} and ${names[1]}"
                    else -> "${names[0]} and ${names.size - 1} more"
                }
                Field(painterResource(R.drawable.ic_nav_groups), "Who", whoText, { tap(LogRow.WHO) }, open == LogRow.WHO) {
                    WhoRow(who.mapNotNull(people::get), onAdd = { pickWho = true }) { who = who - it }
                }
                HorizontalDivider()
                val how = if (type == InteractionType.OTHER) way.trim().ifEmpty { type.label() } else type.label()
                Field(rememberVectorPainter(LogIcon), "How", how, { tap(LogRow.HOW) }, open == LogRow.HOW) {
                    Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LogKind.entries.forEach { k ->
                            Choice(type == k.type, k.label, {
                                picked = k.type
                                if (k != LogKind.OTHER) open = null
                            }) { Icon(k.icon, null, Modifier.size(22.dp)) }
                        }
                    }
                    if (type == InteractionType.OTHER) {
                        TypedField(way, { way = it }, "What was it?", singleLine = true) { tap(LogRow.HOW) }
                    }
                }
                HorizontalDivider()
                Field(rememberVectorPainter(CalendarIcon), "When", dayName(date, today), { tap(LogRow.WHEN) }, open == LogRow.WHEN) {
                    Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Choice(date < today.minusDays(4), "Older", { pickDate = true }) { Icon(CalendarIcon, null, Modifier.size(22.dp)) }
                        (4L downTo 0).map(today::minusDays).forEach { d ->
                            val name = if (d == today) "Today" else d.dayOfWeek.getDisplayName(TextStyle.SHORT, locale)
                            Choice(date == d, name, {
                                date = d
                                open = null
                            }) { Text("${d.dayOfMonth}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
                        }
                    }
                }
                HorizontalDivider()
                Field(
                    rememberVectorPainter(ClockIcon),
                    "Time",
                    time?.let { clockTime(LocalContext.current, it) } ?: "Not set",
                    { pickTime = true },
                    onClear = if (time == null) null else ({ time = null })
                )
                HorizontalDivider()
                val said = note.trim().lineSequence().first()
                Field(rememberVectorPainter(NoteIcon), "Note", said.ifEmpty { "Add" }, { tap(LogRow.NOTE) }, open == LogRow.NOTE) {
                    TypedField(note, { note = it }, "Add a note")
                }
            }
        }
        Button(
            {
                val t = time
                val at = when {
                    t != null -> date.atTime(t)
                    // Editing something else about one from today keeps when it was logged.
                    date == today -> start?.takeIf { it.toLocalDate() == today && !old.timeKnown } ?: LocalDateTime.now()
                    else -> date.atTime(LocalTime.NOON)
                }.atZone(zone).toInstant().toEpochMilli()
                val what = Interaction(
                    personId = who.first(),
                    type = type,
                    timestamp = at,
                    note = note.trim().ifEmpty { null },
                    timeKnown = t != null,
                    way = way.trim().takeIf { it.isNotEmpty() && type == InteractionType.OTHER }
                )
                onSave(what, who)
            },
            Modifier.fillMaxWidth().heightIn(min = 52.dp),
            colors = accentButtonColors()
        ) { Text(if (old == null) "Log for ${whom(who, people)}" else "Save") }
    }

    if (pickWho) {
        WhoPicker(people, who, { "Done" }, { pickWho = false }) {
            who = it
            pickWho = false
        }
    }
    if (pickDate) {
        PastDateDialog(date, { pickDate = false }) {
            date = it
            pickDate = false
            open = null
        }
    }
    if (pickTime) {
        TimeDialog(time ?: LocalTime.now(), { pickTime = false }) {
            time = it
            pickTime = false
        }
    }
}

/** Everyone in [who] in a row that scrolls, each with a cross while there are several, beside a button to add more. */
@Composable
private fun WhoRow(who: List<Person>, onAdd: () -> Unit, onRemove: (String) -> Unit) = Row(verticalAlignment = Alignment.CenterVertically) {
    Row(Modifier.weight(1f).horizontalScroll(rememberScrollState())) {
        who.forEach { p ->
            Column(
                Modifier.width(60.dp).clip(RoundedCornerShape(14.dp)).clickable(who.size > 1) { onRemove(p.id) }.padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box {
                    Avatar(p, 42.dp)
                    if (who.size > 1) {
                        Icon(
                            Icons.Default.Close,
                            "Remove ${p.shortName}",
                            Modifier.align(Alignment.TopEnd)
                                .offset(5.dp, (-3).dp)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape)
                                .padding(2.dp)
                                .background(MaterialTheme.colorScheme.inverseSurface, CircleShape)
                                .padding(3.dp)
                                .size(12.dp),
                            tint = MaterialTheme.colorScheme.inverseOnSurface
                        )
                    }
                }
                Text(p.shortName, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
    val fill = LocalContrast.current
    FilledIconButton(
        onAdd,
        Modifier.padding(start = 8.dp),
        colors = IconButtonDefaults.filledIconButtonColors(fill.accentFill, fill.onAccentFill)
    ) { Icon(NewPersonIcon, "Add people") }
}

/** One line of the drawer: what it is, what it says now, and with [open] the choices under it. [onClear] empties it. */
@Composable
private fun Field(
    icon: Painter,
    label: String,
    value: String,
    onClick: () -> Unit,
    open: Boolean = false,
    onClear: (() -> Unit)? = null,
    choices: (@Composable ColumnScope.() -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { if (choices != null) stateDescription = if (open) "Open" else "Closed" }
            .heightIn(min = 56.dp)
            .padding(start = 14.dp, end = if (onClear == null) 12.dp else 0.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(icon, null, Modifier.size(22.dp), tint = colors.primary)
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Text(
            value,
            Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (onClear != null) {
            IconButton(onClear) { Icon(Icons.Default.Close, "Remove time", Modifier.size(20.dp), tint = colors.onSurfaceVariant) }
        } else {
            val arrow = when {
                choices == null -> Icons.AutoMirrored.Filled.KeyboardArrowRight
                open -> Icons.Default.KeyboardArrowUp
                else -> Icons.Default.KeyboardArrowDown
            }
            Icon(arrow, null, Modifier.size(20.dp), tint = colors.onSurfaceVariant)
        }
    }
    if (choices != null) {
        AnimatedVisibility(open) {
            Column(
                Modifier.padding(start = 10.dp, end = 10.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = choices
            )
        }
    }
}

/** One of a row of equal tiles: [mark] with [label] under it. */
@Composable
private fun RowScope.Choice(on: Boolean, label: String, onClick: () -> Unit, mark: @Composable () -> Unit) {
    val fill = LocalContrast.current
    Surface(
        Modifier.weight(1f).selectable(on, role = Role.RadioButton, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (on) fill.accentFill else MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = if (on) fill.onAccentFill else MaterialTheme.colorScheme.onSurface,
        border = if (on) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            Modifier.padding(horizontal = 2.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                // An unseen number, so a tile with an icon is as tall as one with a day.
                Text("0", Modifier.alpha(0f).clearAndSetSemantics {}, style = MaterialTheme.typography.titleMedium)
                mark()
            }
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = 13.sp)
            )
        }
    }
}

/** A text box ready to type in as soon as it shows. */
@Composable
private fun TypedField(value: String, onChange: (String) -> Unit, hint: String, singleLine: Boolean = false, onDone: () -> Unit = {}) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    OutlinedTextField(
        value,
        onChange,
        Modifier.fillMaxWidth().focusRequester(focus),
        placeholder = { Text(hint) },
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 2,
        maxLines = if (singleLine) 1 else 5,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = if (singleLine) ImeAction.Done else ImeAction.Default
        ),
        keyboardActions = KeyboardActions(onDone = { onDone() })
    )
}

/** Picks a day up to today. */
@Composable
private fun PastDateDialog(date: LocalDate, onDismiss: () -> Unit, onPick: (LocalDate) -> Unit) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) =
                !Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate().isAfter(LocalDate.now())

            override fun isSelectableYear(year: Int) = year <= LocalDate.now().year
        }
    )
    DatePickerDialog(
        onDismiss,
        confirmButton = {
            TextButton({
                state.selectedDateMillis?.let { onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) } ?: onDismiss()
            }) { Text("OK") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } }
    ) { DatePicker(state) }
}

@Composable
private fun TimeDialog(time: LocalTime, onDismiss: () -> Unit, onPick: (LocalTime) -> Unit) {
    val state = rememberTimePickerState(time.hour, time.minute)
    AlertDialog(
        onDismiss,
        confirmButton = { TextButton({ onPick(LocalTime.of(state.hour, state.minute)) }) { Text("OK") } },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } },
        text = { TimePicker(state) }
    )
}
