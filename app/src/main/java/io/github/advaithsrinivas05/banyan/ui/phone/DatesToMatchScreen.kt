package io.github.advaithsrinivas05.banyan.ui.phone

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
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
import io.github.advaithsrinivas05.banyan.data.repo.RelationshipRepository
import io.github.advaithsrinivas05.banyan.domain.DateSuggestion
import io.github.advaithsrinivas05.banyan.domain.DateType
import io.github.advaithsrinivas05.banyan.domain.Matchable
import io.github.advaithsrinivas05.banyan.domain.RelationStatus
import io.github.advaithsrinivas05.banyan.domain.RelationType
import io.github.advaithsrinivas05.banyan.domain.SeenEvent
import io.github.advaithsrinivas05.banyan.domain.SourceEvent
import io.github.advaithsrinivas05.banyan.domain.SuggestionKind
import io.github.advaithsrinivas05.banyan.domain.YearlyDate
import io.github.advaithsrinivas05.banyan.domain.guessTitle
import io.github.advaithsrinivas05.banyan.domain.peopleNamed
import io.github.advaithsrinivas05.banyan.domain.upcoming
import io.github.advaithsrinivas05.banyan.ui.common.Avatar
import io.github.advaithsrinivas05.banyan.ui.common.displayName
import io.github.advaithsrinivas05.banyan.ui.common.strokeIcon
import io.github.advaithsrinivas05.banyan.ui.groups.CardDivider
import io.github.advaithsrinivas05.banyan.ui.groups.CardRow
import io.github.advaithsrinivas05.banyan.ui.groups.SheetCard
import io.github.advaithsrinivas05.banyan.ui.groups.Tile
import io.github.advaithsrinivas05.banyan.ui.people.Entry
import io.github.advaithsrinivas05.banyan.ui.people.PeoplePick
import io.github.advaithsrinivas05.banyan.ui.people.PeoplePicker
import io.github.advaithsrinivas05.banyan.ui.settings.CalendarIcon
import io.github.advaithsrinivas05.banyan.ui.settings.CountBadge
import io.github.advaithsrinivas05.banyan.ui.theme.BarEdge
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import io.github.advaithsrinivas05.banyan.ui.theme.accentButtonColors
import io.github.advaithsrinivas05.banyan.ui.theme.pageTopAppBarColors
import java.time.LocalDate
import java.time.Month
import java.time.format.TextStyle
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * What Add will do for an event: give [personId] a [type] date, with the year only if [withYear]; [newName] creates
 * someone instead. A shared anniversary also goes on [partnerId].
 */
data class MatchChoice(
    val personId: String?,
    val type: DateType,
    val withYear: Boolean,
    val newName: String? = null,
    val partnerId: String? = null
) {
    val ready get() = personId != null || newName != null
    val who get() = listOfNotNull(personId, partnerId)
}

/**
 * Everything the list needs besides the suggestions: people by id, Banyan dates by id, calendar names by source and
 * everyone's current spouses.
 */
data class MatchContext(
    val people: Map<String, Person> = emptyMap(),
    val dates: Map<String, ImportantDate> = emptyMap(),
    val sources: Map<String, String> = emptyMap(),
    val spouses: Map<String, List<String>> = emptyMap()
) {
    /** First names for [c]'s people, or the new person's name. */
    fun names(c: MatchChoice) = c.who.mapNotNull { people[it]?.shortName() }.ifEmpty { listOfNotNull(c.newName) }

    /** [c]'s people as one label: a full name, or "Meena and Ravi" for two. */
    fun label(c: MatchChoice) = if (c.partnerId != null) names(c).joinToString(" and ") else c.personId?.let { people[it]?.displayName }

    /**
     * [c] as a [type] date. An anniversary without a partner gains the first person's spouse, preferring one of
     * [named]; other kinds drop the partner.
     */
    fun retype(c: MatchChoice, type: DateType, named: List<String> = emptyList()): MatchChoice {
        if (type != DateType.ANNIVERSARY) return c.copy(type = type, partnerId = null)
        if (c.partnerId != null || c.personId == null) return c.copy(type = type)
        val theirs = spouses[c.personId].orEmpty()
        return c.copy(type = type, partnerId = theirs.firstOrNull { it in named } ?: theirs.firstOrNull())
    }
}

private val KINDS = listOf(DateType.BIRTHDAY to "Birthday", DateType.ANNIVERSARY to "Anniversary", DateType.CUSTOM to "Other")

internal val CakeIcon = strokeIcon(
    "Birthday",
    "M4 21h16M5 21v-7a2 2 0 0 1 2-2h10a2 2 0 0 1 2 2v7M5 16c2 1.3 3.5 1.3 5 0s3.5-1.3 5 0 3 1.3 4 0M12 12V8M12 5.5c.8-.8.8-1.7 0-2.5-.8.8-.8 1.7 0 2.5z"
)
internal val RingsIcon =
    strokeIcon("Anniversary", "M14 15a5 5 0 1 1-10 0a5 5 0 1 1 10 0M20 15a5 5 0 1 1-10 0a5 5 0 1 1 10 0M9 10l1.5-4h3L15 10")
private val SwapIcon = strokeIcon("Change", "M7 4L3 8l4 4M3 8h14M17 20l4-4-4-4M21 16H7")
private val UnlinkIcon = strokeIcon(
    "Unmatch",
    "M10 13a5 5 0 0 0 7.5.5l3-3a5 5 0 0 0-7-7l-1.7 1.7M14 11a5 5 0 0 0-7.5-.5l-3 3a5 5 0 0 0 7 7l1.7-1.7M3 3l18 18"
)

internal fun kindIcon(type: DateType): ImageVector = when (type) {
    DateType.BIRTHDAY -> CakeIcon
    DateType.ANNIVERSARY -> RingsIcon
    else -> Icons.Default.Star
}

private fun kindLabel(type: DateType) = KINDS.firstOrNull { it.first == type }?.second ?: "Other"

private fun kindWord(type: DateType) = when (type) {
    DateType.BIRTHDAY -> "birthday"
    DateType.ANNIVERSARY -> "anniversary"
    else -> "date"
}

@HiltViewModel
class DatesToMatchViewModel @Inject constructor(private val sync: PhoneSync, people: PersonRepository, relations: RelationshipRepository) :
    ViewModel() {
    val suggestions = sync.dateSuggestions
    val settled = sync.settled
    private val sourceNames = MutableStateFlow(mapOf(AppSettings.CONTACT_BIRTHDAYS to "Contacts' birthdays"))
    val context = combine(people.people(), people.dates(), relations.all(), sourceNames) { all, dates, links, names ->
        val spouses = links.filter {
            it.type == RelationType.SPOUSE &&
                it.status != RelationStatus.EX &&
                it.status != RelationStatus.DIVORCED
        }
            .flatMap { listOf(it.personA to it.personB, it.personB to it.personA) }
            .groupBy({ it.first }, { it.second })
        MatchContext(all.associateBy { it.id }, dates.associateBy { it.id }, names, spouses)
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

    fun add(e: SourceEvent, c: MatchChoice) = viewModelScope.launch {
        when {
            c.personId != null -> sync.match(e, c.personId, c.type, c.withYear, c.partnerId)
            c.newName != null -> sync.matchNewPerson(e, c.newName, c.type, c.withYear)
        }
    }

    fun rematch(e: SourceEvent, seen: SeenEvent, c: MatchChoice) = viewModelScope.launch {
        c.personId?.let { sync.rematch(e, seen, it, c.type, c.withYear, c.partnerId) }
    }

    fun unmatch(seen: SeenEvent) = viewModelScope.launch { sync.unmatch(seen) }

    fun skip(e: SourceEvent) = viewModelScope.launch { sync.skip(e) }

    fun settleChange(s: DateSuggestion, apply: Boolean) = viewModelScope.launch { sync.settleChange(s, apply) }

    fun settleRemoval(s: DateSuggestion, remove: Boolean) = viewModelScope.launch { sync.settleRemoval(s, remove) }
}

@Composable
private fun monthShort(month: Int) = Month.of(month).getDisplayName(TextStyle.SHORT, LocalConfiguration.current.locales[0]).uppercase()

@Composable
private fun dayLabel(day: Int, month: Int) = "$day ${Month.of(month).getDisplayName(TextStyle.FULL, LocalConfiguration.current.locales[0])}"

/** A tear-off calendar leaf with [year] under the day. [old] strikes it through; [gone] draws it dashed, for a deleted event. */
@Composable
private fun Leaf(month: Int, day: Int, year: Int? = null, old: Boolean = false, gone: Boolean = false) {
    val shape = RoundedCornerShape(10.dp)
    val edge = MaterialTheme.colorScheme.outlineVariant
    val frame = if (gone) Modifier.dashed(edge, 10f) else Modifier.border(1.dp, edge, shape)
    Column(
        Modifier.width(48.dp).alpha(if (old) 0.55f else 1f).then(frame),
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
            Modifier.padding(top = 2.dp, bottom = if (year == null) 2.dp else 0.dp),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            textDecoration = if (old) TextDecoration.LineThrough else null
        )
        year?.let {
            Text(
                it.toString(),
                Modifier.padding(bottom = 3.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun Modifier.dashed(color: Color, radius: Float) = drawBehind {
    val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
    drawRoundRect(color, style = Stroke(2f, pathEffect = dash), cornerRadius = CornerRadius(radius * density / 2))
}

/** How [e] will read on Upcoming once added as [c] to people called [names], e.g. "Hari turns 29" or "Meena and Ravi, 17 years". */
private fun shownAs(e: SourceEvent, c: MatchChoice, names: List<String>): String {
    val dates = names.mapIndexed { i, name ->
        YearlyDate(
            "$i",
            "$i",
            name,
            false,
            c.type,
            e.title.takeIf { c.type == DateType.CUSTOM },
            e.date.day,
            e.date.month,
            e.date.year.takeIf { c.withYear }
        )
    }
    return upcoming(dates, LocalDate.now(), 366).firstOrNull()?.title ?: names.joinToString(" and ")
}

private fun Person.shortName() = firstName ?: displayName

/** A sheet to set who an event's date is for, its kind and year, then [confirm] it. */
private class Editing(
    val event: SourceEvent,
    val start: MatchChoice,
    val matches: List<String>,
    val confirm: String,
    val onDone: (MatchChoice) -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatesToMatchScreen(onBack: () -> Unit, viewModel: DatesToMatchViewModel = hiltViewModel()) {
    val all by viewModel.suggestions.collectAsStateWithLifecycle()
    val settled by viewModel.settled.collectAsStateWithLifecycle()
    val ctx by viewModel.context.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var choices by remember { mutableStateOf(mapOf<String, MatchChoice>()) }
    var open by remember { mutableStateOf<String?>(null) }
    var flipped by rememberSaveable { mutableStateOf(setOf<String>()) }
    var editing by remember { mutableStateOf<Editing?>(null) }
    fun guessed(e: SourceEvent): Pair<MatchChoice, List<String>> {
        val (who, type) = viewModel.guess(e, ctx.people.values)
        val name = if (who.isEmpty()) guessTitle(e.title).name else null
        return ctx.retype(MatchChoice(who.firstOrNull(), type, e.date.year != null, name), type, who) to who
    }
    fun choiceFor(e: SourceEvent) = choices[e.key] ?: guessed(e).first
    fun edit(e: SourceEvent, start: MatchChoice, confirm: String, onDone: (MatchChoice) -> Unit) {
        editing = Editing(e, start, guessed(e).second, confirm, onDone)
    }
    val matched = settled.mapNotNull { (e, s) -> s.dateId?.let { ctx.dates[it] }?.let { Triple(e, s, it) } }
    val skipped = settled.filter { it.second.dateId == null }.map { it.first }
    Scaffold(
        topBar = {
            Column(Modifier.background(pageTopAppBarColors().containerColor)) {
                TopAppBar(
                    title = { Text("Dates to match") },
                    navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                    colors = pageTopAppBarColors()
                )
                SecondaryTabRow(
                    tab,
                    containerColor = Color.Transparent,
                    indicator = {
                        TabRowDefaults.SecondaryIndicator(
                            Modifier.tabIndicatorOffset(tab, matchContentSize = false),
                            color = LocalContrast.current.accentFill
                        )
                    }
                ) {
                    listOf("To match" to all.size, "Matched" to matched.size).forEachIndexed { i, (label, n) ->
                        Tab(tab == i, { tab = i }, text = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(label)
                                if (n > 0) CountBadge(n)
                            }
                        })
                    }
                }
                BarEdge()
            }
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            fun section(
                key: String,
                title: String,
                n: Int,
                empty: String,
                action: @Composable () -> Unit = {},
                rows: @Composable ColumnScope.() -> Unit
            ) = item(key) {
                Section(title, n, n > 0 != key in flipped, {
                    flipped = if (key in
                        flipped
                    ) {
                        flipped - key
                    } else {
                        flipped + key
                    }
                }, empty, action, rows)
            }
            if (tab == 0) {
                if (all.isEmpty()) {
                    item {
                        Text(
                            "Nothing to match. New, moved and deleted yearly events from your chosen calendars show up here.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                val new = all.filter { it.kind == SuggestionKind.NEW }.map { it.event!! }
                // The first new date starts open, and the next one opens once it is dealt with; "" closes them all.
                val shown = open ?: new.firstOrNull()?.key
                val ready = new.filter { choiceFor(it).personId != null }
                section("new", "New", new.size, "Nothing new in your calendars.", action = {
                    if (ready.size > 1) {
                        Button(
                            { ready.forEach { viewModel.add(it, choiceFor(it)) } },
                            Modifier.height(32.dp),
                            colors = accentButtonColors(),
                            contentPadding = PaddingValues(horizontal = 14.dp)
                        ) { Text("Add matched (${ready.size})") }
                    }
                }) {
                    new.forEachIndexed { i, e ->
                        if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        val c = choiceFor(e)
                        NewRow(
                            e,
                            c,
                            ctx,
                            open = shown == e.key,
                            onToggle = { open = if (shown == e.key) "" else e.key },
                            onSkip = { viewModel.skip(e) },
                            onAdd = { if (c.ready) viewModel.add(e, c) else edit(e, c, "Add") { viewModel.add(e, it) } },
                            onPick = { edit(e, c, "Add") { viewModel.add(e, it) } },
                            onChoice = { choices = choices + (e.key to it) }
                        )
                    }
                }
                val moved = all.filter { it.kind == SuggestionKind.CHANGED }
                section("moved", "Moved", moved.size, "Nothing moved in your calendars.") {
                    moved.forEachIndexed { i, s ->
                        if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        ChangedItem(s, ctx, viewModel::settleChange)
                    }
                }
                val removed = all.filter { it.kind == SuggestionKind.REMOVED }
                section("removed", "Deleted", removed.size, "Nothing deleted from your calendars.") {
                    removed.forEachIndexed { i, s ->
                        if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        RemovedRow(s, ctx, viewModel::settleRemoval)
                    }
                }
            } else {
                section("matched", "Matched", matched.size, "Dates you add on To match show up here, so you can change them.") {
                    matched.forEachIndexed { i, (e, seen, date) ->
                        if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        val partner = seen.partnerDateId?.let { ctx.dates[it] }?.personId
                        MatchedRow(
                            e,
                            date,
                            partner,
                            ctx,
                            onChange = {
                                val type = if (KINDS.any { it.first == date.type }) date.type else DateType.CUSTOM
                                edit(e, MatchChoice(date.personId, type, date.year != null, partnerId = partner), "Save") {
                                    viewModel.rematch(e, seen, it)
                                }
                            },
                            onUnmatch = { viewModel.unmatch(seen) }
                        )
                    }
                }
                section("skipped", "Skipped", skipped.size, "Dates you skip show up here, so you can match them later.") {
                    skipped.forEachIndexed { i, e ->
                        if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SkippedRow(e, ctx) { edit(e, guessed(e).first, "Add") { viewModel.add(e, it) } }
                    }
                }
            }
        }
    }
    editing?.let { ed ->
        ChangeSheet(ed.event, ed.start, ed.matches, ed.confirm, ctx, onDismiss = { editing = null }) {
            editing = null
            ed.onDone(it)
        }
    }
}

/** A foldable card: a header with the count and an optional [action], then [rows], or [empty] when there are none. */
@Composable
private fun Section(
    title: String,
    n: Int,
    open: Boolean,
    onToggle: () -> Unit,
    empty: String,
    action: @Composable () -> Unit,
    rows: @Composable ColumnScope.() -> Unit
) = RowsCard {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        Modifier.fillMaxWidth().clickable(onClickLabel = if (open) "Fold" else "Unfold", onClick = onToggle)
            .heightIn(min = 52.dp).padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = if (n == 0) muted else MaterialTheme.colorScheme.onSurface)
        if (n > 0) {
            CountBadge(n)
        } else {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHighest, contentColor = muted) {
                Box(Modifier.defaultMinSize(24.dp, 24.dp), contentAlignment = Alignment.Center) {
                    Text("0", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Spacer(Modifier.weight(1f))
        action()
        Icon(if (open) Icons.Default.KeyboardArrowDown else Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = muted)
    }
    AnimatedVisibility(open) {
        Column {
            if (n == 0) {
                Text(
                    empty,
                    Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = muted
                )
            } else {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                rows()
            }
        }
    }
}

@Composable
private fun RowsCard(content: @Composable ColumnScope.() -> Unit) = Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    border = LocalContrast.current.cardBorder,
    content = content
)

@Composable
private fun SkipButton(label: String, onClick: () -> Unit) = OutlinedIconButton(onClick) { Icon(Icons.Default.Close, label) }

@Composable
private fun YesButton(label: String, icon: ImageVector, onClick: () -> Unit, danger: Boolean = false) {
    val c = LocalContrast.current
    val colors = if (danger) {
        IconButtonDefaults.filledIconButtonColors(MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.onError)
    } else {
        IconButtonDefaults.filledIconButtonColors(c.accentFill, c.onAccentFill)
    }
    FilledIconButton(onClick, colors = colors) { Icon(icon, label) }
}

/** A row's leaf, title, line under it and trailing buttons. */
@Composable
private fun ListRow(
    lead: @Composable () -> Unit,
    title: String,
    line: String,
    modifier: Modifier = Modifier,
    trail: @Composable () -> Unit
) = Row(
    modifier.fillMaxWidth().padding(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp)
) {
    lead()
    Column(Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(line, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    trail()
}

/** A new event as one row; tapping it opens chips for who, the kind and the year. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewRow(
    e: SourceEvent,
    c: MatchChoice,
    ctx: MatchContext,
    open: Boolean,
    onToggle: () -> Unit,
    onSkip: () -> Unit,
    onAdd: () -> Unit,
    onPick: () -> Unit,
    onChoice: (MatchChoice) -> Unit
) {
    val person = c.personId?.let { ctx.people[it] }
    val year = e.date.year.takeIf { c.withYear }
    val line = when {
        person != null -> listOfNotNull(ctx.label(c), kindWord(c.type), year?.toString()).joinToString(", ")
        c.newName != null -> "New person, ${c.newName}"
        else -> "Pick who this is for"
    }
    Column(Modifier.background(if (open) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent)) {
        ListRow({ Leaf(e.date.month, e.date.day, year) }, e.title, line, Modifier.clickable(onClickLabel = "Change", onClick = onToggle)) {
            SkipButton("Skip", onSkip)
            YesButton("Add", Icons.Default.Check, onAdd)
        }
        AnimatedVisibility(open) {
            Column(Modifier.padding(start = 74.dp, end = 14.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(
                        onPick,
                        { Text(ctx.label(c) ?: c.newName ?: "Pick someone") },
                        leadingIcon = { Icon(Icons.Default.Person, null, Modifier.size(18.dp)) },
                        trailingIcon = { Icon(Icons.Default.ArrowDropDown, null, Modifier.size(18.dp)) }
                    )
                    KindChip(c.type) { onChoice(ctx.retype(c, it)) }
                    e.date.year?.let { y ->
                        FilterChip(
                            c.withYear,
                            { onChoice(c.copy(withYear = !c.withYear)) },
                            { Text(y.toString()) },
                            leadingIcon = if (c.withYear) ({ Icon(Icons.Default.Check, null, Modifier.size(18.dp)) }) else null
                        )
                    }
                }
                val names = ctx.names(c)
                if (names.isNotEmpty()) {
                    Text(
                        "Shows as “${shownAs(e, c, names)}” on ${dayLabel(e.date.day, e.date.month)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun KindChip(type: DateType, onPick: (DateType) -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Box {
        AssistChip(
            { menu = true },
            { Text(kindLabel(type)) },
            leadingIcon = { Icon(kindIcon(type), null, Modifier.size(18.dp)) },
            trailingIcon = { Icon(Icons.Default.ArrowDropDown, null, Modifier.size(18.dp)) }
        )
        KindMenu(menu, type, { menu = false }, onPick)
    }
}

@Composable
private fun KindMenu(expanded: Boolean, type: DateType, onDismiss: () -> Unit, onPick: (DateType) -> Unit) =
    DropdownMenu(expanded, onDismiss) {
        KINDS.forEach { (t, label) ->
            DropdownMenuItem(
                { Text(label) },
                {
                    onDismiss()
                    onPick(t)
                },
                leadingIcon = { Icon(kindIcon(t), null, Modifier.size(20.dp)) },
                trailingIcon = if (t == type) ({ Icon(Icons.Default.Check, null) }) else null
            )
        }
    }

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

@Composable
private fun Actions(no: String, yes: String, onNo: () -> Unit, onYes: () -> Unit, yesEnabled: Boolean = true) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
        OutlinedButton(onNo) { Text(no) }
        Button(onYes, enabled = yesEnabled, colors = accentButtonColors()) { Text(yes) }
    }
}

@Composable
private fun ChangedItem(s: DateSuggestion, ctx: MatchContext, onSettle: (DateSuggestion, Boolean) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val e = s.event!!
        val date = s.seen!!.dateId?.let { ctx.dates[it] }
        val moved = date != null && (date.day != e.date.day || date.month != e.date.month)
        Header(if (moved) "${e.title} moved" else "Renamed to ${e.title}", ctx.sources[e.source] ?: "Calendar") {
            if (moved) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Leaf(date.month, date.day, old = true)
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        null,
                        Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Leaf(e.date.month, e.date.day)
                }
            } else {
                Leaf(e.date.month, e.date.day)
            }
        }
        val person = date?.let { ctx.people[it.personId] }
        if (date != null && person != null) {
            Row(
                Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(12.dp)).padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Avatar(person, 32.dp)
                Column(Modifier.weight(1f)) {
                    Text("${person.displayName} has ${dayLabel(date.day, date.month)}", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "Added from this event before",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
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
}

@Composable
private fun RemovedRow(s: DateSuggestion, ctx: MatchContext, onSettle: (DateSuggestion, Boolean) -> Unit) {
    val seen = s.seen!!
    val date = seen.dateId?.let { ctx.dates[it] }
    val person = date?.let { ctx.people[it.personId] }
    val line = "Deleted from ${ctx.sources[seen.source] ?: "a calendar"}" + (person?.let { ", still on ${it.shortName()}" } ?: "")
    ListRow({ if (date != null) Leaf(date.month, date.day, gone = true) else Spacer(Modifier.width(48.dp)) }, seen.title, line) {
        SkipButton("Keep it", { onSettle(s, false) })
        YesButton("Delete it too", Icons.Default.Delete, { onSettle(s, true) }, danger = true)
    }
}

@Composable
private fun MatchedRow(
    e: SourceEvent,
    date: ImportantDate,
    partnerId: String?,
    ctx: MatchContext,
    onChange: () -> Unit,
    onUnmatch: () -> Unit
) {
    val person = ctx.people[date.personId]
    val partner = partnerId?.let { ctx.people[it] }
    var menu by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Leaf(date.month, date.day, date.year)
        Column(Modifier.weight(1f)) {
            Text(e.title, style = MaterialTheme.typography.titleMedium)
            Row(
                Modifier.padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                person?.let { p ->
                    Box {
                        Avatar(p, 20.dp)
                        partner?.let { Avatar(it, 20.dp, Modifier.padding(start = 12.dp)) }
                    }
                }
                val who = if (partner != null) "${person?.shortName()} and ${partner.shortName()}" else person?.displayName
                Text(
                    "${who ?: "Someone"}, ${kindWord(date.type)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Box {
            IconButton({ menu = true }) { Icon(Icons.Default.MoreVert, "Options for ${e.title}") }
            DropdownMenu(menu, { menu = false }) {
                DropdownMenuItem(
                    { Text("Change who or what") },
                    {
                        menu = false
                        onChange()
                    },
                    leadingIcon = { Icon(SwapIcon, null, Modifier.size(20.dp)) }
                )
                DropdownMenuItem(
                    { Text("Unmatch") },
                    {
                        menu = false
                        onUnmatch()
                    },
                    leadingIcon = { Icon(UnlinkIcon, null, Modifier.size(20.dp)) },
                    colors = MenuDefaults.itemColors(
                        textColor = MaterialTheme.colorScheme.error,
                        leadingIconColor = MaterialTheme.colorScheme.error
                    )
                )
            }
        }
    }
}

@Composable
private fun SkippedRow(e: SourceEvent, ctx: MatchContext, onMatch: () -> Unit) =
    ListRow({ Box(Modifier.alpha(0.55f)) { Leaf(e.date.month, e.date.day) } }, e.title, "Skipped, ${ctx.sources[e.source] ?: "Calendar"}") {
        TextButton(onMatch) { Text("Match") }
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChangeSheet(
    e: SourceEvent,
    start: MatchChoice,
    matches: List<String>,
    confirm: String,
    ctx: MatchContext,
    onDismiss: () -> Unit,
    onDone: (MatchChoice) -> Unit
) {
    var choice by remember { mutableStateOf(start) }
    var picking by remember { mutableStateOf(false) }
    var kinds by remember { mutableStateOf(false) }
    if (picking) {
        PeoplePicker(
            PeoplePick.One("Whose date is it?", banyanOnly = true),
            "date",
            onPick = { p ->
                (p as? Entry.Banyan)?.let {
                    val id = it.row.person.id
                    choice = when {
                        choice.type == DateType.ANNIVERSARY && choice.personId != null && choice.personId != id -> choice.copy(
                            partnerId = id
                        )
                        else -> ctx.retype(choice.copy(personId = id, newName = null, partnerId = null), choice.type)
                    }
                }
                picking = false
            },
            onDismiss = { picking = false }
        )
    }
    val person = choice.personId?.let { ctx.people[it] }
    val newName = guessTitle(e.title).name.takeIf { matches.isEmpty() }
    // The sheet is short, so it opens at its full height rather than half way.
    ModalBottomSheet(
        onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(Modifier.navigationBarsPadding().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
            Row(
                Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp).fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(16.dp))
                    .then(LocalContrast.current.cardBorder?.let { Modifier.border(it, RoundedCornerShape(16.dp)) } ?: Modifier)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val year = e.date.year.takeIf { choice.withYear }
                Leaf(e.date.month, e.date.day, year)
                Column(Modifier.weight(1f)) {
                    val names = ctx.names(choice)
                    Text(if (names.isEmpty()) e.title else shownAs(e, choice, names), style = MaterialTheme.typography.titleLarge)
                    Text(
                        listOfNotNull(
                            kindLabel(choice.type),
                            dayLabel(e.date.day, e.date.month) + (
                                year?.let {
                                    " $it"
                                } ?: ""
                                )
                        ).joinToString(", "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            val two = choice.type == DateType.ANNIVERSARY
            SheetCard(if (two) "Whose anniversary? Pick up to two" else "Whose date is it?") {
                val spouses = choice.personId?.let { ctx.spouses[it] }.orEmpty()
                val quick = (matches + choice.who + if (two) spouses else emptyList()).distinct().mapNotNull { ctx.people[it] }
                quick.forEach { p ->
                    val sub = when {
                        p.id in matches -> "Matches the name"
                        p.id in spouses -> "${person?.shortName()}'s spouse"
                        else -> "Picked"
                    }
                    if (two) {
                        val on = p.id in choice.who
                        CardRow(
                            { Avatar(p, 36.dp) },
                            p.displayName,
                            Modifier.toggleable(on, enabled = on || choice.who.size < 2, role = Role.Checkbox) {
                                choice = when (p.id) {
                                    choice.personId -> choice.copy(personId = choice.partnerId, partnerId = null)
                                    choice.partnerId -> choice.copy(partnerId = null)
                                    else -> if (choice.personId == null) {
                                        ctx.retype(choice.copy(personId = p.id, newName = null), choice.type)
                                    } else {
                                        choice.copy(partnerId = p.id)
                                    }
                                }
                            },
                            sub = sub
                        ) { Checkbox(on, null, enabled = on || choice.who.size < 2) }
                    } else {
                        CardRow(
                            { Avatar(p, 36.dp) },
                            p.displayName,
                            Modifier.selectable(choice.personId == p.id, role = Role.RadioButton) {
                                choice = choice.copy(personId = p.id, newName = null)
                            },
                            sub = sub
                        ) { RadioButton(choice.personId == p.id, null) }
                    }
                    CardDivider()
                }
                if (newName != null) {
                    val on = choice.personId == null && choice.newName != null
                    CardRow(
                        { Tile(Icons.Default.Add) },
                        "Add $newName as a new person",
                        Modifier.selectable(on, role = Role.RadioButton) {
                            choice = choice.copy(personId = null, partnerId = null, newName = newName)
                        }
                    ) { RadioButton(on, null) }
                    CardDivider()
                }
                CardRow(
                    { Tile(Icons.Default.Search) },
                    if (quick.isEmpty()) "Pick someone" else "Someone else",
                    Modifier.clickable { picking = true },
                    color = MaterialTheme.colorScheme.primary
                ) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            SheetCard("Date") {
                Box {
                    CardRow({ Tile(kindIcon(choice.type)) }, kindLabel(choice.type), Modifier.clickable { kinds = true }, sub = "Kind") {
                        Icon(Icons.Default.ArrowDropDown, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Box(Modifier.align(Alignment.BottomEnd).padding(end = 16.dp)) {
                        KindMenu(kinds, choice.type, { kinds = false }) { choice = ctx.retype(choice, it) }
                    }
                }
                e.date.year?.let { y ->
                    CardDivider()
                    CardRow(
                        { Tile(CalendarIcon) },
                        "${dayLabel(e.date.day, e.date.month)} $y",
                        Modifier.toggleable(choice.withYear, role = Role.Switch) { choice = choice.copy(withYear = it) },
                        sub = "Keep the year"
                    ) { Switch(choice.withYear, null) }
                }
            }
            Box(Modifier.padding(horizontal = 16.dp)) {
                val yes = if (confirm == "Add" && choice.partnerId != null) "Add to both" else confirm
                Actions("Cancel", yes, onDismiss, { onDone(choice) }, yesEnabled = choice.ready)
            }
        }
    }
}
