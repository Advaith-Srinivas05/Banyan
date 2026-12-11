package io.github.advaithsrinivas05.banyan.ui.phone

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.db.ImportantDate
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.data.repo.PhoneSync
import io.github.advaithsrinivas05.banyan.domain.DateSuggestion
import io.github.advaithsrinivas05.banyan.domain.DateType
import io.github.advaithsrinivas05.banyan.domain.Matchable
import io.github.advaithsrinivas05.banyan.domain.SourceEvent
import io.github.advaithsrinivas05.banyan.domain.SuggestionKind
import io.github.advaithsrinivas05.banyan.domain.guessTitle
import io.github.advaithsrinivas05.banyan.domain.peopleNamed
import io.github.advaithsrinivas05.banyan.ui.common.Avatar
import io.github.advaithsrinivas05.banyan.ui.common.displayName
import io.github.advaithsrinivas05.banyan.ui.settings.CountBadge
import io.github.advaithsrinivas05.banyan.ui.settings.SettingsHeading
import io.github.advaithsrinivas05.banyan.ui.theme.BarEdge
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import io.github.advaithsrinivas05.banyan.ui.theme.accentButtonColors
import io.github.advaithsrinivas05.banyan.ui.theme.pageTopAppBarColors
import java.time.Month
import java.time.format.TextStyle
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What Add will do for a new event: give [personId] a [type] date, with the year only if [withYear]. */
data class MatchChoice(val personId: String?, val type: DateType, val withYear: Boolean)

/** Everything the list needs besides the suggestions: people by id, Banyan dates by id, and calendar names by source. */
data class MatchContext(
    val people: Map<String, Person> = emptyMap(),
    val dates: Map<String, ImportantDate> = emptyMap(),
    val sources: Map<String, String> = emptyMap()
)

private val KINDS = listOf(DateType.BIRTHDAY to "Birthday", DateType.ANNIVERSARY to "Anniversary", DateType.CUSTOM to "Other")

@HiltViewModel
class DatesToMatchViewModel @Inject constructor(private val sync: PhoneSync, people: PersonRepository) : ViewModel() {
    val suggestions = sync.dateSuggestions
    private val sourceNames = MutableStateFlow(mapOf(AppSettings.CONTACT_BIRTHDAYS to "Contacts' birthdays"))
    val context = combine(people.people(), people.dates(), sourceNames) { all, dates, names ->
        MatchContext(all.associateBy { it.id }, dates.associateBy { it.id }, names)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MatchContext())

    init {
        viewModelScope.launch {
            if (sync.calendarsAllowed()) {
                sourceNames.value += sync.calendars().associate { (c, _) ->
                    "cal:${c.id}" to if (c.name.endsWith("calendar", ignoreCase = true)) c.name else "${c.name} calendar"
                }
            }
            sync.refresh()
        }
    }

    /** Who [e] could be about, best guesses first, and the guessed kind of date. */
    fun guess(e: SourceEvent, people: Collection<Person>): Pair<List<String>, DateType> {
        val g = guessTitle(e.title)
        val all = people.map { Matchable(it.id, it.firstName, it.lastName, it.nicknames, emptyList()) }
        val type = if (KINDS.any { it.first == g.type }) g.type else DateType.CUSTOM
        return g.name?.let { peopleNamed(it, all) }.orEmpty() to type
    }

    fun add(e: SourceEvent, c: MatchChoice) = viewModelScope.launch { sync.match(e, c.personId!!, c.type, c.withYear) }

    fun addPerson(e: SourceEvent, name: String, c: MatchChoice) = viewModelScope.launch { sync.matchNewPerson(e, name, c.type, c.withYear) }

    fun skip(e: SourceEvent) = viewModelScope.launch { sync.skip(e) }

    fun settleChange(s: DateSuggestion, apply: Boolean) = viewModelScope.launch { sync.settleChange(s, apply) }

    fun settleRemoval(s: DateSuggestion, remove: Boolean) = viewModelScope.launch { sync.settleRemoval(s, remove) }
}

@Composable
private fun monthShort(month: Int) = Month.of(month).getDisplayName(TextStyle.SHORT, LocalConfiguration.current.locales[0]).uppercase()

@Composable
private fun dayLabel(day: Int, month: Int) = "$day ${Month.of(month).getDisplayName(TextStyle.FULL, LocalConfiguration.current.locales[0])}"

/** A tear-off calendar leaf. [old] strikes it through; [gone] draws it dashed, for a deleted event. */
@Composable
private fun Leaf(month: Int, day: Int, old: Boolean = false, gone: Boolean = false) {
    val shape = RoundedCornerShape(10.dp)
    val edge = MaterialTheme.colorScheme.outlineVariant
    val frame = if (gone) Modifier.dashed(edge, 10f) else Modifier.border(1.dp, edge, shape)
    Column(
        Modifier.width(44.dp).alpha(if (old) 0.55f else 1f).then(frame),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            monthShort(month),
            Modifier.fillMaxWidth()
                .background(
                    if (gone) Color.Transparent else MaterialTheme.colorScheme.primary,
                    RoundedCornerShape(10.dp, 10.dp, 0.dp, 0.dp)
                )
                .padding(vertical = 1.dp),
            style = MaterialTheme.typography.labelSmall,
            color = if (gone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimary,
            textAlign = TextAlign.Center
        )
        Text(
            day.toString(),
            Modifier.padding(vertical = 2.dp),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            textDecoration = if (old) TextDecoration.LineThrough else null
        )
    }
}

private fun Modifier.dashed(color: Color, radius: Float) = drawBehind {
    val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
    drawRoundRect(color, style = Stroke(2f, pathEffect = dash), cornerRadius = CornerRadius(radius * density / 2))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatesToMatchScreen(onBack: () -> Unit, viewModel: DatesToMatchViewModel = hiltViewModel()) {
    val all by viewModel.suggestions.collectAsStateWithLifecycle()
    val ctx by viewModel.context.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<SourceEvent?>(null) }
    fun choiceFor(e: SourceEvent): Pair<MatchChoice, List<String>> {
        val (who, type) = viewModel.guess(e, ctx.people.values)
        val guessed = MatchChoice(who.firstOrNull(), type, e.date.year != null && e.source == AppSettings.CONTACT_BIRTHDAYS)
        return guessed to who
    }
    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("Dates to match") },
                    navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                    colors = pageTopAppBarColors()
                )
                BarEdge()
            }
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (all.isEmpty()) {
                item {
                    Text(
                        "Nothing to match. New, moved and deleted yearly events from your chosen calendars show up here.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            SuggestionKind.entries.forEach { kind ->
                val group = all.filter { it.kind == kind }
                if (group.isEmpty()) return@forEach
                item(key = kind.name) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SettingsHeading(kind.name.lowercase().replaceFirstChar { it.uppercase() })
                        CountBadge(group.size)
                    }
                }
                items(group, key = { kind.name + (it.event?.key ?: it.seen!!.key) }) { s ->
                    when (kind) {
                        SuggestionKind.NEW -> {
                            val e = s.event!!
                            val choice = choiceFor(e).first
                            NewCard(e, choice, ctx, onChange = { editing = e }, onSkip = { viewModel.skip(e) }) { name ->
                                if (name == null) viewModel.add(e, choice) else viewModel.addPerson(e, name, choice)
                            }
                        }
                        SuggestionKind.CHANGED -> ChangedCard(s, ctx, viewModel::settleChange)
                        SuggestionKind.REMOVED -> RemovedCard(s, ctx, viewModel::settleRemoval)
                    }
                }
            }
        }
    }
    editing?.let { e ->
        val (choice, who) = choiceFor(e)
        ChangeSheet(e, choice, who, ctx, onDismiss = { editing = null }) {
            editing = null
            viewModel.add(e, it)
        }
    }
}

@Composable
private fun SuggestionCard(content: @Composable () -> Unit) = Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    border = LocalContrast.current.cardBorder
) { Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { content() } }

@Composable
private fun Header(title: String, detail: String, tiles: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        tiles()
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** The line saying what a card is about: whose date, and a note under it. */
@Composable
private fun Target(person: Person?, line: String, note: String?, action: (@Composable () -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(12.dp)).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (person != null) Avatar(person, 32.dp)
        Column(Modifier.weight(1f)) {
            Text(line, style = MaterialTheme.typography.bodyLarge)
            note?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        action?.invoke()
    }
}

@Composable
private fun Actions(no: String, yes: String, onNo: () -> Unit, onYes: () -> Unit, yesEnabled: Boolean = true) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
        OutlinedButton(onNo) { Text(no) }
        Button(onYes, enabled = yesEnabled, colors = accentButtonColors()) { Text(yes) }
    }
}

private fun kindOf(type: DateType, name: String) = when (type) {
    DateType.BIRTHDAY -> "Birthday of $name"
    DateType.ANNIVERSARY -> "Anniversary of $name"
    DateType.DEATH -> "Remembering $name"
    DateType.CUSTOM -> "A date for $name"
}

private fun sourceLine(e: SourceEvent, ctx: MatchContext) = buildString {
    append(ctx.sources[e.source] ?: "Calendar")
    append(if (e.date.year == null) ", no year" else ", every year")
}

/** [onAdd] gets null to add to the chosen person, or a name to create someone new. */
@Composable
private fun NewCard(
    e: SourceEvent,
    choice: MatchChoice,
    ctx: MatchContext,
    onChange: () -> Unit,
    onSkip: () -> Unit,
    onAdd: (String?) -> Unit
) = SuggestionCard {
    Header(e.title, sourceLine(e, ctx)) { Leaf(e.date.month, e.date.day) }
    val person = choice.personId?.let { ctx.people[it] }
    if (person != null) {
        val year = when {
            e.date.year == null -> null
            choice.withYear -> "With the year, ${e.date.year}"
            else -> "Without the year"
        }
        Target(person, kindOf(choice.type, person.displayName), year) { TextButton(onChange) { Text("Change") } }
        Actions("Skip", "Add", onSkip, { onAdd(null) })
    } else {
        val name = guessTitle(e.title).name
        Row(
            Modifier.fillMaxWidth().dashed(MaterialTheme.colorScheme.outlineVariant, 12f).padding(start = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Nobody in Banyan has this name.", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            TextButton(onChange) { Text("Pick someone") }
        }
        if (name != null) {
            Actions("Skip", "Add as new person", onSkip, { onAdd(name) })
        } else {
            Actions("Skip", "Pick someone", onSkip, onChange)
        }
    }
}

@Composable
private fun ChangedCard(s: DateSuggestion, ctx: MatchContext, onSettle: (DateSuggestion, Boolean) -> Unit) = SuggestionCard {
    val e = s.event!!
    val date = s.seen!!.dateId?.let { ctx.dates[it] }
    val moved = date != null && (date.day != e.date.day || date.month != e.date.month)
    Header(if (moved) "${e.title} moved" else "Renamed to ${e.title}", ctx.sources[e.source] ?: "Calendar") {
        if (moved) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Leaf(date.month, date.day, old = true)
                Icon(Icons.AutoMirrored.Filled.ArrowForward, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Leaf(e.date.month, e.date.day)
            }
        } else {
            Leaf(e.date.month, e.date.day)
        }
    }
    val person = date?.let { ctx.people[it.personId] }
    if (date != null && person != null) {
        Target(person, "${person.displayName} has ${dayLabel(date.day, date.month)}", "Added from this event before")
    }
    if (moved) {
        val keep = "Keep ${dayLabel(date.day, date.month)}"
        Actions(keep, "Move to ${dayLabel(e.date.day, e.date.month)}", { onSettle(s, false) }, { onSettle(s, true) })
    } else {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Button({ onSettle(s, false) }, colors = accentButtonColors()) { Text("Keep date") }
        }
    }
}

@Composable
private fun RemovedCard(s: DateSuggestion, ctx: MatchContext, onSettle: (DateSuggestion, Boolean) -> Unit) = SuggestionCard {
    val seen = s.seen!!
    val date = seen.dateId?.let { ctx.dates[it] }
    Header(seen.title, "Deleted from ${ctx.sources[seen.source] ?: "a calendar"}") {
        if (date != null) Leaf(date.month, date.day, gone = true) else Spacer(Modifier.width(44.dp))
    }
    val person = date?.let { ctx.people[it.personId] }
    if (person != null) Target(person, "Still on ${person.displayName} in Banyan", null)
    Actions("Keep it", "Delete it too", { onSettle(s, false) }, { onSettle(s, true) })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChangeSheet(
    e: SourceEvent,
    start: MatchChoice,
    matches: List<String>,
    ctx: MatchContext,
    onDismiss: () -> Unit,
    onAdd: (MatchChoice) -> Unit
) {
    var choice by remember { mutableStateOf(start) }
    var query by remember { mutableStateOf("") }
    ModalBottomSheet(onDismiss) {
        Column(
            Modifier.navigationBarsPadding().padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Header(e.title, ctx.sources[e.source] ?: "Calendar") { Leaf(e.date.month, e.date.day) }
            SettingsHeading("Whose date is it?")
            OutlinedTextField(
                query,
                { query = it },
                Modifier.fillMaxWidth(),
                placeholder = { Text("Search people") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                singleLine = true,
                shape = RoundedCornerShape(28.dp)
            )
            val q = query.trim().lowercase()
            val shown = { list: List<Person> -> list.filter { q.isEmpty() || q in it.displayName.lowercase() } }
            val named = shown(matches.mapNotNull { ctx.people[it] })
            val rest = shown(ctx.people.values.filter { it.id !in matches }.sortedBy { it.displayName.lowercase() })
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 260.dp)) {
                fun group(title: String, people: List<Person>) {
                    if (people.isEmpty()) return
                    item(key = title) {
                        Text(title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    items(people, key = { it.id }) { p ->
                        Row(
                            Modifier.fillMaxWidth()
                                .selectable(choice.personId == p.id, role = Role.RadioButton) { choice = choice.copy(personId = p.id) }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Avatar(p, 32.dp)
                            Text(p.displayName, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                            RadioButton(choice.personId == p.id, null)
                        }
                    }
                }
                group("Matching the name", named)
                group(if (named.isEmpty()) "Everyone" else "Everyone else", rest)
            }
            SettingsHeading("Kind of date")
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                KINDS.forEachIndexed { i, (type, label) ->
                    val shape = SegmentedButtonDefaults.itemShape(i, KINDS.size)
                    SegmentedButton(choice.type == type, { choice = choice.copy(type = type) }, shape) { Text(label) }
                }
            }
            e.date.year?.let { year ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Include the year, $year", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    Switch(choice.withYear, { choice = choice.copy(withYear = it) })
                }
                if (e.source != AppSettings.CONTACT_BIRTHDAYS) {
                    Text(
                        "Calendar events often start in the year they were made, so check first.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Actions("Cancel", "Add", onDismiss, { onAdd(choice) }, yesEnabled = choice.personId != null)
        }
    }
}
