package io.github.advaithsrinivas05.banyan.ui.touch

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.advaithsrinivas05.banyan.data.db.Interaction
import io.github.advaithsrinivas05.banyan.data.db.InteractionSource
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.talked
import io.github.advaithsrinivas05.banyan.data.repo.KeepInTouch
import io.github.advaithsrinivas05.banyan.data.repo.KeepInTouchRepository
import io.github.advaithsrinivas05.banyan.domain.DAY_MS
import io.github.advaithsrinivas05.banyan.domain.Direction
import io.github.advaithsrinivas05.banyan.domain.SNOOZE_FOREVER
import io.github.advaithsrinivas05.banyan.domain.contactStats
import io.github.advaithsrinivas05.banyan.domain.everyLabel
import io.github.advaithsrinivas05.banyan.domain.listed
import io.github.advaithsrinivas05.banyan.domain.since
import io.github.advaithsrinivas05.banyan.ui.common.clockTime
import io.github.advaithsrinivas05.banyan.ui.common.shortName
import io.github.advaithsrinivas05.banyan.ui.common.strokeIcon
import io.github.advaithsrinivas05.banyan.ui.settings.SyncIcon
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** How often to keep in touch, as picked in [IntervalSheet]. */
sealed interface Often {
    data object Follow : Often

    data object Off : Often

    data class Every(val days: Int) : Often
}

/** Saves how often to keep in touch with someone. */
suspend fun KeepInTouchRepository.set(personId: String, often: Often) {
    when (often) {
        Often.Follow -> setPerson(personId, null)
        Often.Off -> turnOff(personId)
        is Often.Every -> setPerson(personId, often.days)
    }
}

private val PRESETS = listOf(7, 14, 30, 90, 180, 365)

// The timeline is part of the profile's scroll, so it starts short and grows on request.
private const val FIRST_ROWS = 10
private const val MORE_ROWS = 20

/** [others] is who else was in each shared catch-up, by its shared id. */
data class ActivityState(val entries: List<Interaction>, val keep: KeepInTouch, val others: Map<String, List<String>> = emptyMap())

@HiltViewModel(assistedFactory = ActivityViewModel.Factory::class)
class ActivityViewModel
@AssistedInject
constructor(@Assisted private val personId: String, private val repo: KeepInTouchRepository) :
    ViewModel() {
    @AssistedFactory
    interface Factory {
        fun create(personId: String): ActivityViewModel
    }

    val state = combine(repo.forPerson(personId), repo.state, repo.sharedBy(personId)) { e, k, shared ->
        val others = shared.filter { it.personId != personId }.groupBy({ it.sharedId!! }, { k.people[it.personId]?.shortName.orEmpty() })
        ActivityState(e, k, others.mapValues { it.value.sorted() })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun set(often: Often) {
        viewModelScope.launch { repo.set(personId, often) }
    }

    fun snooze(until: Long?) {
        viewModelScope.launch { repo.snooze(personId, until) }
    }
}

private val CallOutIcon = strokeIcon("Outgoing call", "M7 17L17 7M9 7h8v8")
private val CallInIcon = strokeIcon("Incoming call", "M17 7L7 17M7 9v8h8")
private val CallMissedIcon = strokeIcon("Missed call", "M4 8l7 7l9-9M4 8h5M4 8v5")

private fun minutes(sec: Int) = if (sec < 60) "$sec sec" else "${(sec + 30) / 60} min"

/** What a phone entry says happened: "Outgoing call, 12 min", "Missed call", "Texted both ways"; manual ones keep their type. */
fun Interaction.title(): String {
    val sec = durationSec ?: 0
    return when {
        source == InteractionSource.CALL_LOG && direction == Direction.OUT -> if (sec > 0) "Outgoing call, ${minutes(sec)}" else "No answer"
        source == InteractionSource.CALL_LOG -> if (sec > 0) "Incoming call, ${minutes(sec)}" else "Missed call"
        source == InteractionSource.SMS_LOG -> when (direction) {
            Direction.OUT -> "You texted"
            Direction.IN -> "They texted"
            else -> "Texted both ways"
        }
        else -> way ?: type.label()
    }
}

private fun Interaction.icon() = when {
    source != InteractionSource.CALL_LOG -> type.icon()
    (durationSec ?: 0) == 0 -> CallMissedIcon
    direction == Direction.OUT -> CallOutIcon
    else -> CallInIcon
}

/** "Arjun, Meera and Priya". */
/** "Fri 4 Dec, 18:30" or "6:30 PM", or just the day when no time was logged. */
@Composable
fun whenLabel(i: Interaction, zone: ZoneId = ZoneId.systemDefault()): String {
    val t = Instant.ofEpochMilli(i.timestamp).atZone(zone)
    val day = t.format(DateTimeFormatter.ofPattern("EEE d MMM"))
    return if (i.timeKnown) "$day, ${clockTime(LocalContext.current, t.toLocalTime())}" else day
}

/** "Snoozed until 13 Dec", or just "Snoozed" when it lasts until turned back on. */
fun snoozeLabel(until: Long) = if (until == SNOOZE_FOREVER) {
    "Snoozed"
} else {
    "Snoozed until " + Instant.ofEpochMilli(until).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("d MMM"))
}

/** A profile's Activity tab: how often you talk, the keep-in-touch setting, and everything logged, newest first. */
@Composable
fun ActivityTab(person: Person, viewModel: ActivityViewModel, onEdit: (Interaction) -> Unit) {
    val s = viewModel.state.collectAsStateWithLifecycle().value ?: return
    val now = System.currentTimeMillis()
    val talks = s.entries.filter { it.talked }
    val stats = contactStats(talks.map { it.timestamp }, now)
    var picking by remember { mutableStateOf(false) }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val last = stats.last?.let { since(it, now) }
        Stat("Since you talked", last?.replaceFirstChar { it.uppercase() } ?: "Never", Modifier.weight(1f))
        Stat("This year", stats.thisYear.toString(), Modifier.weight(1f))
        Stat("Usually", stats.averageGap?.let { "every ${it.coerceAtLeast(1)}d" } ?: "Not yet", Modifier.weight(1f))
    }

    val own = s.keep.personRules[person.id]
    val interval = s.keep.intervals[person.id]
    val snoozed = own?.snoozedUntil?.takeIf { it > now }
    Card(
        { picking = true },
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = LocalContrast.current.cardBorder
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Keep in touch", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            val (value, detail) = when {
                own?.enabled == false -> "Never" to "Off your catch-up list."
                interval != null -> {
                    val from = interval.group?.let { s.keep.tags[it]?.name }?.let { ", from $it" }.orEmpty()
                    val start = s.keep.last[person.id] ?: maxOf(interval.since, person.createdAt)
                    val due = start + interval.days * DAY_MS
                    everyLabel(interval.days).replaceFirstChar { it.uppercase() } + from to
                        if (due <= now) "Time to catch up." else "Next catch-up by ${dayLabel(due)}."
                }
                else -> "Not set" to "Tap to choose how often."
            }
            Text(value, style = MaterialTheme.typography.bodyLarge)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (snoozed != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(snoozeLabel(snoozed), Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                    TextButton({ viewModel.snooze(null) }) { Text("Turn back on") }
                }
            }
        }
    }

    if (s.entries.isEmpty()) {
        Text(
            "Nothing logged yet. Tap Log after a call or a meet-up.",
            Modifier.fillMaxWidth().padding(vertical = 24.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    val zone = ZoneId.systemDefault()
    var shown by rememberSaveable { mutableIntStateOf(FIRST_ROWS) }
    s.entries.take(shown).groupBy { YearMonth.from(Instant.ofEpochMilli(it.timestamp).atZone(zone)) }.forEach { (month, items) ->
        Text(
            month.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
            Modifier.padding(top = 8.dp, start = 4.dp),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = LocalContrast.current.cardBorder
        ) {
            items.forEach { i ->
                // Missed and unanswered calls don't count as talking, so they sit back without losing contrast.
                val muted = !i.talked
                ListItem(
                    headlineContent = {
                        Text(i.title(), color = if (muted) MaterialTheme.colorScheme.onSurfaceVariant else Color.Unspecified)
                    },
                    supportingContent = {
                        Column {
                            Text(whenLabel(i, zone))
                            s.others[i.sharedId]?.let { Text("With " + listed(it), color = MaterialTheme.colorScheme.onSurface) }
                            i.note?.let { Text(it, color = MaterialTheme.colorScheme.onSurface) }
                            if (i.source != InteractionSource.MANUAL) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(SyncIcon, null, Modifier.size(12.dp))
                                    val from = if (i.source == InteractionSource.CALL_LOG) " call log" else " texts"
                                    Text(from, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    },
                    leadingContent = {
                        Box(
                            Modifier.size(40.dp).background(
                                if (muted) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.secondaryContainer,
                                CircleShape
                            ),
                            contentAlignment = Alignment.Center
                        ) {
                            val colors = MaterialTheme.colorScheme
                            val tint = if (muted) colors.onSurfaceVariant else colors.onSecondaryContainer
                            Icon(i.icon(), null, Modifier.size(20.dp), tint = tint)
                        }
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable { onEdit(i) }
                )
            }
        }
    }
    if (s.entries.size > shown) {
        OutlinedButton({ shown += MORE_ROWS }, Modifier.fillMaxWidth()) { Text("Show ${minOf(MORE_ROWS, s.entries.size - shown)} more") }
        Text(
            "Showing $shown of ${s.entries.size}",
            Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }

    if (picking) PersonIntervalSheet(person, s.keep, viewModel::set) { picking = false }
}

/** Picks how often to keep in touch with [person], or to follow their groups. [detail] goes under the title. */
@Composable
fun PersonIntervalSheet(person: Person, keep: KeepInTouch, onPick: (Often) -> Unit, detail: String? = null, onDismiss: () -> Unit) {
    val own = keep.personRules[person.id]
    IntervalSheet(
        "Keep in touch with ${person.firstName ?: person.nicknames ?: person.lastName.orEmpty()}",
        when {
            own?.enabled == false -> Often.Off
            own?.intervalDays != null -> Often.Every(own.intervalDays)
            else -> Often.Follow
        },
        keep.fromGroups[person.id]?.let { g ->
            everyLabel(g.days).replaceFirstChar { it.uppercase() } + ", from " + keep.tags[g.group]?.name
        } ?: "None of their groups has one",
        "Never remind me",
        onPick,
        onDismiss,
        detail
    )
}

internal fun dayLabel(at: Long) = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("d MMM"))

@Composable
private fun Stat(label: String, value: String, modifier: Modifier) {
    Card(
        modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = LocalContrast.current.cardBorder
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * Picks how often to keep in touch: the presets, a custom number of days, [offLabel], and "Follow their groups" when
 * [followLabel] is given (people only). [detail] goes under the title.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IntervalSheet(
    title: String,
    current: Often,
    followLabel: String?,
    offLabel: String,
    onPick: (Often) -> Unit,
    onDismiss: () -> Unit,
    detail: String? = null
) {
    val customStart = (current as? Often.Every)?.days?.takeIf { it !in PRESETS }
    var custom by remember { mutableStateOf(customStart != null) }
    var days by remember { mutableStateOf(customStart?.toString().orEmpty()) }
    val pick: (Often) -> Unit = {
        onPick(it)
        onDismiss()
    }

    @Composable
    fun Option(label: String, selected: Boolean, detail: String? = null, onClick: () -> Unit) = ListItem(
        headlineContent = { Text(label) },
        supportingContent = detail?.let { { Text(it) } },
        leadingContent = { RadioButton(selected, null) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.selectable(selected, onClick = onClick)
    )

    ModalBottomSheet(onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.navigationBarsPadding().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
            Text(title, Modifier.padding(horizontal = 24.dp), style = MaterialTheme.typography.titleLarge)
            detail?.let {
                Text(
                    it,
                    Modifier.padding(start = 24.dp, end = 24.dp, top = 2.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(8.dp))
            followLabel?.let { Option("Follow their groups", current == Often.Follow && !custom, it) { pick(Often.Follow) } }
            PRESETS.forEach { d ->
                val label = everyLabel(d).replaceFirstChar { it.uppercase() }
                Option(label, current == Often.Every(d) && !custom) { pick(Often.Every(d)) }
            }
            Option("Custom", custom) { custom = true }
            if (custom) {
                Row(Modifier.padding(start = 72.dp, end = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                    val n = days.toIntOrNull()?.takeIf { it in 1..3650 }
                    OutlinedTextField(
                        days,
                        { v -> days = v.filter { it.isDigit() }.take(4) },
                        Modifier.width(120.dp),
                        label = { Text("Days") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    TextButton({ n?.let { pick(Often.Every(it)) } }, Modifier.padding(start = 8.dp), enabled = n != null) { Text("Set") }
                }
            }
            Option(offLabel, current == Often.Off && !custom) { pick(Often.Off) }
        }
    }
}
