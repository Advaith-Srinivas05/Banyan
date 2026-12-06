package io.github.advaithsrinivas05.banyan.ui.touch

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.repo.KeepInTouchRepository
import io.github.advaithsrinivas05.banyan.domain.DAY_MS
import io.github.advaithsrinivas05.banyan.domain.Due
import io.github.advaithsrinivas05.banyan.domain.SNOOZE_FOREVER
import io.github.advaithsrinivas05.banyan.domain.everyLabel
import io.github.advaithsrinivas05.banyan.domain.since
import io.github.advaithsrinivas05.banyan.ui.common.Avatar
import io.github.advaithsrinivas05.banyan.ui.common.displayName
import io.github.advaithsrinivas05.banyan.ui.theme.BarEdge
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import io.github.advaithsrinivas05.banyan.ui.theme.pageTopAppBarColors
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class OverdueRow(val person: Person, val due: Due, val snoozedUntil: Long?)

/** Everyone it's time to catch up with, and whether any keep-in-touch setting exists at all. */
data class OverdueList(val rows: List<OverdueRow>, val anySet: Boolean)

@HiltViewModel
class OverdueViewModel
@Inject
constructor(private val repo: KeepInTouchRepository) : ViewModel() {
    val state = repo.state.map { k ->
        val now = System.currentTimeMillis()
        OverdueList(
            k.overdue(now).mapNotNull { d -> k.people[d.personId]?.let { OverdueRow(it, d, k.personRules[d.personId]?.snoozedUntil) } },
            k.anySet
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun snooze(id: String, until: Long?) {
        viewModelScope.launch { repo.snooze(id, until) }
    }

    /** Takes someone off the list; [onDone] gets an undo. */
    fun turnOff(id: String, onDone: (undo: () -> Unit) -> Unit) {
        viewModelScope.launch {
            val old = repo.turnOff(id)
            onDone { viewModelScope.launch { repo.restore(id, old) } }
        }
    }
}

/** "41 days · every 2 weeks", or "Never logged · every 2 weeks". */
fun overdueLabel(d: Due, now: Long = System.currentTimeMillis()) =
    (d.last?.let { since(it, now) } ?: "Never logged") + " · " + everyLabel(d.interval.days)

/** Home's "Haven't talked in a while" card: the first few people to catch up with. */
@Composable
fun KeepInTouchCard(onOpenPerson: (String) -> Unit, onSeeAll: () -> Unit, viewModel: OverdueViewModel = hiltViewModel()) {
    val s = viewModel.state.collectAsStateWithLifecycle().value ?: return
    var logging by remember { mutableStateOf<Person?>(null) }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = LocalContrast.current.cardBorder
    ) {
        Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
            Text(
                "Haven't talked in a while",
                Modifier.padding(horizontal = 16.dp),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            val hint = when {
                !s.anySet -> "Set how often to keep in touch on a group or on someone's Activity tab."
                s.rows.isEmpty() -> "All caught up."
                else -> null
            }
            if (hint != null) {
                Text(
                    hint,
                    Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            s.rows.take(3).forEach { r ->
                ListItem(
                    headlineContent = { Text(r.person.displayName) },
                    supportingContent = { Text(if (r.due.snoozed) "Snoozed" else overdueLabel(r.due)) },
                    leadingContent = { Avatar(r.person, 40.dp) },
                    trailingContent = { FilledTonalButton({ logging = r.person }) { Text("Log") } },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable { onOpenPerson(r.person.id) }
                )
            }
            if (s.rows.isNotEmpty()) {
                TextButton(onSeeAll, Modifier.padding(start = 4.dp)) { Text("See all ${s.rows.size}") }
            }
        }
    }
    logging?.let { LogSheet(it, { logging = null }) }
}

/** Everyone it's time to catch up with. Snoozed people stay listed, last; switching someone off takes them off. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OverdueScreen(onBack: () -> Unit, onOpenPerson: (String) -> Unit, viewModel: OverdueViewModel = hiltViewModel()) {
    val s = viewModel.state.collectAsStateWithLifecycle().value
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var logging by remember { mutableStateOf<Person?>(null) }
    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("Catch up") },
                    navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                    colors = pageTopAppBarColors()
                )
                BarEdge()
            }
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        if (s == null) return@Scaffold
        if (s.rows.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding).padding(32.dp), contentAlignment = Alignment.Center) {
                Text("All caught up.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            return@Scaffold
        }
        LazyColumn(Modifier.fillMaxSize().padding(padding)) {
            items(s.rows, key = { it.person.id }) { r ->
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
                    leadingContent = { Avatar(r.person, 40.dp) },
                    trailingContent = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton({ logging = r.person }) { Icon(LogIcon, "Log a catch-up with ${r.person.displayName}") }
                            Switch(
                                true,
                                {
                                    viewModel.turnOff(r.person.id) { undo ->
                                        scope.launch {
                                            val name = r.person.displayName
                                            val res = snackbar.showSnackbar("$name is off the list.", "Undo", withDismissAction = true)
                                            if (res == SnackbarResult.ActionPerformed) undo()
                                        }
                                    }
                                },
                                Modifier.padding(start = 8.dp)
                            )
                            Box {
                                IconButton({ menu = true }) { Icon(Icons.Default.MoreVert, "Snooze ${r.person.displayName}") }
                                DropdownMenu(menu, { menu = false }) {
                                    val now = System.currentTimeMillis()
                                    listOf(
                                        "Snooze for a week" to now + 7 * DAY_MS,
                                        "Snooze for a month" to now + 30 * DAY_MS,
                                        "Snooze until I turn it back on" to SNOOZE_FOREVER
                                    ).forEach { (label, until) ->
                                        DropdownMenuItem({ Text(label) }, {
                                            menu = false
                                            viewModel.snooze(r.person.id, until)
                                        })
                                    }
                                    if (r.due.snoozed) {
                                        DropdownMenuItem({ Text("Remind me again") }, {
                                            menu = false
                                            viewModel.snooze(r.person.id, null)
                                        })
                                    }
                                }
                            }
                        }
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable { onOpenPerson(r.person.id) }
                )
            }
            item {
                Text(
                    "Switch someone off to take them off this list. To bring them back, set it again on their Activity tab.",
                    Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
    logging?.let { LogSheet(it, { logging = null }) }
}
