package io.github.advaithsrinivas05.banyan.ui.groups

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.Tag
import io.github.advaithsrinivas05.banyan.data.repo.GroupRepository
import io.github.advaithsrinivas05.banyan.data.repo.KeepInTouchRepository
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.data.repo.PhoneSync
import io.github.advaithsrinivas05.banyan.domain.everyLabel
import io.github.advaithsrinivas05.banyan.ui.common.Avatar
import io.github.advaithsrinivas05.banyan.ui.common.ContactAvatar
import io.github.advaithsrinivas05.banyan.ui.common.displayName
import io.github.advaithsrinivas05.banyan.ui.edit.NewTagDialog
import io.github.advaithsrinivas05.banyan.ui.nav.AddMembersRoute
import io.github.advaithsrinivas05.banyan.ui.nav.GroupRoute
import io.github.advaithsrinivas05.banyan.ui.people.searchContacts
import io.github.advaithsrinivas05.banyan.ui.theme.BarEdge
import io.github.advaithsrinivas05.banyan.ui.theme.accentButtonColors
import io.github.advaithsrinivas05.banyan.ui.theme.pageTopAppBarColors
import io.github.advaithsrinivas05.banyan.ui.touch.IntervalSheet
import io.github.advaithsrinivas05.banyan.ui.touch.Often
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** [tagIds] is every tag the person has, so a removal can be undone exactly. */
data class MemberRow(val person: Person, val subs: List<Tag>, val tagIds: List<String>)

/**
 * A group page; [selected] is the sub-group picked in the chips, which the page's actions then apply to. [keepDays] is
 * how often to keep in touch with it (null when off), and [overdue] how many of [rows] it's time to catch up with.
 */
data class GroupPage(
    val group: Tag,
    val subs: List<Tag>,
    val selected: Tag?,
    val rows: List<MemberRow>,
    val keepDays: Int? = null,
    val overdue: Int = 0
) {
    val current get() = selected ?: group
}

@HiltViewModel(assistedFactory = GroupViewModel.Factory::class)
class GroupViewModel
@AssistedInject
constructor(
    @Assisted private val route: GroupRoute,
    people: PersonRepository,
    private val groups: GroupRepository,
    private val keepInTouch: KeepInTouchRepository
) : ViewModel() {
    @AssistedFactory
    interface Factory {
        fun create(route: GroupRoute): GroupViewModel
    }

    private val sub = MutableStateFlow<String?>(null)

    /** Null while loading, [Gone] once the group has been deleted. */
    val state =
        combine(groups.all(), people.people(), people.personTags(), sub, keepInTouch.state) { tags, all, links, picked, keep ->
            val group = tags.firstOrNull { it.id == route.id } ?: return@combine Gone
            val subs = tags.filter { it.parentTagId == group.id }.sortedBy { it.name.lowercase() }
            val selected = subs.firstOrNull { it.id == picked }
            val subById = subs.associateBy { it.id }
            val tagsOf = links.groupBy({ it.personId }, { it.tagId })
            val rows = all.mapNotNull { p ->
                val mine = tagsOf[p.id].orEmpty()
                val inside = if (selected != null) selected.id in mine else group.id in mine || mine.any { it in subById }
                if (inside) MemberRow(p, mine.mapNotNull { subById[it] }, mine) else null
            }
            val current = selected ?: group
            val ids = rows.map { it.person.id }.toSet()
            val overdue = keep.overdue(System.currentTimeMillis()).count { it.personId in ids && !it.snoozed }
            Loaded(GroupPage(group, subs, selected, rows, keep.tagRules[current.id]?.intervalDays, overdue))
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    sealed interface Result

    data object Gone : Result

    data class Loaded(val page: GroupPage) : Result

    private val page get() = (state.value as? Loaded)?.page

    fun setKeep(often: Often) {
        val t = page?.current ?: return
        viewModelScope.launch { keepInTouch.setGroup(t.id, (often as? Often.Every)?.days) }
    }

    fun setEveryoneKnows(on: Boolean) {
        val t = page?.current ?: return
        viewModelScope.launch { groups.save(t.copy(everyoneKnows = on)) }
    }

    fun pick(subId: String?) {
        sub.value = subId
    }

    fun edit(name: String, color: Int) {
        val t = page?.current ?: return
        viewModelScope.launch { groups.save(t.copy(name = name, color = color)) }
    }

    fun newSub(name: String, color: Int) {
        val g = page?.group ?: return
        viewModelScope.launch { groups.save(Tag(name = name, color = color, parentTagId = g.id)) }
    }

    /** Deletes what the page is showing: the picked sub-group, or the group itself. */
    fun delete(keepSubGroups: Boolean) {
        val p = page ?: return
        val t = p.current
        if (p.selected != null) sub.value = null
        viewModelScope.launch { groups.delete(t.id, keepSubGroups) }
    }

    /** Takes someone out of the picked sub-group, or out of the group and all its sub-groups; [onDone] gets an undo. */
    fun remove(row: MemberRow, onDone: (undo: () -> Unit) -> Unit) {
        val p = page ?: return
        val ids = if (p.selected != null) listOf(p.selected.id) else listOf(p.group.id) + p.subs.map { it.id }
        val had = ids.filter { it in row.tagIds }
        val id = row.person.id
        viewModelScope.launch {
            had.forEach { groups.removeMember(it, id) }
            onDone { viewModelScope.launch { had.forEach { groups.addMembers(it, listOf(id)) } } }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupScreen(viewModel: GroupViewModel, onBack: () -> Unit, onOpenPerson: (String) -> Unit, onAddPeople: (String) -> Unit) {
    val result = viewModel.state.collectAsStateWithLifecycle().value
    if (result == GroupViewModel.Gone) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    val page = (result as? GroupViewModel.Loaded)?.page
    var editing by remember { mutableStateOf(false) }
    var creatingSub by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var pickKeep by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        if (page != null) {
                            Column {
                                Text(page.current.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (page.selected != null) {
                                    Text(
                                        "In ${page.group.name}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    },
                    navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                    actions = {
                        if (page != null) {
                            IconButton({ editing = true }) { Icon(Icons.Default.Edit, "Rename or recolour") }
                            Box {
                                IconButton({ menu = true }) { Icon(Icons.Default.MoreVert, "More options") }
                                DropdownMenu(menu, { menu = false }) {
                                    DropdownMenuItem({ Text("New sub-group") }, {
                                        menu = false
                                        creatingSub = true
                                    })
                                    if (!page.current.isSystem) {
                                        DropdownMenuItem({ Text("Delete ${page.current.name}") }, {
                                            menu = false
                                            deleting = true
                                        })
                                    }
                                }
                            }
                        }
                    },
                    colors = pageTopAppBarColors()
                )
                BarEdge()
            }
        },
        floatingActionButton = {
            if (page != null) {
                ExtendedFloatingActionButton(
                    onClick = { onAddPeople(page.current.id) },
                    icon = { Icon(Icons.Default.Add, null) },
                    text = { Text("Add people") },
                    containerColor = accentButtonColors().containerColor,
                    contentColor = accentButtonColors().contentColor
                )
            }
        }
    ) { padding ->
        if (page == null) return@Scaffold
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 96.dp)) {
            item {
                Row(
                    Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(Color(page.current.color)))
                    Text(
                        if (page.rows.size == 1) "1 person" else "${page.rows.size} people",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            item {
                ListItem(
                    headlineContent = { Text("Keep in touch") },
                    supportingContent = {
                        val d = page.keepDays
                        Text(
                            if (d == null) {
                                "Off"
                            } else {
                                everyLabel(d).replaceFirstChar { it.uppercase() } +
                                    if (page.overdue > 0) " · ${page.overdue} to catch up with" else ""
                            }
                        )
                    },
                    leadingContent = { Icon(Icons.Default.Notifications, null) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable { pickKeep = true }
                )
            }
            if (!page.current.isSystem) {
                item {
                    val on = page.current.everyoneKnows
                    ListItem(
                        headlineContent = { Text("Everyone here knows each other") },
                        supportingContent = {
                            Text(if (on) "You can still mark pairs who don't" else "Only people you link know each other")
                        },
                        leadingContent = { Icon(LinkIcon, null) },
                        trailingContent = { Switch(on, null) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.toggleable(on, role = Role.Switch, onValueChange = viewModel::setEveryoneKnows)
                    )
                }
            }
            if (page.subs.isNotEmpty()) {
                item {
                    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item { FilterChip(page.selected == null, { viewModel.pick(null) }, { Text("Everyone") }) }
                        items(page.subs, key = { it.id }) { t ->
                            FilterChip(
                                page.selected?.id == t.id,
                                { viewModel.pick(if (page.selected?.id == t.id) null else t.id) },
                                { Text(t.name) },
                                leadingIcon = { Box(Modifier.size(10.dp).clip(CircleShape).background(Color(t.color))) }
                            )
                        }
                        item {
                            AssistChip({
                                creatingSub = true
                            }, { Text("New sub-group") }, leadingIcon = { Icon(Icons.Default.Add, null, Modifier.size(18.dp)) })
                        }
                    }
                }
            }
            if (page.rows.isEmpty()) {
                item {
                    Text(
                        "No one in ${page.current.name} yet.",
                        Modifier.fillMaxWidth().padding(32.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
            items(page.rows, key = { it.person.id }) { row ->
                var rowMenu by remember { mutableStateOf(false) }
                ListItem(
                    headlineContent = { Text(row.person.displayName + if (row.person.isMe) " (you)" else "") },
                    supportingContent = row.subs.takeIf { page.selected == null && it.isNotEmpty() }?.let { subs ->
                        @Composable { Text(subs.joinToString { it.name }) }
                    },
                    leadingContent = { Avatar(row.person, 40.dp, color = Color(page.group.color)) },
                    trailingContent = {
                        Box {
                            IconButton({ rowMenu = true }) { Icon(Icons.Default.MoreVert, "Options for ${row.person.displayName}") }
                            DropdownMenu(rowMenu, { rowMenu = false }) {
                                DropdownMenuItem({ Text("Remove from ${page.current.name}") }, {
                                    rowMenu = false
                                    val from = page.current.name
                                    viewModel.remove(row) { undo ->
                                        scope.launch {
                                            val res = snackbar.showSnackbar(
                                                "${row.person.displayName} removed from $from.",
                                                "Undo",
                                                withDismissAction = true
                                            )
                                            if (res == SnackbarResult.ActionPerformed) undo()
                                        }
                                    }
                                })
                            }
                        }
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable { onOpenPerson(row.person.id) }
                )
            }
        }
    }
    if (page == null) return
    if (pickKeep && page != null) {
        IntervalSheet(
            "Keep in touch with ${page.current.name}",
            page.keepDays?.let { Often.Every(it) } ?: Often.Off,
            followLabel = null,
            offLabel = "Off",
            onPick = viewModel::setKeep,
            onDismiss = { pickKeep = false }
        )
    }
    if (editing) {
        NewTagDialog(emptyList(), onDismiss = {
            editing = false
        }, title = "Edit ${page.current.name}", initial = page.current) { name, color, _ ->
            viewModel.edit(name, color)
            editing = false
        }
    }
    if (creatingSub) {
        NewTagDialog(emptyList(), onDismiss = { creatingSub = false }, title = "New sub-group in ${page.group.name}") { name, color, _ ->
            viewModel.newSub(name, color)
            creatingSub = false
        }
    }
    if (deleting) {
        val t = page.current
        val subCount = if (page.selected == null) page.subs.size else 0
        AlertDialog(
            onDismissRequest = { deleting = false },
            title = { Text("Delete ${t.name}?") },
            text = {
                Text(
                    if (subCount == 0) {
                        "People stay in Banyan. Only the group goes."
                    } else {
                        val which = if (subCount ==
                            1
                        ) {
                            "1 sub-group. Keep it as a group of its own"
                        } else {
                            "$subCount sub-groups. Keep them as groups of their own"
                        }
                        "${t.name} has $which, or delete ${if (subCount == 1) "it" else "them"} too? People stay in Banyan either way."
                    }
                )
            },
            confirmButton = {
                Row {
                    if (subCount > 0) {
                        TextButton({
                            deleting = false
                            viewModel.delete(keepSubGroups = true)
                        }) { Text("Keep sub-groups") }
                    }
                    TextButton({
                        deleting = false
                        viewModel.delete(keepSubGroups = false)
                    }) { Text(if (subCount > 0) "Delete all" else "Delete") }
                }
            },
            dismissButton = { TextButton({ deleting = false }) { Text("Cancel") } }
        )
    }
}

@HiltViewModel(assistedFactory = AddMembersViewModel.Factory::class)
class AddMembersViewModel
@AssistedInject
constructor(
    @Assisted private val route: AddMembersRoute,
    people: PersonRepository,
    private val groups: GroupRepository,
    private val keepInTouch: KeepInTouchRepository,
    private val sync: PhoneSync
) : ViewModel() {
    @AssistedFactory
    interface Factory {
        fun create(route: AddMembersRoute): AddMembersViewModel
    }

    val query = MutableStateFlow("")

    /** Phone contacts nobody is linked to, matching the search. */
    val contacts =
        combine(sync.phoneContacts, sync.contactLinks, query) { all, links, q ->
            val linked = links.map { it.lookupKey }.toSet()
            searchContacts(all.filter { it.key !in linked }, q)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** The group, and everyone not already in it who matches the search. */
    val state =
        combine(groups.all(), people.people(), people.personTags(), query) { tags, all, links, q ->
            val inside = links.filter { it.tagId == route.tagId }.map { it.personId }.toSet()
            val words = q.trim().lowercase()
            tags.firstOrNull { it.id == route.tagId } to all.filter {
                it.id !in inside && (words.isEmpty() || (it.displayName + " " + it.nicknames.orEmpty()).lowercase().contains(words))
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Adds [ids] to the group; ids starting "c:" are phone contacts, added to Banyan in the group and linked. */
    fun add(ids: Collection<String>, onDone: () -> Unit) {
        viewModelScope.launch {
            val (phone, banyan) = ids.partition { it.startsWith("c:") }
            groups.addMembers(route.tagId, banyan)
            if (phone.isNotEmpty()) sync.importContacts(phone.map { it.removePrefix("c:") }.toSet(), route.tagId)
            onDone()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddMembersScreen(viewModel: AddMembersViewModel, onBack: () -> Unit) {
    val state = viewModel.state.collectAsStateWithLifecycle().value
    val contacts by viewModel.contacts.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    var picked by rememberSaveable { mutableStateOf(listOf<String>()) }
    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("Add to ${state?.first?.name.orEmpty()}", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                    colors = pageTopAppBarColors()
                )
                BarEdge()
            }
        },
        bottomBar = {
            Box(Modifier.navigationBarsPadding().padding(16.dp)) {
                Button(
                    { viewModel.add(picked, onBack) },
                    Modifier.fillMaxWidth(),
                    enabled = picked.isNotEmpty(),
                    colors = accentButtonColors()
                ) { Text(if (picked.size == 1) "Add 1 person" else "Add ${picked.size} people") }
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                query,
                { viewModel.query.value = it },
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text("Search people") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) IconButton({ viewModel.query.value = "" }) { Icon(Icons.Default.Clear, "Clear search") }
                },
                singleLine = true,
                shape = RoundedCornerShape(28.dp)
            )
            val people = state?.second.orEmpty()
            if (state != null && people.isEmpty() && contacts.isEmpty()) {
                Text(
                    if (query.isBlank()) "Everyone is already in this group." else "No matches.",
                    Modifier.fillMaxWidth().padding(32.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
            LazyColumn {
                items(people, key = { it.id }) { p ->
                    val on = p.id in picked
                    fun toggle() {
                        picked = if (on) picked - p.id else picked + p.id
                    }
                    ListItem(
                        headlineContent = { Text(p.displayName + if (p.isMe) " (you)" else "") },
                        leadingContent = { Avatar(p, 40.dp) },
                        trailingContent = { Checkbox(on, { toggle() }) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.clickable { toggle() }
                    )
                }
                if (contacts.isNotEmpty()) {
                    item {
                        Text(
                            "On your phone",
                            Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items(contacts, key = { "c:" + it.key }) { c ->
                    val id = "c:" + c.key
                    val on = id in picked
                    fun toggle() {
                        picked = if (on) picked - id else picked + id
                    }
                    ListItem(
                        headlineContent = { Text(c.name) },
                        supportingContent = c.number?.let { { Text(it) } },
                        leadingContent = { ContactAvatar(c, 40.dp) },
                        trailingContent = { Checkbox(on, { toggle() }) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.clickable { toggle() }
                    )
                }
            }
        }
    }
}
