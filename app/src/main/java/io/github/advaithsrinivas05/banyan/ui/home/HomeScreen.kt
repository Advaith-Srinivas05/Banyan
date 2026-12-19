package io.github.advaithsrinivas05.banyan.ui.home

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.repo.KeepInTouch
import io.github.advaithsrinivas05.banyan.data.repo.KeepInTouchRepository
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.data.repo.PhoneSync
import io.github.advaithsrinivas05.banyan.domain.DateSuggestion
import io.github.advaithsrinivas05.banyan.domain.DateType
import io.github.advaithsrinivas05.banyan.domain.Due
import io.github.advaithsrinivas05.banyan.domain.Upcoming
import io.github.advaithsrinivas05.banyan.domain.YearlyDate
import io.github.advaithsrinivas05.banyan.domain.upcoming
import io.github.advaithsrinivas05.banyan.ui.common.displayName
import io.github.advaithsrinivas05.banyan.ui.common.enters
import io.github.advaithsrinivas05.banyan.ui.common.rememberEntrance
import io.github.advaithsrinivas05.banyan.ui.common.yearlyDates
import io.github.advaithsrinivas05.banyan.ui.people.Entry
import io.github.advaithsrinivas05.banyan.ui.people.NewPersonIcon
import io.github.advaithsrinivas05.banyan.ui.people.PeoplePick
import io.github.advaithsrinivas05.banyan.ui.people.PeoplePicker
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import io.github.advaithsrinivas05.banyan.ui.theme.accentButtonColors
import io.github.advaithsrinivas05.banyan.ui.touch.LogIcon
import io.github.advaithsrinivas05.banyan.ui.touch.LogSheet
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * [anyDates] is false until someone has a birthday, anniversary or custom date. [firstName] is yours, for the greeting;
 * [people] lets the cards show faces. [keepsInTouch] is false until someone has a keep-in-touch reminder; [due] are past
 * theirs, most overdue first, and [nextDue] is the next one after them.
 */
data class HomeState(
    val coming: List<Upcoming> = emptyList(),
    val anyDates: Boolean = false,
    val firstName: String? = null,
    val people: Map<String, Person> = emptyMap(),
    val keepsInTouch: Boolean = false,
    val due: List<Due> = emptyList(),
    val nextDue: Due? = null
)

/**
 * The year ahead for Home: people who have passed away are left to the Upcoming screen. It's 366 days so a 29 February a
 * year away still shows.
 */
fun comingUp(dates: List<YearlyDate>, today: LocalDate): List<Upcoming> = upcoming(dates, today, 366).filterNot { it.remembering }

/** "Good morning" before noon, "Good afternoon" before five, else "Good evening". */
fun greeting(hour: Int) = when {
    hour < 12 -> "Good morning"
    hour < 17 -> "Good afternoon"
    else -> "Good evening"
}

/** Everyone past their interval at [now], most overdue first, and whoever is due next; snoozed people are left out. */
fun dueAndNext(k: KeepInTouch, now: Long): Pair<List<Due>, Due?> {
    val (due, later) = k.overdue(Long.MAX_VALUE)
        .filter { (k.personRules[it.personId]?.snoozedUntil ?: 0) <= now }
        .partition { it.dueAt <= now }
    return due to later.firstOrNull()
}

/** What the person list is open for. */
private enum class Picking { LOG, DATE }

@HiltViewModel
class HomeViewModel
@Inject
constructor(
    private val people: PersonRepository,
    sync: PhoneSync,
    private val keep: KeepInTouchRepository,
    settings: AppSettings
) : ViewModel() {
    val toMatch = sync.dateSuggestions
    val dateSources = settings.dateSources
    val state =
        combine(people.people(), people.dates(), keep.state) { all, dates, k ->
            val (due, next) = dueAndNext(k, System.currentTimeMillis())
            HomeState(
                comingUp(yearlyDates(all, dates, emptySet(), false), LocalDate.now()),
                dates.any { it.type != DateType.DEATH },
                all.firstOrNull { it.isMe }?.let { it.firstName ?: it.displayName },
                all.associateBy { it.id },
                k.intervals.isNotEmpty(),
                due,
                next
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val groups = combine(keep.state, people.personTags(), ::keepGroups)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** [id]'s main number, for the banner's buttons. */
    fun number(id: String) = people.details(id).map { it?.phones?.firstOrNull()?.number }

    fun setKeep(tagId: String, days: Int?) {
        viewModelScope.launch { keep.setGroup(tagId, days) }
    }
}

@Composable
fun HomeScreen(
    onOpenPerson: (String) -> Unit,
    onEditPerson: (String) -> Unit,
    onAddPerson: () -> Unit,
    onSeeOverdue: () -> Unit,
    onSeeUpcoming: () -> Unit,
    onMatchDates: () -> Unit,
    onCalendars: () -> Unit,
    pickDate: Boolean = false,
    onPickDate: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state = viewModel.state.collectAsStateWithLifecycle().value ?: return
    val toMatch by viewModel.toMatch.collectAsStateWithLifecycle()
    val sources by viewModel.dateSources.collectAsStateWithLifecycle()
    var picking by remember { mutableStateOf<Picking?>(null) }
    var keeping by remember { mutableStateOf(false) }
    var logging by remember { mutableStateOf<Person?>(null) }
    LaunchedEffect(pickDate) {
        if (pickDate) {
            picking = Picking.DATE
            onPickDate()
        }
    }
    HomeContent(
        state,
        onOpenPerson,
        onSeeUpcoming = onSeeUpcoming,
        onSeeOverdue = onSeeOverdue,
        number = { id -> remember(id) { viewModel.number(id) }.collectAsStateWithLifecycle(null).value },
        toMatch = toMatch,
        calendars = sources.isNotEmpty(),
        onMatchDates = onMatchDates,
        onCalendars = onCalendars,
        onKeepInTouch = { keeping = true },
        onAddDate = { picking = Picking.DATE },
        onLog = { picking = Picking.LOG },
        onAddPerson = onAddPerson
    )
    picking?.let { what ->
        val log = what == Picking.LOG
        PeoplePicker(
            if (log) {
                PeoplePick.One("Who did you catch up with?", state.people.values.firstOrNull { it.isMe }?.id, banyanOnly = true)
            } else {
                PeoplePick.One("Whose date is it?", banyanOnly = true)
            },
            what.name,
            onPick = { e ->
                picking = null
                (e as? Entry.Banyan)?.row?.person?.let { if (log) logging = it else onEditPerson(it.id) }
            },
            onDismiss = { picking = null }
        )
    }
    logging?.let { LogSheet(it, { logging = null }) }
    if (keeping) {
        val groups by viewModel.groups.collectAsStateWithLifecycle()
        KeepInTouchSheet(groups, viewModel::setKeep) { keeping = false }
    }
}

/** Draws this [by] higher and gives the space back, so it overlaps whatever sits above it. */
private fun Modifier.pullUp(by: Dp) = layout { measurable, constraints ->
    val p = measurable.measure(constraints)
    val shift = by.roundToPx()
    layout(p.width, p.height - shift) { p.place(0, -shift) }
}

/**
 * Home on one screen: the banner with the next date on it, what's coming up, then who's due a call and calendar dates.
 * On opening, the banner's words and the two cards of dates come in one after another, unless it's a [still] picture.
 */
@Composable
fun HomeContent(
    state: HomeState,
    onOpenPerson: (String) -> Unit,
    today: LocalDate = LocalDate.now(),
    hour: Int = LocalTime.now().hour,
    onSeeUpcoming: () -> Unit = {},
    onSeeOverdue: () -> Unit = {},
    number: @Composable (String) -> String? = { null },
    toMatch: List<DateSuggestion> = emptyList(),
    calendars: Boolean = false,
    onMatchDates: () -> Unit = {},
    onCalendars: () -> Unit = {},
    onKeepInTouch: () -> Unit = {},
    onAddDate: () -> Unit = {},
    onLog: () -> Unit = {},
    onAddPerson: () -> Unit = {},
    still: Boolean = false
) {
    val entrance = rememberEntrance(tween(750, delayMillis = 120, easing = LinearEasing), on = !still)
    // The soonest day's dates go on the banner, whether that's today or later.
    val next = state.coming.takeWhile { it.date == state.coming.first().date }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val room = maxHeight
        // Fills the screen exactly, the two square tiles taking up the slack; it only scrolls when the text can't fit.
        Column(Modifier.verticalScroll(rememberScrollState()).heightIn(min = room).height(IntrinsicSize.Min)) {
            CanopyHeader(
                today,
                greeting(hour) + (state.firstName?.let { ", $it" } ?: ""),
                this@BoxWithConstraints.maxWidth,
                canopyHeight(this@BoxWithConstraints.maxWidth, room),
                entrance
            ) {
                if (next.isNotEmpty()) {
                    NextUp(next, today, state.people, onOpenPerson, onSeeUpcoming, number, Modifier.enters(entrance, 0.21f, 0.69f))
                }
            }
            Column(
                Modifier.weight(1f).padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val overlap = Modifier.pullUp(24.dp).enters(entrance, 0.32f, 0.8f)
                if (state.anyDates) {
                    ComingUpTile(state.coming.drop(next.size), today, state.people, onOpenPerson, onSeeUpcoming, onAddDate, overlap)
                } else {
                    AddDatesCard(toMatch.size, onMatchDates, overlap)
                }
                TileRow(Modifier.weight(1f).enters(entrance, 0.42f, 0.9f)) {
                    DueTile(state, today, Modifier.weight(1f), onSeeOverdue, onKeepInTouch)
                    DatesTile(toMatch, calendars, Modifier.weight(1f), onMatchDates, onCalendars)
                }
                TileRow(Modifier.height(IntrinsicSize.Min).enters(entrance, 0.52f, 1f)) {
                    ActionTile(LogIcon, "Log a catch-up", Modifier.weight(1f), onLog)
                    ActionTile(NewPersonIcon, "Add a person", Modifier.weight(1f), onAddPerson)
                }
            }
        }
    }
}

/** Two tiles side by side. */
@Composable
private fun TileRow(modifier: Modifier, content: @Composable RowScope.() -> Unit) =
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(12.dp), content = content)

/** Sits where a date would, before there are any: a + in place of a face. */
@Composable
private fun AddDatesCard(toMatch: Int, onMatchDates: () -> Unit, modifier: Modifier) {
    Card(
        modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        border = LocalContrast.current.cardBorder
    ) {
        Column(Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Coming up",
                Modifier.padding(horizontal = 16.dp),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.tertiary
            )
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.tertiaryContainer),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Default.Add, null, tint = MaterialTheme.colorScheme.onTertiaryContainer) }
                Column(Modifier.weight(1f)) {
                    Text("Add the dates that matter", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        if (toMatch > 0) {
                            "Birthdays and anniversaries show here, with a reminder on the day."
                        } else {
                            "Add a birthday or anniversary on someone's profile and it shows here, with a reminder on the day."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (toMatch > 0) {
                Button(onMatchDates, Modifier.padding(start = 68.dp), colors = accentButtonColors()) {
                    Text(if (toMatch == 1) "Add 1 from Contacts" else "Add $toMatch from Contacts")
                }
            }
        }
    }
}

@Composable
internal fun DateTile(date: LocalDate) {
    Column(Modifier.width(40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            date.month.getDisplayName(TextStyle.SHORT, LocalConfiguration.current.locales[0]).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(date.dayOfMonth.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    }
}

/** "today", "tomorrow", "on Sunday" within a week, else "in 12 days". */
internal fun whenLabel(date: LocalDate, today: LocalDate): String {
    val n = ChronoUnit.DAYS.between(today, date)
    return when {
        n == 0L -> "today"
        n == 1L -> "tomorrow"
        n == -1L -> "yesterday"
        n < 0 -> "${-n} days ago"
        n < 7 -> "on " + date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())
        else -> "in $n days"
    }
}
