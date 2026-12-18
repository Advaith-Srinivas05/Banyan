package io.github.advaithsrinivas05.banyan.ui.touch

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.advaithsrinivas05.banyan.R
import io.github.advaithsrinivas05.banyan.data.db.NudgeRule
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.Tag
import io.github.advaithsrinivas05.banyan.data.repo.GroupRepository
import io.github.advaithsrinivas05.banyan.data.repo.KeepInTouchRepository
import io.github.advaithsrinivas05.banyan.domain.DAY_MS
import io.github.advaithsrinivas05.banyan.domain.Due
import io.github.advaithsrinivas05.banyan.domain.SNOOZE_FOREVER
import io.github.advaithsrinivas05.banyan.domain.everyLabel
import io.github.advaithsrinivas05.banyan.domain.since
import io.github.advaithsrinivas05.banyan.ui.common.Avatar
import io.github.advaithsrinivas05.banyan.ui.common.BarIcon
import io.github.advaithsrinivas05.banyan.ui.common.BellOffIcon
import io.github.advaithsrinivas05.banyan.ui.common.FloatingBar
import io.github.advaithsrinivas05.banyan.ui.common.displayName
import io.github.advaithsrinivas05.banyan.ui.common.strokeIcon
import io.github.advaithsrinivas05.banyan.ui.groups.AddToGroupSheet
import io.github.advaithsrinivas05.banyan.ui.people.Pick
import io.github.advaithsrinivas05.banyan.ui.people.SelectTopBar
import io.github.advaithsrinivas05.banyan.ui.theme.BarEdge
import io.github.advaithsrinivas05.banyan.ui.theme.pageTopAppBarColors
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class OverdueRow(val person: Person, val due: Due, val snoozedUntil: Long?)

/** Everyone it's time to catch up with, whether any keep-in-touch setting exists at all, and the groups to add to. */
data class OverdueList(val rows: List<OverdueRow>, val anySet: Boolean, val tags: List<Tag> = emptyList())

@HiltViewModel
class OverdueViewModel
@Inject
constructor(private val repo: KeepInTouchRepository, private val groups: GroupRepository) : ViewModel() {
    val state = combine(repo.state, groups.all()) { k, tags ->
        val now = System.currentTimeMillis()
        OverdueList(
            k.overdue(now).mapNotNull { d -> k.people[d.personId]?.let { OverdueRow(it, d, k.personRules[d.personId]?.snoozedUntil) } },
            k.anySet,
            tags.sortedBy { it.name.lowercase() }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun snooze(ids: Collection<String>, until: Long?) {
        viewModelScope.launch { ids.forEach { repo.snooze(it, until) } }
    }

    /** Takes [ids] off the list; [onDone] gets an undo. */
    fun turnOff(ids: Collection<String>, onDone: (undo: () -> Unit) -> Unit) {
        viewModelScope.launch {
            val old = mutableMapOf<String, NudgeRule?>()
            ids.forEach { old[it] = repo.turnOff(it) }
            onDone { viewModelScope.launch { old.forEach { (id, rule) -> repo.restore(id, rule) } } }
        }
    }

    fun addTo(ids: Collection<String>, tagIds: Set<String>) {
        viewModelScope.launch { tagIds.forEach { groups.addMembers(it, ids) } }
    }

    fun createGroup(tag: Tag) {
        viewModelScope.launch { groups.save(tag) }
    }
}

/** "41 days · every 2 weeks", or "Never logged · every 2 weeks". */
fun overdueLabel(d: Due, now: Long = System.currentTimeMillis()) =
    (d.last?.let { since(it, now) } ?: "Never logged") + " · " + everyLabel(d.interval.days)

private val SnoozeIcon = strokeIcon("Snooze", "M21 12a9 9 0 1 1-18 0a9 9 0 0 1 18 0M12 7v5l3 2")

private enum class OverdueAction { LOG, SNOOZE, GROUP }

private fun snoozeChoices(now: Long) = listOf(
    "Snooze for a week" to now + 7 * DAY_MS,
    "Snooze for a month" to now + 30 * DAY_MS,
    "Snooze until I turn it back on" to SNOOZE_FOREVER
)

/**
 * Everyone it's time to catch up with. Snoozed people stay listed, last; stopping reminders takes someone off. Long
 * press picks several to log, snooze, add to a group or stop together.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun OverdueScreen(onBack: () -> Unit, onOpenPerson: (String) -> Unit, viewModel: OverdueViewModel = hiltViewModel()) {
    val s = viewModel.state.collectAsStateWithLifecycle().value
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var logging by remember { mutableStateOf<Person?>(null) }
    // Null outside select mode, which stays on with nobody picked until it's cancelled.
    var picked by remember { mutableStateOf<Set<String>?>(null) }
    var action by remember { mutableStateOf<OverdueAction?>(null) }
    fun toggle(id: String) {
        val p = picked.orEmpty()
        picked = if (id in p) p - id else p + id
    }
    fun stop(ids: Set<String>, what: String) {
        viewModel.turnOff(ids) { undo ->
            scope.launch {
                val res = snackbar.showSnackbar("$what off the list.", "Undo", withDismissAction = true)
                if (res == SnackbarResult.ActionPerformed) undo()
            }
        }
    }
    BackHandler(picked != null) { picked = null }
    val rows = s?.rows.orEmpty()
    Scaffold(
        topBar = {
            Column {
                val sel = picked
                if (sel != null) {
                    val all = rows.isNotEmpty() && rows.all { it.person.id in sel }
                    SelectTopBar(all, if (sel.isEmpty()) "Select people" else "${sel.size} selected", {
                        picked = if (all) emptySet() else rows.map { it.person.id }.toSet()
                    }) { picked = null }
                } else {
                    TopAppBar(
                        title = { Text("Catch up") },
                        navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                        colors = pageTopAppBarColors()
                    )
                }
                BarEdge()
            }
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        if (s == null) return@Scaffold
        if (rows.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding).padding(32.dp), contentAlignment = Alignment.Center) {
                Text("All caught up.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            return@Scaffold
        }
        Box(Modifier.fillMaxSize().padding(padding)) {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = if (picked != null) 104.dp else 0.dp)) {
                items(rows, key = { it.person.id }) { r ->
                    val on = picked?.contains(r.person.id) == true
                    var menu by remember { mutableStateOf(false) }
                    ListItem(
                        headlineContent = { Text(r.person.displayName) },
                        supportingContent = {
                            Column {
                                Text(overdueLabel(r.due))
                                r.snoozedUntil?.takeIf {
                                    r.due.snoozed
                                }?.let { Text(snoozeLabel(it), color = MaterialTheme.colorScheme.primary) }
                            }
                        },
                        leadingContent = { if (on) Pick(true, 40.dp) else Avatar(r.person, 40.dp) },
                        trailingContent = if (picked != null) {
                            null
                        } else {
                            {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton({ logging = r.person }) { Icon(LogIcon, "Log a catch-up with ${r.person.displayName}") }
                                    Box {
                                        IconButton({ menu = true }) { Icon(Icons.Default.MoreVert, "Options for ${r.person.displayName}") }
                                        DropdownMenu(menu, { menu = false }) {
                                            snoozeChoices(System.currentTimeMillis()).forEach { (label, until) ->
                                                DropdownMenuItem({ Text(label) }, {
                                                    menu = false
                                                    viewModel.snooze(listOf(r.person.id), until)
                                                })
                                            }
                                            if (r.due.snoozed) {
                                                DropdownMenuItem({ Text("Remind me again") }, {
                                                    menu = false
                                                    viewModel.snooze(listOf(r.person.id), null)
                                                })
                                            }
                                            DropdownMenuItem({ Text("Stop reminders") }, {
                                                menu = false
                                                stop(setOf(r.person.id), "${r.person.displayName} is")
                                            })
                                        }
                                    }
                                }
                            }
                        },
                        colors = ListItemDefaults.colors(
                            containerColor = if (on) MaterialTheme.colorScheme.surfaceContainerHighest else Color.Transparent
                        ),
                        modifier = Modifier.combinedClickable(onLongClick = { toggle(r.person.id) }) {
                            if (picked != null) toggle(r.person.id) else onOpenPerson(r.person.id)
                        }
                    )
                }
                item {
                    Text(
                        "Stop reminders for someone to take them off this list. To bring them back, set it again on their Activity tab.",
                        Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            picked?.let { sel ->
                val any = sel.isNotEmpty()
                FloatingBar(Modifier.align(Alignment.BottomCenter)) {
                    BarIcon(rememberVectorPainter(LogIcon), "Log", { action = OverdueAction.LOG }, enabled = any)
                    BarIcon(rememberVectorPainter(SnoozeIcon), "Snooze", { action = OverdueAction.SNOOZE }, enabled = any)
                    BarIcon(painterResource(R.drawable.ic_nav_groups), "Add to group", { action = OverdueAction.GROUP }, enabled = any)
                    BarIcon(rememberVectorPainter(BellOffIcon), "Stop reminders", {
                        picked = null
                        stop(sel, if (sel.size == 1) "1 person is" else "${sel.size} people are")
                    }, enabled = any, tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
    logging?.let { LogSheet(it, { logging = null }) }
    val sel = picked.orEmpty()
    val people = rows.filter { it.person.id in sel }.map { it.person }
    when (action) {
        OverdueAction.LOG -> people.firstOrNull()?.let { first ->
            LogSheet(first, {
                action = null
                picked = null
            }, also = people.drop(1))
        }
        OverdueAction.SNOOZE -> ModalBottomSheet({ action = null }) {
            Column(Modifier.navigationBarsPadding().padding(bottom = 16.dp)) {
                Text(
                    if (sel.size == 1) "Snooze 1 person" else "Snooze ${sel.size} people",
                    Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                snoozeChoices(System.currentTimeMillis()).forEach { (label, until) ->
                    ListItem(
                        headlineContent = { Text(label.removePrefix("Snooze ").replaceFirstChar(Char::uppercase)) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.clickable {
                            viewModel.snooze(sel, until)
                            action = null
                            picked = null
                        }
                    )
                }
            }
        }
        OverdueAction.GROUP -> AddToGroupSheet(sel.size, s?.tags.orEmpty(), viewModel::createGroup, { action = null }) {
            viewModel.addTo(sel, it)
            action = null
            picked = null
        }
        null -> Unit
    }
}
