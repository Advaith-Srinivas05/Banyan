package io.github.advaithsrinivas05.banyan.ui.home

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.advaithsrinivas05.banyan.R
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.db.ImportantDate
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.Tag
import io.github.advaithsrinivas05.banyan.data.reminderDefaults
import io.github.advaithsrinivas05.banyan.data.repo.GroupRepository
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.data.repo.PhoneSync
import io.github.advaithsrinivas05.banyan.domain.DateType
import io.github.advaithsrinivas05.banyan.domain.ReminderDefaults
import io.github.advaithsrinivas05.banyan.domain.Upcoming
import io.github.advaithsrinivas05.banyan.domain.YearlyDate
import io.github.advaithsrinivas05.banyan.domain.datesIn
import io.github.advaithsrinivas05.banyan.domain.upcoming
import io.github.advaithsrinivas05.banyan.ui.common.BarIcon
import io.github.advaithsrinivas05.banyan.ui.common.FloatingBar
import io.github.advaithsrinivas05.banyan.ui.common.Leaves
import io.github.advaithsrinivas05.banyan.ui.common.StarIcon
import io.github.advaithsrinivas05.banyan.ui.common.strokeIcon
import io.github.advaithsrinivas05.banyan.ui.common.yearlyDates
import io.github.advaithsrinivas05.banyan.ui.groups.AddToGroupSheet
import io.github.advaithsrinivas05.banyan.ui.groups.PickedSheet
import io.github.advaithsrinivas05.banyan.ui.people.AllCircle
import io.github.advaithsrinivas05.banyan.ui.people.FilterButton
import io.github.advaithsrinivas05.banyan.ui.people.Pick
import io.github.advaithsrinivas05.banyan.ui.people.cardSlice
import io.github.advaithsrinivas05.banyan.ui.person.RemindersDialog
import io.github.advaithsrinivas05.banyan.ui.phone.kindIcon
import io.github.advaithsrinivas05.banyan.ui.settings.CalendarIcon
import io.github.advaithsrinivas05.banyan.ui.settings.rememberPermissionAsk
import io.github.advaithsrinivas05.banyan.ui.theme.LocalBrand
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * [remindersOn] is the Settings switch; rows without a reminder are only marked while it's on. [dates] and [people] are
 * by id, for what select mode does; [tags] are the groups to add people to. [yearly] is what the calendar's months are
 * filled from, and [ready] is false until they have loaded.
 */
data class UpcomingState(
    val items: List<Upcoming> = emptyList(),
    val remindersOn: Boolean = false,
    val dates: Map<String, ImportantDate> = emptyMap(),
    val people: Map<String, Person> = emptyMap(),
    val defaults: ReminderDefaults = ReminderDefaults(),
    val tags: List<Tag> = emptyList(),
    val yearly: List<YearlyDate> = emptyList(),
    val ready: Boolean = true
)

enum class UpcomingFilter(val label: String, val type: DateType) {
    BIRTHDAYS("Birthdays", DateType.BIRTHDAY),
    ANNIVERSARIES("Anniversaries", DateType.ANNIVERSARY),
    OTHER("Other dates", DateType.CUSTOM)
}

fun Upcoming.matches(f: UpcomingFilter) = when (f) {
    UpcomingFilter.BIRTHDAYS -> type == DateType.BIRTHDAY && !remembering
    UpcomingFilter.ANNIVERSARIES -> type == DateType.ANNIVERSARY
    UpcomingFilter.OTHER -> type == DateType.CUSTOM || type == DateType.DEATH || remembering
}

/** An upcoming row's dates: one, or both partners' for a shared anniversary. */
private val Upcoming.dateIds get() = key.split(",")

@HiltViewModel
class UpcomingViewModel
@Inject
constructor(
    private val people: PersonRepository,
    settings: AppSettings,
    private val groups: GroupRepository,
    private val sync: PhoneSync
) : ViewModel() {
    private val reminders = combine(settings.kinds, settings.notificationsOn, settings.rememberDeceased, ::reminderDefaults)

    val state = combine(people.people(), people.dates(), reminders, groups.all()) { all, dates, defaults, tags ->
        val yearly = yearlyDates(all, dates, defaults)
        // 366 so a 29 February a year away still shows.
        UpcomingState(
            upcoming(yearly, LocalDate.now(), 366),
            defaults.days.isNotEmpty(),
            dates.associateBy { it.id },
            all.associateBy { it.id },
            defaults,
            tags.sortedBy { it.name.lowercase() },
            yearly
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UpcomingState(ready = false))

    /** [id]'s main number, for a selected date's buttons. */
    fun number(id: String) = people.details(id).map { it?.phones?.firstOrNull()?.number }

    fun setReminders(dateIds: Collection<String>, apply: (ImportantDate, Boolean) -> ImportantDate) {
        val s = state.value
        viewModelScope.launch {
            dateIds.mapNotNull { s.dates[it] }.forEach { d -> people.saveDate(apply(d, s.people[d.personId]?.isDeceased == true)) }
        }
    }

    /** Stars everyone in [ids], unless they all are already; then unstars them. */
    fun star(ids: Collection<String>) {
        val on = !ids.all { state.value.people[it]?.starred == true }
        viewModelScope.launch {
            ids.forEach {
                people.setStarred(it, on)
                sync.star(it, on)
            }
        }
    }

    fun addTo(ids: Collection<String>, tagIds: Set<String>) {
        viewModelScope.launch { tagIds.forEach { groups.addMembers(it, ids) } }
    }

    fun createGroup(tag: Tag) {
        viewModelScope.launch { groups.save(tag) }
    }

    /** Whether Android must first let Banyan change contacts before starring. */
    fun needsWrite() = sync.contactsOn() && !sync.canChangeContacts()
}

enum class UpcomingAction { GROUP, REMINDER, FAVOURITE }

@Composable
fun UpcomingScreen(
    onBack: () -> Unit,
    onOpenPerson: (String) -> Unit,
    month: String? = null,
    date: String? = null,
    viewModel: UpcomingViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var picked by remember { mutableStateOf<Set<String>?>(null) }
    var action by remember { mutableStateOf<UpcomingAction?>(null) }
    val start = remember(month) { month?.let { runCatching { YearMonth.parse(it) }.getOrNull() } }
    val items = state.items.filter { it.key in picked.orEmpty() }
    val ids = items.flatMap { it.personIds }.distinct()
    val star = {
        viewModel.star(ids)
        picked = null
    }
    val askWrite = rememberPermissionAsk(Manifest.permission.WRITE_CONTACTS) { star() }
    UpcomingContent(
        state,
        onBack,
        onOpenPerson,
        picked = picked,
        onPicked = { picked = it },
        start = start,
        select = date,
        number = { id -> remember(id) { viewModel.number(id) }.collectAsStateWithLifecycle(null).value }
    ) { a ->
        when {
            a != UpcomingAction.FAVOURITE -> action = a
            viewModel.needsWrite() -> askWrite()
            else -> star()
        }
    }
    when (action) {
        UpcomingAction.GROUP -> AddToGroupSheet(ids.size, state.tags, viewModel::createGroup, { action = null }) {
            viewModel.addTo(ids, it)
            action = null
            picked = null
        }
        UpcomingAction.REMINDER -> {
            val dateIds = items.flatMap { it.dateIds }
            val first = dateIds.firstNotNullOfOrNull { state.dates[it] }
            if (first != null) {
                val title = if (items.size == 1) "Reminders for 1 date" else "Reminders for ${items.size} dates"
                RemindersDialog(title, first, state.people[first.personId]?.isDeceased == true, state.defaults, { action = null }) {
                    viewModel.setReminders(dateIds, it)
                    action = null
                    picked = null
                }
            }
        }
        else -> Unit
    }
}

/** The bar's height under the status bar. */
private val BAR = 64.dp

/** How tall the page under the bar must be to keep the calendar on it and still list a few dates. */
private val ROOM = 540.dp

/**
 * A month at a time over its dates, starting on [start], or the whole year ahead as a list. [select] is the key of the
 * date selected to begin with. [picked] is the keys picked in select mode, null outside it; [onPicked] changes them and
 * [onAction] acts on them.
 */
@Composable
fun UpcomingContent(
    state: UpcomingState,
    onBack: () -> Unit,
    onOpenPerson: (String) -> Unit,
    today: LocalDate = LocalDate.now(),
    picked: Set<String>? = null,
    onPicked: (Set<String>?) -> Unit = {},
    start: YearMonth? = null,
    select: String? = null,
    number: @Composable (String) -> String? = { null },
    onAction: (UpcomingAction) -> Unit = {}
) {
    // None picked shows every date.
    var filters by rememberSaveable { mutableStateOf(emptySet<UpcomingFilter>()) }
    var filtering by remember { mutableStateOf(false) }
    var asList by rememberSaveable { mutableStateOf(false) }
    var selected by rememberSaveable { mutableStateOf(select) }
    fun List<Upcoming>.filtered() = filter { u -> filters.isEmpty() || filters.any(u::matches) }
    val months = rememberMonths(start ?: YearMonth.from(today))
    val month = months.month
    val datesOf = remember(state.yearly, filters) { { m: YearMonth -> datesIn(state.yearly, m, remembering = true).filtered() } }
    val shown = if (asList) remember(state.items, filters) { state.items.filtered() } else remember(datesOf, month) { datesOf(month) }
    val locale = LocalConfiguration.current.locales[0]
    val groups = remember(shown, asList, today, locale) { grouped(shown, asList, today, locale) }
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    fun toggle(keys: List<String>) {
        val p = picked.orEmpty()
        onPicked(if (p.containsAll(keys)) p - keys.toSet() else p + keys)
    }
    BackHandler(picked != null) { onPicked(null) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        BannerBar {
            if (picked != null) {
                val people = state.items.filter { it.key in picked }.flatMap { it.personIds }.distinct().size
                val dates = if (picked.size == 1) "1 date" else "${picked.size} dates"
                val all = shown.isNotEmpty() && shown.all { it.key in picked }
                AllCircle(all, "All", { toggle(shown.map { it.key }) })
                BarTitle(if (picked.isEmpty()) "Select dates" else "$dates · ${if (people == 1) "1 person" else "$people people"}")
                TextButton({ onPicked(null) }, colors = ButtonDefaults.textButtonColors(contentColor = LocalContentColor.current)) {
                    Text("Cancel")
                }
            } else {
                IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                BarTitle("Upcoming")
                FilterButton(filters.size) { filtering = true }
                IconButton({
                    asList = !asList
                    // Back on the calendar, a date selected in the list is still in sight.
                    if (!asList) {
                        state.items.firstOrNull { it.key == selected }?.let { scope.launch { months.showMonth(YearMonth.from(it.date)) } }
                    }
                }) { if (asList) Icon(CalendarIcon, "Show calendar") else Icon(ListIcon, "Show list") }
            }
        }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            // With room for both, the calendar stays put and only the dates under it scroll.
            val fixed = !asList && maxHeight >= ROOM
            val above = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + BAR
            val calendar = @Composable {
                val day = shown.firstOrNull { it.key == selected }?.date
                MonthCalendar(months, today, state.people, datesOf, day, above) { d ->
                    val keys = shown.filter { it.date == d }.map { it.key }
                    // More taps on a day go through its dates, then let go of it.
                    if (picked != null) toggle(keys) else selected = keys.getOrNull(keys.indexOf(selected) + 1)
                }
            }

            // A selected date further down than what's on screen isn't there to scroll itself into view.
            val index = groups.flatMap { (title, rows) -> listOfNotNull(title) + rows.map { it.key } }.indexOf(selected)
            val at = index + if (asList || fixed) 0 else 1
            val found = index >= 0
            var seen by rememberSaveable { mutableStateOf(month to asList) }
            LaunchedEffect(selected, found, month, asList) {
                val moved = if (fixed) seen != month to asList else seen.second != asList
                seen = month to asList
                if (!found) {
                    if (moved) list.scrollToItem(0)
                    return@LaunchedEffect
                }
                val info = snapshotFlow { list.layoutInfo }.first { it.totalItemsCount > at }
                if (info.visibleItemsInfo.none { it.index == at }) list.animateScrollToItem(at, -info.viewportSize.height / 3)
            }

            val under = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            Column {
                // Over the dates, so its shadow falls on them.
                if (fixed) Box(Modifier.zIndex(1f)) { calendar() }
                LazyColumn(
                    Modifier.fillMaxWidth().weight(1f),
                    list,
                    PaddingValues(
                        top = when {
                            asList -> 6.dp
                            fixed -> 12.dp
                            else -> 0.dp
                        },
                        bottom = under + if (picked != null) 104.dp else 24.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(if (asList) 8.dp else 0.dp)
                ) {
                    if (!asList && !fixed) item(key = "calendar") { Box(Modifier.padding(bottom = 8.dp)) { calendar() } }
                    if (shown.isEmpty() && state.ready) {
                        item(key = "none") {
                            Text(
                                when {
                                    state.items.isEmpty() -> "Add birthdays and anniversaries on someone's profile."
                                    asList -> "Nothing in the next year"
                                    else -> {
                                        val name = month.month.getDisplayName(TextStyle.FULL_STANDALONE, locale)
                                        if (filters.isEmpty()) "No dates in $name" else "Nothing you're showing is in $name"
                                    }
                                },
                                Modifier.fillMaxWidth().padding(24.dp),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    groups.forEach { (title, rows) ->
                        if (title != null) {
                            item(key = title) {
                                Text(
                                    title,
                                    Modifier.padding(start = 16.dp, top = 4.dp, bottom = if (asList) 0.dp else 8.dp).semantics {
                                        heading()
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        itemsIndexed(rows, key = { _, u -> u.key }) { i, u ->
                            val first = i == 0
                            val last = i == rows.lastIndex
                            val newDay = first || rows[i - 1].date != u.date
                            val row = @Composable { modifier: Modifier ->
                                DateRow(
                                    u,
                                    today,
                                    state.people,
                                    selected = picked == null && u.key == selected,
                                    ticked = picked?.contains(u.key) == true,
                                    quiet = state.remindersOn && u.offsets.isEmpty(),
                                    number,
                                    onOpenPerson,
                                    onLongClick = { toggle(listOf(u.key)) },
                                    onClick = {
                                        if (picked != null) toggle(listOf(u.key)) else selected = u.key.takeIf { it != selected }
                                    },
                                    modifier,
                                    inCard = !asList,
                                    showDay = asList || newDay
                                )
                            }
                            if (asList) {
                                row(Modifier.padding(horizontal = 12.dp))
                            } else {
                                // The dates of a section share one card, with a line between days.
                                Column(
                                    Modifier.padding(start = 12.dp, end = 12.dp, bottom = if (last) 12.dp else 0.dp)
                                        .cardSlice(first, last, MaterialTheme.colorScheme.surfaceContainerLow, 18.dp)
                                ) {
                                    if (newDay && !first) HorizontalDivider(Modifier.padding(start = 68.dp, end = 12.dp))
                                    row(
                                        Modifier.padding(
                                            start = 3.dp,
                                            end = 3.dp,
                                            top = if (first) 3.dp else 0.dp,
                                            bottom = if (last) 3.dp else 0.dp
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (picked != null) {
                val any = picked.isNotEmpty()
                FloatingBar(Modifier.align(Alignment.BottomCenter).navigationBarsPadding()) {
                    BarIcon(painterResource(R.drawable.ic_nav_groups), "Add to group", { onAction(UpcomingAction.GROUP) }, enabled = any)
                    BarIcon(rememberVectorPainter(Icons.Default.Notifications), "Reminder", {
                        onAction(UpcomingAction.REMINDER)
                    }, enabled = any)
                    BarIcon(rememberVectorPainter(StarIcon), "Favourite", { onAction(UpcomingAction.FAVOURITE) }, enabled = any)
                }
            }
        }
    }
    if (filtering) {
        KindSheet(state.items, filters, { f -> filters = if (f in filters) filters - f else filters + f }, { filters = emptySet() }) {
            filtering = false
        }
    }
}

/**
 * [dates] under their titles: by month for a list, else what's left of this month and then what has gone by. A month
 * with only one of those has no title for it, unless it has gone by.
 */
private fun grouped(dates: List<Upcoming>, asList: Boolean, today: LocalDate, locale: Locale): List<Pair<String?, List<Upcoming>>> {
    if (asList) {
        return dates.groupBy { YearMonth.from(it.date) }.map { (m, rows) ->
            val name = m.month.getDisplayName(TextStyle.FULL_STANDALONE, locale)
            (if (m.year == today.year) name else "$name ${m.year}") to rows
        }
    }
    val (left, gone) = dates.partition { it.date >= today }
    return when {
        gone.isEmpty() -> listOf(null to left)
        YearMonth.from(gone.first().date) != YearMonth.from(today) -> listOf(null to gone)
        left.isEmpty() -> listOf("Earlier this month" to gone)
        else -> listOf("Still to come" to left, "Earlier this month" to gone)
    }
}

private val ListIcon = strokeIcon("List", "M8 6h12M8 12h12M8 18h12M4 6h.01M4 12h.01M4 18h.01")

/** The top of the banner, which stays put while the rest of it scrolls away. */
@Composable
private fun BannerBar(content: @Composable RowScope.() -> Unit) {
    val brand = LocalBrand.current
    val contrast = LocalContrast.current
    Box(Modifier.background(brand.container)) {
        Leaves(brand, Modifier.matchParentSize().alpha(0.35f))
        Row(
            Modifier.statusBarsPadding().fillMaxWidth().height(BAR).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Ticks are filled in the banner's text colour, as the accent is too close to the banner itself.
            CompositionLocalProvider(
                LocalContentColor provides brand.content,
                LocalContrast provides contrast.copy(accentFill = brand.content, onAccentFill = brand.container)
            ) { content() }
        }
    }
}

@Composable
private fun RowScope.BarTitle(text: String) = Text(
    text,
    Modifier.weight(1f).padding(start = 4.dp).semantics { heading() },
    style = MaterialTheme.typography.titleLarge,
    fontWeight = FontWeight.SemiBold,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis
)

/** Picks which kinds of date show, with how many of [dates] each has. */
@Composable
private fun KindSheet(
    dates: List<Upcoming>,
    on: Set<UpcomingFilter>,
    onToggle: (UpcomingFilter) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val n = dates.count { u -> on.isEmpty() || on.any(u::matches) }
    PickedSheet("Show only", "Clear", onClear.takeIf { on.isNotEmpty() }, if (n == 1) "Show 1 date" else "Show $n dates", onDismiss) {
        UpcomingFilter.entries.forEach { f ->
            val scheme = MaterialTheme.colorScheme
            val accent = LocalContrast.current
            val picked = f in on
            val ink = if (picked) scheme.onSecondaryContainer else scheme.onSurface
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .background(if (picked) scheme.secondaryContainer else Color.Transparent)
                    .toggleable(picked, role = Role.Checkbox) { onToggle(f) }
                    .heightIn(min = 56.dp).padding(horizontal = 12.dp, vertical = 8.dp),
                Arrangement.spacedBy(14.dp),
                Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(12.dp))
                        .background(if (picked) accent.accentFill else scheme.surfaceContainerHighest),
                    Alignment.Center
                ) { Icon(kindIcon(f.type), null, Modifier.size(22.dp), tint = if (picked) accent.onAccentFill else scheme.onSurface) }
                Column(Modifier.weight(1f)) {
                    Text(f.label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = ink)
                    Text(
                        "${dates.count { it.matches(f) }} in the next year",
                        style = MaterialTheme.typography.bodySmall,
                        color = ink.copy(alpha = 0.8f)
                    )
                }
                Pick(picked, 26.dp, ring = ink.copy(alpha = 0.55f))
            }
        }
    }
}
