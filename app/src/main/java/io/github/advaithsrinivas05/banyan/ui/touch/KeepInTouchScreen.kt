package io.github.advaithsrinivas05.banyan.ui.touch

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.advaithsrinivas05.banyan.R
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.PersonTag
import io.github.advaithsrinivas05.banyan.data.db.Tag
import io.github.advaithsrinivas05.banyan.data.repo.GroupRepository
import io.github.advaithsrinivas05.banyan.data.repo.KeepInTouch
import io.github.advaithsrinivas05.banyan.data.repo.KeepInTouchRepository
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.domain.DAY_MS
import io.github.advaithsrinivas05.banyan.domain.Due
import io.github.advaithsrinivas05.banyan.domain.SNOOZE_FOREVER
import io.github.advaithsrinivas05.banyan.domain.ago
import io.github.advaithsrinivas05.banyan.domain.everyLabel
import io.github.advaithsrinivas05.banyan.domain.since
import io.github.advaithsrinivas05.banyan.ui.common.AccentSwitch
import io.github.advaithsrinivas05.banyan.ui.common.Avatar
import io.github.advaithsrinivas05.banyan.ui.common.BannerOverhang
import io.github.advaithsrinivas05.banyan.ui.common.BarIcon
import io.github.advaithsrinivas05.banyan.ui.common.BellIcon
import io.github.advaithsrinivas05.banyan.ui.common.BellOffIcon
import io.github.advaithsrinivas05.banyan.ui.common.FloatingBar
import io.github.advaithsrinivas05.banyan.ui.common.Leaves
import io.github.advaithsrinivas05.banyan.ui.common.PeopleSearchField
import io.github.advaithsrinivas05.banyan.ui.common.dial
import io.github.advaithsrinivas05.banyan.ui.common.displayName
import io.github.advaithsrinivas05.banyan.ui.common.message
import io.github.advaithsrinivas05.banyan.ui.common.peopleCount
import io.github.advaithsrinivas05.banyan.ui.common.shortName
import io.github.advaithsrinivas05.banyan.ui.common.strokeIcon
import io.github.advaithsrinivas05.banyan.ui.groups.AddToGroupSheet
import io.github.advaithsrinivas05.banyan.ui.groups.groupOrder
import io.github.advaithsrinivas05.banyan.ui.groups.keepLabel
import io.github.advaithsrinivas05.banyan.ui.groups.matches
import io.github.advaithsrinivas05.banyan.ui.home.BannerBar
import io.github.advaithsrinivas05.banyan.ui.home.BannerBarHeight
import io.github.advaithsrinivas05.banyan.ui.home.BarTitle
import io.github.advaithsrinivas05.banyan.ui.home.DayBlock
import io.github.advaithsrinivas05.banyan.ui.home.OpeningRow
import io.github.advaithsrinivas05.banyan.ui.home.whenLabel
import io.github.advaithsrinivas05.banyan.ui.people.AllCircle
import io.github.advaithsrinivas05.banyan.ui.people.Pick
import io.github.advaithsrinivas05.banyan.ui.people.cardSlice
import io.github.advaithsrinivas05.banyan.ui.person.open
import io.github.advaithsrinivas05.banyan.ui.settings.ContactIcon
import io.github.advaithsrinivas05.banyan.ui.settings.CountBadge
import io.github.advaithsrinivas05.banyan.ui.settings.TextIcon
import io.github.advaithsrinivas05.banyan.ui.theme.LocalBrand
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import io.github.advaithsrinivas05.banyan.ui.theme.accentButtonColors
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * A group or sub-group, how many [people] are in it or its sub-groups, and how often to keep in touch with them, null
 * when off. [parent] is the name of a sub-group's group.
 */
data class KeepGroup(val tag: Tag, val people: Int, val days: Int?, val parent: String? = null)

/** Every group, with the sub-groups that have a setting of their own; the others are left to their group's page. */
fun keepGroups(k: KeepInTouch, links: List<PersonTag>): List<KeepGroup> {
    val known = links.filter { it.personId in k.people }
    return groupOrder(k.tags.values.toList(), known).filter { it.parentTagId == null || it.id in k.tagRules }.map { t ->
        val members = known.filter { it.tagId == t.id || k.tags[it.tagId]?.parentTagId == t.id }.distinctBy { it.personId }
        KeepGroup(t, members.size, k.tagRules[t.id]?.intervalDays, t.parentTagId?.let { k.tags[it]?.name })
    }
}

/** How things stood at [now]: [schedule] is everyone with a reminder, by when they're due. */
data class KeepState(val keep: KeepInTouch, val groups: List<KeepGroup>, val now: Long = System.currentTimeMillis()) {
    val schedule = keep.schedule(now)
    val anyOn = keep.intervals.isNotEmpty() || keep.tagRules.isNotEmpty()

    private val byName = keep.people.values.filter { !it.isMe && !it.isDeceased }.sortedBy { it.displayName.lowercase() }

    /** Whoever has a reminder or would without being turned off, or everyone [q] finds. */
    fun people(q: String) = if (q.isEmpty()) {
        byName.filter { it.id in keep.intervals || it.id in keep.fromGroups || keep.personRules[it.id]?.intervalDays != null }
    } else {
        byName.filter { matches(it, q) }
    }
}

@HiltViewModel
class KeepInTouchViewModel
@Inject
constructor(
    private val repo: KeepInTouchRepository,
    private val people: PersonRepository,
    private val groups: GroupRepository
) : ViewModel() {
    val state = combine(repo.state, people.personTags()) { k, links -> KeepState(k, keepGroups(k, links)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** [id]'s main number, for the Call and Message buttons. */
    fun number(id: String) = people.details(id).map { it?.phones?.firstOrNull()?.number }

    fun snooze(ids: Collection<String>, until: Long?) {
        viewModelScope.launch { ids.forEach { repo.snooze(it, until) } }
    }

    fun setPerson(id: String, often: Often) {
        viewModelScope.launch { repo.set(id, often) }
    }

    /** Stops reminders for [ids]; [onDone] gets an undo. */
    fun turnOff(ids: Collection<String>, onDone: (undo: () -> Unit) -> Unit) {
        viewModelScope.launch {
            val old = ids.associateWith { repo.turnOff(it) }
            onDone { viewModelScope.launch { old.forEach { (id, rule) -> repo.restore(id, rule) } } }
        }
    }

    /** Sets how often for a group, or turns it off with null; [onOff] gets an undo for that. */
    fun setGroup(id: String, days: Int?, onOff: (undo: () -> Unit) -> Unit) {
        viewModelScope.launch {
            val old = repo.setGroup(id, days)
            if (days == null && old != null) onOff { viewModelScope.launch { repo.restoreGroup(old) } }
        }
    }

    fun addTo(ids: Collection<String>, tagIds: Set<String>) {
        viewModelScope.launch { tagIds.forEach { groups.addMembers(it, ids) } }
    }

    fun createGroup(tag: Tag) {
        viewModelScope.launch { groups.save(tag) }
    }
}

/** "6 days late", or "Due today". */
fun lateLabel(d: Due, now: Long) = when (val late = since(d.dueAt, now)) {
    "today" -> "Due today"
    "yesterday" -> "1 day late"
    else -> "$late late"
}

private val SnoozeIcon = strokeIcon("Snooze", "M21 12a9 9 0 1 1-18 0a9 9 0 0 1 18 0M12 7v5l3 2")

private fun snoozeChoices(now: Long) = listOf(
    "For a week" to now + 7 * DAY_MS,
    "For a month" to now + 30 * DAY_MS,
    "Until I turn it back on" to SNOOZE_FOREVER
)

private fun Long.toDate() = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate()

enum class KeepTab(val label: String) { CATCH_UP("Catch up"), REMINDERS("Reminders") }

/** What a tap on [KeepInTouchContent] asks for. */
sealed interface KeepAction {
    data class Call(val number: String) : KeepAction

    data class Message(val number: String) : KeepAction

    data class Log(val ids: List<String>) : KeepAction

    data class Snooze(val ids: Set<String>) : KeepAction

    data class EndSnooze(val id: String) : KeepAction

    data class AddToGroup(val ids: Set<String>) : KeepAction

    data class Stop(val ids: Set<String>) : KeepAction

    data class Resume(val id: String) : KeepAction

    data class Often(val person: Person) : KeepAction

    data class GroupOften(val group: KeepGroup) : KeepAction

    data class StopGroup(val group: KeepGroup) : KeepAction

    data class Open(val id: String) : KeepAction
}

/** Who it's time to catch up with and who is next, and on a second tab, who has a reminder and how often. */
@Composable
fun KeepInTouchScreen(onBack: () -> Unit, onOpenPerson: (String) -> Unit, viewModel: KeepInTouchViewModel = hiltViewModel()) {
    val s = viewModel.state.collectAsStateWithLifecycle().value ?: return
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val logging = remember { Logging() }
    // Null outside select mode, which stays on with nobody picked until it's cancelled.
    var picked by remember { mutableStateOf<Set<String>?>(null) }
    var sheet by remember { mutableStateOf<KeepAction?>(null) }
    fun undoable(text: String, undo: () -> Unit) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            if (snackbar.showSnackbar(text, "Undo", withDismissAction = true) == SnackbarResult.ActionPerformed) undo()
        }
    }
    fun nameOf(ids: Set<String>) = ids.singleOrNull()?.let { s.keep.people[it]?.displayName } ?: peopleCount(ids.size)
    fun stop(ids: Set<String>) {
        viewModel.turnOff(ids) { undoable("No more reminders for ${nameOf(ids)}.", it) }
    }
    fun setGroup(g: KeepGroup, days: Int?) {
        viewModel.setGroup(g.tag.id, days) { undoable("Reminders for ${g.tag.name} are off.", it) }
    }
    BackHandler(picked != null) { picked = null }
    Box(Modifier.fillMaxSize()) {
        KeepInTouchContent(
            s,
            onBack,
            picked,
            { picked = it },
            number = { id -> remember(id) { viewModel.number(id) }.collectAsStateWithLifecycle(null).value }
        ) { a ->
            when (a) {
                is KeepAction.Call -> context.open(dial(a.number))
                is KeepAction.Message -> context.open(message(a.number))
                is KeepAction.Log -> logging.log(a.ids)
                is KeepAction.EndSnooze -> viewModel.snooze(listOf(a.id), null)
                is KeepAction.Stop -> {
                    picked = null
                    stop(a.ids)
                }
                is KeepAction.Resume -> {
                    val own = s.keep.personRules[a.id]?.intervalDays
                    val person = s.keep.people[a.id]
                    when {
                        own != null -> viewModel.setPerson(a.id, Often.Every(own))
                        a.id in s.keep.fromGroups -> viewModel.setPerson(a.id, Often.Follow)
                        // Nothing to go back to, so ask.
                        person != null -> sheet = KeepAction.Often(person)
                    }
                }
                is KeepAction.StopGroup -> setGroup(a.group, null)
                is KeepAction.Open -> onOpenPerson(a.id)
                is KeepAction.Snooze, is KeepAction.AddToGroup, is KeepAction.Often, is KeepAction.GroupOften -> sheet = a
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().imePadding())
    }
    LogFlow(logging, snackbar, onClose = { picked = null })
    val close = { sheet = null }
    when (val a = sheet) {
        is KeepAction.Snooze -> SnoozeSheet(nameOf(a.ids), close) {
            viewModel.snooze(a.ids, it)
            sheet = null
            picked = null
        }
        is KeepAction.AddToGroup ->
            AddToGroupSheet(a.ids.size, s.keep.tags.values.sortedBy { it.name.lowercase() }, viewModel::createGroup, close) {
                viewModel.addTo(a.ids, it)
                sheet = null
                picked = null
            }
        is KeepAction.Often -> PersonIntervalSheet(
            a.person,
            s.keep,
            { if (it == Often.Off) stop(setOf(a.person.id)) else viewModel.setPerson(a.person.id, it) },
            detail = with(s.schedule) { due + next + snoozed }.firstOrNull { it.personId == a.person.id }?.let { d ->
                val last = d.last?.let { "Last talked ${dayLabel(it)}" } ?: "Nothing logged yet"
                last + if (d.dueAt > s.now) ", next by ${dayLabel(d.dueAt)}" else ", " + lateLabel(d, s.now).lowercase()
            },
            onDismiss = close
        )
        is KeepAction.GroupOften -> IntervalSheet(
            "Keep in touch with ${a.group.tag.name}",
            a.group.days?.let { Often.Every(it) } ?: Often.Off,
            followLabel = null,
            offLabel = "Off",
            onPick = { setGroup(a.group, (it as? Often.Every)?.days) },
            onDismiss = close
        )
        else -> Unit
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SnoozeSheet(who: String, onDismiss: () -> Unit, onPick: (until: Long) -> Unit) = ModalBottomSheet(onDismiss) {
    Column(Modifier.navigationBarsPadding().padding(bottom = 16.dp)) {
        Text(
            "Snooze $who",
            Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        snoozeChoices(System.currentTimeMillis()).forEach { (label, until) ->
            ListItem(
                headlineContent = { Text(label) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.clickable { onPick(until) }
            )
        }
    }
}

/** How many of those next up show before "See all". */
private const val NEXT = 5

/** The page without its sheets. It opens on Reminders while nobody has one. [picked] is null outside select mode. */
@Composable
fun KeepInTouchContent(
    s: KeepState,
    onBack: () -> Unit,
    picked: Set<String>? = null,
    onPicked: (Set<String>?) -> Unit = {},
    number: @Composable (String) -> String? = { null },
    onAction: (KeepAction) -> Unit = {}
) {
    var tab by rememberSaveable { mutableStateOf(if (s.anyOn) KeepTab.CATCH_UP else KeepTab.REMINDERS) }
    var query by rememberSaveable { mutableStateOf("") }
    var all by rememberSaveable { mutableStateOf(false) }
    // The person whose row is open.
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    // Groups that are on come first, as they were on opening, so a row doesn't jump away as it's switched.
    val first = remember { s.groups.filter { it.days != null }.map { it.tag.id }.toSet() }
    val next = if (all) s.schedule.next else s.schedule.next.take(NEXT)
    val under = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // One list each, so a tab is where it was left.
    val lists = KeepTab.entries.associateWith { rememberLazyListState() }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        BannerBar {
            if (picked != null) {
                val ids = (s.schedule.due + next + s.schedule.snoozed).map { it.personId }.toSet()
                val every = ids.isNotEmpty() && picked.containsAll(ids)
                AllCircle(every, "All", { onPicked(if (every) emptySet() else ids) })
                BarTitle(if (picked.isEmpty()) "Select people" else "${picked.size} selected")
                TextButton({ onPicked(null) }, colors = ButtonDefaults.textButtonColors(contentColor = LocalContentColor.current)) {
                    Text("Cancel")
                }
            } else {
                IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                BarTitle("Keep in touch")
            }
        }
        Tabs(tab, s.schedule.due.size) {
            onPicked(null)
            tab = it
        }
        Box(Modifier.fillMaxSize().imePadding()) {
            LazyColumn(
                Modifier.fillMaxSize(),
                lists.getValue(tab),
                PaddingValues(top = 12.dp, bottom = under + if (picked != null) 104.dp else 24.dp)
            ) {
                when (tab) {
                    KeepTab.CATCH_UP -> catchUp(s, next, picked, onPicked, open, { open = it }, number, onAction, { all = true }) {
                        tab = KeepTab.REMINDERS
                    }
                    KeepTab.REMINDERS -> reminders(s, first, query, { query = it }, onAction)
                }
            }
            if (picked != null) {
                val any = picked.isNotEmpty()
                FloatingBar(Modifier.align(Alignment.BottomCenter)) {
                    BarIcon(rememberVectorPainter(LogIcon), "Log", { onAction(KeepAction.Log(picked.toList())) }, enabled = any)
                    BarIcon(rememberVectorPainter(SnoozeIcon), "Snooze", { onAction(KeepAction.Snooze(picked)) }, enabled = any)
                    BarIcon(
                        painterResource(R.drawable.ic_nav_groups),
                        "Add to group",
                        { onAction(KeepAction.AddToGroup(picked)) },
                        enabled = any
                    )
                    BarIcon(
                        rememberVectorPainter(BellOffIcon),
                        "Stop reminders",
                        { onAction(KeepAction.Stop(picked)) },
                        enabled = any,
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

/** The two tabs in a pill over the banner's edge, with how many are [due] on the first. */
@Composable
private fun Tabs(on: KeepTab, due: Int, onPick: (KeepTab) -> Unit) {
    val brand = LocalBrand.current
    val scheme = MaterialTheme.colorScheme
    val above = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + BannerBarHeight
    Box {
        Box(Modifier.matchParentSize().padding(bottom = BannerOverhang).background(brand.container)) {
            Leaves(brand, Modifier.fillMaxSize().alpha(0.35f), above)
        }
        Surface(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            shape = CircleShape,
            color = scheme.surfaceContainerLow,
            border = LocalContrast.current.cardBorder ?: BorderStroke(1.dp, scheme.outlineVariant),
            shadowElevation = 3.dp
        ) {
            Row(Modifier.padding(4.dp).selectableGroup(), Arrangement.spacedBy(4.dp)) {
                KeepTab.entries.forEach { t ->
                    val sel = t == on
                    Row(
                        Modifier.weight(1f).clip(CircleShape).background(if (sel) scheme.secondaryContainer else Color.Transparent)
                            .selectable(sel, role = Role.Tab) { onPick(t) }
                            .heightIn(min = 48.dp).padding(horizontal = 8.dp),
                        Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        Alignment.CenterVertically
                    ) {
                        Text(
                            t.label,
                            Modifier.weight(1f, fill = false),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (sel) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (t == KeepTab.CATCH_UP && due > 0) CountBadge(due)
                    }
                }
            }
        }
    }
}

private fun LazyListScope.catchUp(
    s: KeepState,
    next: List<Due>,
    picked: Set<String>?,
    onPicked: (Set<String>?) -> Unit,
    open: String?,
    onOpen: (String?) -> Unit,
    number: @Composable (String) -> String?,
    onAction: (KeepAction) -> Unit,
    onSeeAll: () -> Unit,
    onReminders: () -> Unit
) {
    val (due, later, snoozed) = s.schedule
    val today = s.now.toDate()

    @Composable
    fun PersonRow(
        d: Due,
        modifier: Modifier,
        actions: @Composable RowScope.(Person) -> Unit,
        content: @Composable RowScope.(Person, ticked: Boolean, opened: Boolean, muted: Color) -> Unit
    ) {
        val p = s.keep.people[d.personId] ?: return
        fun toggle() = picked.orEmpty().let { onPicked(if (p.id in it) it - p.id else it + p.id) }
        val ticked = picked?.contains(p.id) == true
        val opened = open == p.id && picked == null
        OpeningRow(
            opened,
            ticked,
            onLongClick = ::toggle,
            onClick = { if (picked != null) toggle() else onOpen(p.id.takeIf { it != open }) },
            modifier,
            actions = {
                Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, bottom = 6.dp)) { actions(p) }
            }
        ) {
            content(p, ticked, opened, if (opened || ticked) LocalContentColor.current else MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    if (due.isEmpty()) {
        item(key = "none due") {
            when {
                later.isNotEmpty() -> {
                    val who = s.keep.people[later.first().personId]?.shortName.orEmpty()
                    Note(Icons.Default.Check, "All caught up", "$who is next, ${whenLabel(later.first().dueAt.toDate(), today)}.")
                }
                snoozed.isNotEmpty() -> Note(SnoozeIcon, "All caught up", "Everyone else is snoozed.")
                else -> Note(BellIcon, "No reminders yet", "Pick who to keep in touch with, and they show here.") {
                    Button(onReminders, Modifier.padding(top = 12.dp), colors = accentButtonColors()) { Text("Choose people") }
                }
            }
        }
    } else {
        item(key = "due") { Heading("Due a call") }
        card(due, { it.personId }) { d, modifier ->
            val n = number(d.personId)
            PersonRow(d, modifier, {
                if (n != null) Act(TextIcon, "Message") { onAction(KeepAction.Message(n)) }
                Act(SnoozeIcon, "Snooze") { onAction(KeepAction.Snooze(setOf(it.id))) }
                Act(BellIcon, "How often") { onAction(KeepAction.Often(it)) }
                Act(ContactIcon, "Profile") { onAction(KeepAction.Open(it.id)) }
            }) { p, ticked, _, muted ->
                Face(p, ticked)
                Lines(p.displayName, d.last?.let { "Talked ${ago(it, s.now)}" } ?: "Nothing logged yet", lateLabel(d, s.now), muted)
                if (picked == null) {
                    val fill = LocalContrast.current
                    if (n != null) {
                        FilledIconButton(
                            { onAction(KeepAction.Call(n)) },
                            colors = IconButtonDefaults.filledIconButtonColors(fill.accentFill, fill.onAccentFill)
                        ) { Icon(Icons.Default.Call, "Call ${p.shortName}", Modifier.size(20.dp)) }
                    }
                    OutlinedIconButton(
                        { onAction(KeepAction.Log(listOf(p.id))) },
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Icon(LogIcon, "Log a catch-up with ${p.shortName}", Modifier.size(20.dp), tint = LocalContentColor.current)
                    }
                }
            }
        }
    }
    if (later.isNotEmpty()) {
        item(key = "next") {
            Heading("Next up") {
                if (next.size < later.size) TextButton(onSeeAll) { Text("See all ${later.size}", fontWeight = FontWeight.SemiBold) }
            }
        }
        card(next, { it.personId }) { d, modifier ->
            val n = number(d.personId)
            PersonRow(d, modifier, {
                if (n != null) Act(Icons.Default.Call, "Call") { onAction(KeepAction.Call(n)) }
                Act(LogIcon, "Log") { onAction(KeepAction.Log(listOf(it.id))) }
                Act(BellIcon, "How often") { onAction(KeepAction.Often(it)) }
                Act(ContactIcon, "Profile") { onAction(KeepAction.Open(it.id)) }
            }) { p, ticked, opened, muted ->
                val day = d.dueAt.toDate()
                if (ticked) Box(Modifier.size(44.dp, 46.dp), Alignment.Center) { Pick(true, 36.dp) } else DayBlock(day, opened)
                Lines(
                    p.displayName,
                    "${whenLabel(day, today).replaceFirstChar(Char::uppercase)}, ${everyLabel(d.interval.days)}",
                    null,
                    muted
                )
                Avatar(p, 36.dp)
            }
        }
    }
    if (snoozed.isNotEmpty()) {
        item(key = "snoozed") { Heading("Snoozed") }
        card(snoozed, { it.personId }) { d, modifier ->
            PersonRow(d, modifier, {
                Act(LogIcon, "Log") { onAction(KeepAction.Log(listOf(it.id))) }
                Act(BellIcon, "How often") { onAction(KeepAction.Often(it)) }
                Act(ContactIcon, "Profile") { onAction(KeepAction.Open(it.id)) }
            }) { p, ticked, _, muted ->
                Face(p, ticked)
                Lines(p.displayName, snoozeLabel(s.keep.personRules[p.id]?.snoozedUntil ?: SNOOZE_FOREVER), null, muted)
                if (picked == null) {
                    TextButton(
                        { onAction(KeepAction.EndSnooze(p.id)) },
                        colors = ButtonDefaults.textButtonColors(contentColor = LocalContentColor.current)
                    ) { Text("Turn on", fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }
}

private fun LazyListScope.reminders(
    s: KeepState,
    first: Set<String>,
    query: String,
    onQuery: (String) -> Unit,
    onAction: (KeepAction) -> Unit
) {
    val q = query.trim()
    val groups = s.groups.filter { q.isEmpty() || it.tag.name.contains(q, ignoreCase = true) }.sortedByDescending { it.tag.id in first }
    val people = s.people(q)
    val count = @Composable { text: String ->
        Text(
            text,
            Modifier.padding(end = 4.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    if (!s.anyOn && q.isEmpty()) {
        item(key = "start") {
            Note(
                null,
                "Switch on a group to start",
                "Pick how often to catch up with its people. Banyan tells you when someone is due a call."
            )
        }
    }
    item(key = "search") {
        PeopleSearchField(
            query,
            onQuery,
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
            placeholder = "Search people and groups",
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
            )
        )
    }
    if (groups.isNotEmpty()) {
        item(key = "groups") {
            Heading("Groups") {
                if (q.isEmpty()) count(s.groups.count { it.days != null }.let { if (it == 0) "None on" else "$it of ${s.groups.size} on" })
            }
        }
        card(groups, { "g" + it.tag.id }) { g, modifier ->
            SwitchRow(
                g.tag.name,
                listOfNotNull(keepLabel(g.days), peopleCount(g.people), g.parent?.let { "in $it" }).joinToString(", "),
                g.days != null,
                onClick = { onAction(KeepAction.GroupOften(g)) },
                onSwitch = { onAction(if (it) KeepAction.GroupOften(g) else KeepAction.StopGroup(g)) },
                modifier
            ) { Box(Modifier.size(40.dp).clip(RoundedCornerShape(11.dp)).background(Color(g.tag.color))) }
        }
    }
    if (people.isNotEmpty()) {
        item(key = "people") { Heading("People") { if (q.isEmpty()) count("${s.keep.intervals.size} on") } }
        card(people, { "p" + it.id }) { p, modifier ->
            val interval = s.keep.intervals[p.id]
            val rule = s.keep.personRules[p.id]
            val from = s.keep.tags[(interval ?: s.keep.fromGroups[p.id])?.group]?.name
            SwitchRow(
                p.displayName,
                when {
                    interval == null -> "Off" + from?.let { ", in $it" }.orEmpty()
                    (rule?.snoozedUntil ?: 0) > s.now ->
                        keepLabel(interval.days) + ", " + snoozeLabel(rule?.snoozedUntil ?: SNOOZE_FOREVER).lowercase(Locale.ROOT)
                    else -> keepLabel(interval.days) + ", " + (from ?: "set for ${p.shortName}")
                },
                interval != null,
                onClick = { onAction(KeepAction.Often(p)) },
                onSwitch = { onAction(if (it) KeepAction.Resume(p.id) else KeepAction.Stop(setOf(p.id))) },
                modifier
            ) { Avatar(p, 40.dp) }
        }
    }
    if (q.isNotEmpty() && groups.isEmpty() && people.isEmpty()) {
        item(key = "nothing") {
            Text(
                "Nobody and no group called \"$q\".",
                Modifier.fillMaxWidth().padding(24.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** [rows] as one card, with a line between them. */
private fun <T> LazyListScope.card(rows: List<T>, key: (T) -> String, row: @Composable (T, Modifier) -> Unit) =
    itemsIndexed(rows, key = { _, r -> key(r) }) { i, r ->
        val first = i == 0
        val last = i == rows.lastIndex
        Column(
            Modifier.padding(start = 16.dp, end = 16.dp, bottom = if (last) 12.dp else 0.dp)
                .cardSlice(first, last, MaterialTheme.colorScheme.surfaceContainerLow, 18.dp)
        ) {
            if (!first) HorizontalDivider(Modifier.padding(start = 68.dp, end = 12.dp))
            row(r, Modifier.padding(start = 3.dp, end = 3.dp, top = if (first) 3.dp else 0.dp, bottom = if (last) 3.dp else 0.dp))
        }
    }

@Composable
private fun Heading(title: String, end: @Composable () -> Unit = {}) = Row(
    Modifier.fillMaxWidth().heightIn(min = 40.dp).padding(start = 20.dp, end = 16.dp),
    verticalAlignment = Alignment.CenterVertically
) {
    Text(
        title,
        Modifier.weight(1f).semantics { heading() },
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold
    )
    end()
}

/** A tinted card that says how things stand when there's no list to show it. */
@Composable
private fun Note(icon: ImageVector?, title: String, text: String, extra: @Composable () -> Unit = {}) = Surface(
    Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.tertiaryContainer,
    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
) {
    Row(Modifier.padding(16.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        icon?.let { Icon(it, null, Modifier.size(28.dp)) }
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(text, style = MaterialTheme.typography.bodyMedium)
            extra()
        }
    }
}

@Composable
private fun Face(p: Person, ticked: Boolean) = if (ticked) Pick(true, 44.dp) else Avatar(p, 44.dp)

@Composable
private fun RowScope.Lines(name: String, line: String, second: String?, muted: Color) = Column(Modifier.weight(1f)) {
    Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    Text(line, style = MaterialTheme.typography.bodySmall, color = muted)
    second?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = muted) }
}

/** One of an open row's buttons: an icon over its [label], sharing the width with the others. */
@Composable
private fun RowScope.Act(icon: ImageVector, label: String, onClick: () -> Unit) = Column(
    Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onClick)
        .heightIn(min = 56.dp).padding(horizontal = 2.dp, vertical = 6.dp),
    Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    Alignment.CenterHorizontally
) {
    Icon(icon, null, Modifier.size(22.dp))
    Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
}

@Composable
private fun SwitchRow(
    name: String,
    line: String,
    on: Boolean,
    onClick: () -> Unit,
    onSwitch: (Boolean) -> Unit,
    modifier: Modifier,
    lead: @Composable () -> Unit
) = Row(
    modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).clickable(onClickLabel = "Change how often", onClick = onClick)
        .heightIn(min = 60.dp).padding(horizontal = 9.dp, vertical = 6.dp),
    Arrangement.spacedBy(12.dp),
    Alignment.CenterVertically
) {
    lead()
    Lines(name, line, null, MaterialTheme.colorScheme.onSurfaceVariant)
    AccentSwitch(on, onSwitch, Modifier.semantics { contentDescription = "Reminders for $name" })
}
