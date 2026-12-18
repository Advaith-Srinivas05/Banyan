package io.github.advaithsrinivas05.banyan.ui.home

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
import io.github.advaithsrinivas05.banyan.data.repo.GroupRepository
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.data.repo.PhoneSync
import io.github.advaithsrinivas05.banyan.domain.DateType
import io.github.advaithsrinivas05.banyan.domain.Upcoming
import io.github.advaithsrinivas05.banyan.domain.upcoming
import io.github.advaithsrinivas05.banyan.ui.common.BarIcon
import io.github.advaithsrinivas05.banyan.ui.common.BellOffIcon
import io.github.advaithsrinivas05.banyan.ui.common.FloatingBar
import io.github.advaithsrinivas05.banyan.ui.common.StarIcon
import io.github.advaithsrinivas05.banyan.ui.common.yearlyDates
import io.github.advaithsrinivas05.banyan.ui.groups.AddToGroupSheet
import io.github.advaithsrinivas05.banyan.ui.people.Pick
import io.github.advaithsrinivas05.banyan.ui.people.SelectTopBar
import io.github.advaithsrinivas05.banyan.ui.person.ReminderDefaults
import io.github.advaithsrinivas05.banyan.ui.person.RemindersDialog
import io.github.advaithsrinivas05.banyan.ui.settings.CalendarIcon
import io.github.advaithsrinivas05.banyan.ui.settings.rememberPermissionAsk
import io.github.advaithsrinivas05.banyan.ui.theme.BarEdge
import io.github.advaithsrinivas05.banyan.ui.theme.pageTopAppBarColors
import java.time.LocalDate
import java.time.format.TextStyle
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * [remindersOn] is the Settings switch; rows without a reminder are only marked while it's on. [dates] and [people] are
 * by id, for what select mode does; [tags] are the groups to add people to.
 */
data class UpcomingState(
    val items: List<Upcoming> = emptyList(),
    val remindersOn: Boolean = false,
    val dates: Map<String, ImportantDate> = emptyMap(),
    val people: Map<String, Person> = emptyMap(),
    val defaults: ReminderDefaults = ReminderDefaults(emptySet(), false),
    val tags: List<Tag> = emptyList()
)

enum class UpcomingFilter(val label: String) { BIRTHDAYS("Birthdays"), ANNIVERSARIES("Anniversaries"), OTHER("Other") }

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
    val dateSources = settings.dateSources

    private val reminders = combine(settings.reminderOffsets, settings.rememberDeceased, settings.dateReminders) { o, r, on ->
        Triple(o, r, on)
    }

    val state = combine(people.people(), people.dates(), reminders, groups.all()) { all, dates, (defaults, remember, on), tags ->
        // 366 so a 29 February a year away still shows.
        UpcomingState(
            upcoming(yearlyDates(all, dates, defaults, remember), LocalDate.now(), 366),
            on,
            dates.associateBy { it.id },
            all.associateBy { it.id },
            ReminderDefaults(defaults, remember),
            tags.sortedBy { it.name.lowercase() }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UpcomingState())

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
    onMatchDates: () -> Unit,
    viewModel: UpcomingViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sources by viewModel.dateSources.collectAsStateWithLifecycle()
    var picked by remember { mutableStateOf<Set<String>?>(null) }
    var action by remember { mutableStateOf<UpcomingAction?>(null) }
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
        onMatchDates = onMatchDates.takeIf { sources.isNotEmpty() }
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

/**
 * The dates in the next year. [picked] is the keys picked in select mode, null outside it; [onPicked] changes them and
 * [onAction] acts on them.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun UpcomingContent(
    state: UpcomingState,
    onBack: () -> Unit,
    onOpenPerson: (String) -> Unit,
    today: LocalDate = LocalDate.now(),
    picked: Set<String>? = null,
    onPicked: (Set<String>?) -> Unit = {},
    onMatchDates: (() -> Unit)? = null,
    onAction: (UpcomingAction) -> Unit = {}
) {
    // None picked shows every date.
    var filters by rememberSaveable { mutableStateOf(emptySet<UpcomingFilter>()) }
    val shown = state.items.filter { u -> filters.isEmpty() || filters.any(u::matches) }
    fun toggle(key: String) {
        val p = picked.orEmpty()
        onPicked(if (key in p) p - key else p + key)
    }
    BackHandler(picked != null) { onPicked(null) }
    Scaffold(
        topBar = {
            Column {
                if (picked != null) {
                    val people = state.items.filter { it.key in picked }.flatMap { it.personIds }.distinct().size
                    val dates = if (picked.size == 1) "1 date" else "${picked.size} dates"
                    val title = if (picked.isEmpty()) "Select dates" else "$dates · ${if (people == 1) "1 person" else "$people people"}"
                    val all = shown.isNotEmpty() && shown.all { it.key in picked }
                    SelectTopBar(all, title, {
                        onPicked(if (all) picked - shown.map { it.key }.toSet() else picked + shown.map { it.key })
                    }) {
                        onPicked(null)
                    }
                } else {
                    TopAppBar(
                        title = { Text("Upcoming") },
                        navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                        actions = { onMatchDates?.let { IconButton(it) { Icon(CalendarIcon, "Dates to match") } } },
                        colors = pageTopAppBarColors()
                    )
                }
                BarEdge()
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = if (picked != null) 104.dp else 24.dp)) {
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(UpcomingFilter.entries) { f ->
                            val on = f in filters
                            FilterChip(
                                on,
                                { filters = if (on) filters - f else filters + f },
                                { Text(f.label) },
                                leadingIcon = if (on) ({ Icon(Icons.Default.Check, null, Modifier.size(18.dp)) }) else null,
                                shape = CircleShape
                            )
                        }
                    }
                }
                if (shown.isEmpty()) {
                    item {
                        Text(
                            if (state.items.isEmpty()) {
                                "Add birthdays and anniversaries on someone's profile."
                            } else {
                                "Nothing in the next year."
                            },
                            Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                shown.groupBy { it.date.withDayOfMonth(1) }.forEach { (month, rows) ->
                    item(key = month.toString()) {
                        val name = month.month.getDisplayName(TextStyle.FULL, LocalConfiguration.current.locales[0]).uppercase()
                        Text(
                            if (month.year == today.year) name else "$name ${month.year}",
                            Modifier.padding(start = 20.dp, top = 16.dp, bottom = 4.dp),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    items(rows, key = { it.key }) { u ->
                        val faded = MaterialTheme.colorScheme.onSurfaceVariant
                        val on = picked?.contains(u.key) == true
                        ListItem(
                            headlineContent = { Text(u.title, color = if (u.remembering) faded else Color.Unspecified) },
                            supportingContent = { Text("${u.kind}, ${whenLabel(u.date, today)}") },
                            leadingContent = { if (on) Pick(true, 40.dp) else DateTile(u.date) },
                            trailingContent = if (state.remindersOn && u.offsets.isEmpty()) {
                                { Icon(BellOffIcon, "No reminder", tint = faded) }
                            } else {
                                null
                            },
                            colors = ListItemDefaults.colors(
                                containerColor = if (on) MaterialTheme.colorScheme.surfaceContainerHighest else Color.Transparent
                            ),
                            modifier = Modifier.combinedClickable(onLongClick = { toggle(u.key) }) {
                                if (picked != null) toggle(u.key) else onOpenPerson(u.personIds.first())
                            }
                        )
                    }
                }
            }
            if (picked != null) {
                val any = picked.isNotEmpty()
                FloatingBar(Modifier.align(Alignment.BottomCenter)) {
                    BarIcon(painterResource(R.drawable.ic_nav_groups), "Add to group", { onAction(UpcomingAction.GROUP) }, enabled = any)
                    BarIcon(rememberVectorPainter(Icons.Default.Notifications), "Reminder", {
                        onAction(UpcomingAction.REMINDER)
                    }, enabled = any)
                    BarIcon(rememberVectorPainter(StarIcon), "Favourite", { onAction(UpcomingAction.FAVOURITE) }, enabled = any)
                }
            }
        }
    }
}
