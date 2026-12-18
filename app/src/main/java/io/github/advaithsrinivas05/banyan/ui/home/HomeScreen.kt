package io.github.advaithsrinivas05.banyan.ui.home

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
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
import io.github.advaithsrinivas05.banyan.domain.DAY_MS
import io.github.advaithsrinivas05.banyan.domain.DateSuggestion
import io.github.advaithsrinivas05.banyan.domain.DateType
import io.github.advaithsrinivas05.banyan.domain.SuggestionKind
import io.github.advaithsrinivas05.banyan.domain.Upcoming
import io.github.advaithsrinivas05.banyan.domain.YearlyDate
import io.github.advaithsrinivas05.banyan.domain.upcoming
import io.github.advaithsrinivas05.banyan.ui.common.Avatar
import io.github.advaithsrinivas05.banyan.ui.common.displayName
import io.github.advaithsrinivas05.banyan.ui.common.yearlyDates
import io.github.advaithsrinivas05.banyan.ui.person.open
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import io.github.advaithsrinivas05.banyan.ui.theme.accentButtonColors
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

/** Someone due a call: past their interval ([overdue]) or within [SOON_DAYS] of it. */
data class DueFace(val person: Person, val overdue: Boolean)

/**
 * [anyDates] is false until someone has a birthday, anniversary or custom date. [firstName] is yours, for the greeting;
 * [people] lets the Today card show faces.
 */
data class HomeState(
    val coming: List<Upcoming> = emptyList(),
    val anyDates: Boolean = false,
    val firstName: String? = null,
    val people: Map<String, Person> = emptyMap(),
    val due: List<DueFace> = emptyList()
)

private const val COMING_DAYS = 30L
private const val COMING_CARDS = 10
private const val SOON_DAYS = 3

/** The next [days] days for Home's card: people who have passed away are left to the Upcoming screen. */
fun comingUp(dates: List<YearlyDate>, today: LocalDate, days: Long = COMING_DAYS): List<Upcoming> =
    upcoming(dates, today, days).filterNot { it.remembering }

/** "Good morning" before noon, "Good afternoon" before five, else "Good evening". */
fun greeting(hour: Int) = when {
    hour < 12 -> "Good morning"
    hour < 17 -> "Good afternoon"
    else -> "Good evening"
}

/** Overdue people first, then those due within [SOON_DAYS]; snoozed people are left out. */
fun dueFaces(k: KeepInTouch, now: Long): List<DueFace> = k.overdue(now + SOON_DAYS * DAY_MS)
    .filter { (k.personRules[it.personId]?.snoozedUntil ?: 0) <= now }
    .mapNotNull { d -> k.people[d.personId]?.let { DueFace(it, d.dueAt <= now) } }

@HiltViewModel
class HomeViewModel
@Inject
constructor(
    private val people: PersonRepository,
    sync: PhoneSync,
    keep: KeepInTouchRepository,
    settings: AppSettings
) : ViewModel() {
    val toMatch = sync.dateSuggestions
    val dateSources = settings.dateSources
    val state =
        combine(people.people(), people.dates(), keep.state) { all, dates, k ->
            HomeState(
                comingUp(yearlyDates(all, dates, emptySet(), false), LocalDate.now()),
                dates.any { it.type != DateType.DEATH },
                all.firstOrNull { it.isMe }?.let { it.firstName ?: it.displayName },
                all.associateBy { it.id },
                dueFaces(k, System.currentTimeMillis())
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** [id]'s main number, for the Today card's buttons. */
    fun number(id: String) = people.details(id).map { it?.phones?.firstOrNull()?.number }
}

@Composable
fun HomeScreen(
    onOpenPerson: (String) -> Unit,
    onSeeOverdue: () -> Unit,
    onSeeUpcoming: () -> Unit,
    onMatchDates: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state = viewModel.state.collectAsStateWithLifecycle().value ?: return
    val toMatch by viewModel.toMatch.collectAsStateWithLifecycle()
    val sources by viewModel.dateSources.collectAsStateWithLifecycle()
    var logging by remember { mutableStateOf<Person?>(null) }
    HomeContent(
        state,
        onOpenPerson,
        onSeeUpcoming = onSeeUpcoming,
        onSeeOverdue = onSeeOverdue,
        onLog = { logging = it },
        number = { id -> remember(id) { viewModel.number(id) }.collectAsStateWithLifecycle(null).value },
        toMatch = toMatch.size,
        onMatchDates = onMatchDates
    ) {
        when {
            !state.anyDates -> Unit
            toMatch.isNotEmpty() -> MatchDatesCard(toMatch, onMatchDates)
            sources.isNotEmpty() -> AllMatched(onMatchDates)
        }
    }
    logging?.let { LogSheet(it, { logging = null }) }
}

@Composable
private fun MatchDatesCard(list: List<DateSuggestion>, onReview: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = LocalContrast.current.cardBorder
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    if (list.size == 1) "1 date to match" else "${list.size} dates to match",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    SuggestionKind.entries.mapNotNull { k ->
                        list.count { it.kind == k }.takeIf { it > 0 }?.let { "$it ${k.name.lowercase()}" }
                    }.joinToString(", ").replaceFirstChar { it.uppercase() } + " to review",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(onReview, colors = accentButtonColors()) { Text("Review") }
        }
    }
}

/** Once every calendar date is dealt with, a quiet way back to change them. */
@Composable
private fun AllMatched(onReview: () -> Unit) =
    Row(Modifier.fillMaxWidth().padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            "All calendar dates matched",
            Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        TextButton(onReview) { Text("Review") }
    }

/** Draws this [by] higher and gives the space back, so it overlaps whatever sits above it. */
private fun Modifier.pullUp(by: Dp) = layout { measurable, constraints ->
    val p = measurable.measure(constraints)
    val shift = by.roundToPx()
    layout(p.width, p.height - shift) { p.place(0, -shift) }
}

/** Home: the brand header, today's dates, what's coming up and who's due a call. [number] is someone's main number. */
@Composable
fun HomeContent(
    state: HomeState,
    onOpenPerson: (String) -> Unit,
    today: LocalDate = LocalDate.now(),
    hour: Int = LocalTime.now().hour,
    onSeeUpcoming: () -> Unit = {},
    onSeeOverdue: () -> Unit = {},
    onLog: (Person) -> Unit = {},
    number: @Composable (String) -> String? = { null },
    toMatch: Int = 0,
    onMatchDates: () -> Unit = {},
    extra: @Composable () -> Unit = {}
) {
    val (onDay, rest) = state.coming.partition { it.date == today }
    // With nothing today, the soonest day's dates take the card over the header instead.
    val next = if (onDay.isEmpty()) rest.takeWhile { it.date == rest.first().date } else emptyList()
    val later = rest.drop(next.size)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        CanopyHeader(today, greeting(hour) + (state.firstName?.let { ", $it" } ?: ""))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val overlap = Modifier.pullUp(24.dp).padding(horizontal = 16.dp)
            when {
                onDay.isNotEmpty() -> TodayCard("Today", onDay, today, state.people, onOpenPerson, number, overlap)
                next.isNotEmpty() -> TodayCard("Next up", next, today, state.people, onOpenPerson, { null }, overlap)
                !state.anyDates -> AddDatesCard(toMatch, onMatchDates, overlap)
                else -> Spacer(Modifier.height(4.dp))
            }
            if (state.anyDates) ComingUp(later, state.coming.size, today, onOpenPerson, onSeeUpcoming)
            if (state.due.isNotEmpty()) DueRow(state.due, onLog, onSeeOverdue)
            Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) { extra() }
        }
    }
}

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
private fun TodayCard(
    label: String,
    items: List<Upcoming>,
    today: LocalDate,
    people: Map<String, Person>,
    onOpenPerson: (String) -> Unit,
    number: @Composable (String) -> String?,
    modifier: Modifier
) {
    val context = LocalContext.current
    Card(
        modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        border = LocalContrast.current.cardBorder
    ) {
        Column(Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                label,
                Modifier.padding(horizontal = 16.dp),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.tertiary
            )
            items.forEach { u ->
                val id = u.personIds.first()
                Row(
                    Modifier.fillMaxWidth().clickable { onOpenPerson(id) }.padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    people[id]?.let { Avatar(it, 40.dp) }
                    Column(Modifier.weight(1f)) {
                        Text(u.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (u.date == today) u.kind else "${u.kind}, ${whenLabel(u.date, today)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                val n = number(id) ?: return@forEach
                Row(Modifier.padding(start = 68.dp, end = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button({ context.open(Intent(Intent.ACTION_DIAL, "tel:$n".toUri())) }, colors = accentButtonColors()) {
                        Text("Call")
                    }
                    OutlinedButton({ context.open(Intent(Intent.ACTION_SENDTO, "smsto:$n".toUri())) }) { Text("Message") }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String, action: String? = null, onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text,
            Modifier.weight(1f).padding(vertical = 12.dp),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        action?.let { TextButton(onAction) { Text(it) } }
    }
}

@Composable
private fun ComingUp(later: List<Upcoming>, coming: Int, today: LocalDate, onOpenPerson: (String) -> Unit, onSeeAll: () -> Unit) {
    Column {
        SectionLabel("Coming up", "See all", onSeeAll)
        if (later.isEmpty()) {
            Text(
                if (coming > 0) "Nothing else in the next 30 days." else "Nothing in the next 30 days.",
                Modifier.padding(horizontal = 20.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@Column
        }
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(later.take(COMING_CARDS), key = { it.key }) { u ->
                Card(
                    { onOpenPerson(u.personIds.first()) },
                    Modifier.width(132.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = LocalContrast.current.cardBorder
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(
                            u.date.month.getDisplayName(TextStyle.SHORT, LocalConfiguration.current.locales[0]).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text("${u.date.dayOfMonth}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        Text(
                            u.title,
                            Modifier.padding(top = 6.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${u.kind}, ${whenLabel(u.date, today)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DueRow(due: List<DueFace>, onLog: (Person) -> Unit, onSeeAll: () -> Unit) {
    Column {
        SectionLabel("Due a call", "See all", onSeeAll)
        LazyRow(contentPadding = PaddingValues(horizontal = 12.dp)) {
            items(due, key = { it.person.id }) { f ->
                Column(
                    Modifier.width(76.dp).clip(RoundedCornerShape(12.dp)).clickable(onClickLabel = "Log a catch-up") { onLog(f.person) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val ring = if (f.overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant
                    Avatar(f.person, 48.dp, Modifier.border(2.dp, ring, CircleShape).padding(4.dp))
                    Text(
                        f.person.firstName ?: f.person.displayName,
                        Modifier.padding(top = 4.dp),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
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
        n < 7 -> "on " + date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())
        else -> "in $n days"
    }
}
