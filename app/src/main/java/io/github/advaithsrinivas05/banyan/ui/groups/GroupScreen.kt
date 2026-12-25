package io.github.advaithsrinivas05.banyan.ui.groups

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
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
import io.github.advaithsrinivas05.banyan.R
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.Tag
import io.github.advaithsrinivas05.banyan.data.repo.GroupRepository
import io.github.advaithsrinivas05.banyan.data.repo.KeepInTouchRepository
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.ui.common.Avatar
import io.github.advaithsrinivas05.banyan.ui.common.BarIcon
import io.github.advaithsrinivas05.banyan.ui.common.FloatingBar
import io.github.advaithsrinivas05.banyan.ui.common.PeopleSearchField
import io.github.advaithsrinivas05.banyan.ui.common.displayName
import io.github.advaithsrinivas05.banyan.ui.common.strokeIcon
import io.github.advaithsrinivas05.banyan.ui.edit.NewTagDialog
import io.github.advaithsrinivas05.banyan.ui.nav.GroupRoute
import io.github.advaithsrinivas05.banyan.ui.people.Pick
import io.github.advaithsrinivas05.banyan.ui.people.SelectTopBar
import io.github.advaithsrinivas05.banyan.ui.theme.BarEdge
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import io.github.advaithsrinivas05.banyan.ui.theme.accentButtonColors
import io.github.advaithsrinivas05.banyan.ui.theme.pageTopAppBarColors
import io.github.advaithsrinivas05.banyan.ui.touch.IntervalSheet
import io.github.advaithsrinivas05.banyan.ui.touch.Often
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** [tagIds] is every tag the person has, so a removal can be undone exactly. */
data class MemberRow(val person: Person, val subs: List<Tag>, val tagIds: List<String>)

/**
 * A group page. [members] is everyone in the group or one of its [subs], you first; [selected] is the open sub-group tab, null for
 * Everyone. [counts] and [keep] (keep-in-touch days, absent when off) are by tag id, the group's and each sub-group's.
 * [overdue] is how many members it's time to catch up with; [others] are the groups
 * outside this one, to add people to.
 */
data class GroupPage(
    val group: Tag,
    val subs: List<Tag>,
    val selected: Tag?,
    val members: List<MemberRow>,
    val counts: Map<String, Int>,
    val keep: Map<String, Int>,
    val overdue: Int,
    val others: List<Tag> = emptyList()
) {
    val current get() = selected ?: group

    /** Who the tab for sub-group [subId] shows, or everyone when null. */
    fun rowsFor(subId: String?) = if (subId == null) members else members.filter { r -> r.subs.any { it.id == subId } }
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

    private val sub = MutableStateFlow<String?>(route.id)

    // The page's main group. A sub-group opened by itself shows on its parent's page, which stays if that tab is deleted.
    private var groupId = route.id

    /** Null while loading, [Gone] once the group has been deleted. */
    val state =
        combine(groups.all(), people.people(), people.personTags(), sub, keepInTouch.state) { tags, all, links, picked, keep ->
            val opened = tags.firstOrNull { it.id == groupId } ?: return@combine Gone
            val group = tags.firstOrNull { it.id == opened.parentTagId } ?: opened
            groupId = group.id
            val subs = tags.filter { it.parentTagId == group.id }.sortedBy { it.name.lowercase() }
            val subById = subs.associateBy { it.id }
            val tagsOf = links.groupBy({ it.personId }, { it.tagId })
            val members = all.mapNotNull { p ->
                val mine = tagsOf[p.id].orEmpty()
                if (group.id in mine || mine.any { it in subById }) MemberRow(p, subs.filter { it.id in mine }, mine) else null
            }.sortedByDescending { it.person.isMe }
            val counts = subs.associate { s -> s.id to members.count { r -> s in r.subs } } + (group.id to members.size)
            val keepDays = (subs + group).mapNotNull { t -> keep.tagRules[t.id]?.intervalDays?.let { t.id to it } }.toMap()
            val ids = members.map { it.person.id }.toSet()
            val overdue = keep.overdue(System.currentTimeMillis()).count { it.personId in ids && !it.snoozed }
            val others = tags.filter { it.id != group.id && it.id !in subById }.sortedBy { it.name.lowercase() }
            Loaded(GroupPage(group, subs, subById[picked], members, counts, keepDays, overdue, others))
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    sealed interface Result

    data object Gone : Result

    data class Loaded(val page: GroupPage) : Result

    private val page get() = (state.value as? Loaded)?.page

    fun pick(subId: String?) {
        sub.value = subId
    }

    private fun tag(id: String) = page?.let { p -> (p.subs + p.group).firstOrNull { it.id == id } }

    private fun update(id: String, change: (Tag) -> Tag) {
        val t = tag(id) ?: return
        viewModelScope.launch { groups.save(change(t)) }
    }

    fun setKeep(id: String, often: Often) {
        viewModelScope.launch { keepInTouch.setGroup(id, (often as? Often.Every)?.days) }
    }

    fun setEveryoneKnows(id: String, on: Boolean) = update(id) { it.copy(everyoneKnows = on) }

    fun rename(id: String, name: String) = update(id) { it.copy(name = name) }

    fun recolour(id: String, color: Int) = update(id) { it.copy(color = color) }

    /** Makes a sub-group with [people] in it and returns its id. */
    fun newSub(name: String, color: Int, people: Set<String> = emptySet()): String {
        val tag = Tag(name = name, color = color, parentTagId = groupId)
        viewModelScope.launch {
            groups.save(tag)
            groups.addMembers(tag.id, people)
        }
        return tag.id
    }

    /** Puts [people] in each sub-group mapped to true, and takes them out of each mapped to false. */
    fun setSubs(people: Set<String>, changes: Map<String, Boolean>) {
        viewModelScope.launch {
            changes.forEach { (id, on) -> if (on) groups.addMembers(id, people) else people.forEach { groups.removeMember(id, it) } }
        }
    }

    fun addTo(people: Set<String>, tagIds: Set<String>) {
        viewModelScope.launch { tagIds.forEach { groups.addMembers(it, people) } }
    }

    fun createGroup(tag: Tag) {
        viewModelScope.launch { groups.save(tag) }
    }

    /** Sets how often to keep in touch with each of [people], as on their Activity tab. */
    fun setKeepFor(people: Set<String>, often: Often) {
        viewModelScope.launch {
            people.forEach { id ->
                when (often) {
                    Often.Follow -> keepInTouch.setPerson(id, null)
                    Often.Off -> keepInTouch.turnOff(id)
                    is Often.Every -> keepInTouch.setPerson(id, often.days)
                }
            }
        }
    }

    /** Deletes the group, or sub-group [tag], whose people stay in the group. */
    fun delete(tag: Tag, keepSubGroups: Boolean) {
        val p = page ?: return
        if (tag.id == p.selected?.id) sub.value = null
        viewModelScope.launch {
            if (tag.id != p.group.id) groups.addMembers(p.group.id, p.rowsFor(tag.id).map { it.person.id })
            groups.delete(tag.id, keepSubGroups)
        }
    }

    fun toggleSub(row: MemberRow, sub: Tag) = setSubs(setOf(row.person.id), mapOf(sub.id to (sub.id !in row.tagIds)))

    /** Takes [people] out of the group and all its sub-groups; [onDone] gets an undo. */
    fun remove(people: Set<String>, onDone: (undo: () -> Unit) -> Unit) {
        val p = page ?: return
        val ours = (listOf(p.group) + p.subs).map { it.id }.toSet()
        val had = p.members.filter { it.person.id in people }.flatMap { r -> r.tagIds.filter { it in ours }.map { it to r.person.id } }
        viewModelScope.launch {
            had.forEach { (tag, id) -> groups.removeMember(tag, id) }
            onDone {
                viewModelScope.launch { had.groupBy({ it.first }, { it.second }).forEach { (tag, ids) -> groups.addMembers(tag, ids) } }
            }
        }
    }
}

/** Where a new sub-group was asked for: the + tab or a sheet (then its people are picked next), or for [With] people. */
private sealed interface NewSub {
    data object Empty : NewSub

    data class With(val people: Set<String>) : NewSub
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupScreen(
    viewModel: GroupViewModel,
    onBack: () -> Unit,
    onOpenPerson: (String) -> Unit,
    onAddPeople: (tagId: String, new: Boolean) -> Unit
) {
    val result = viewModel.state.collectAsStateWithLifecycle().value
    if (result == GroupViewModel.Gone) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    val page = (result as? GroupViewModel.Loaded)?.page
    var searching by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var sheetFor by remember { mutableStateOf<Tag?>(null) }
    var keepFor by remember { mutableStateOf<Tag?>(null) }
    var deleting by remember { mutableStateOf<Tag?>(null) }
    var newSub by remember { mutableStateOf<NewSub?>(null) }
    // Null outside select mode, which stays on with nobody picked until it's cancelled.
    var picked by remember { mutableStateOf<Set<String>?>(null) }
    var pickAction by remember { mutableStateOf<PickAction?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    fun closeSearch() {
        searching = false
        query = ""
    }
    fun pick(id: String) {
        val p = picked.orEmpty()
        picked = if (id in p) p - id else p + id
    }
    fun removed(names: String, undo: () -> Unit) {
        scope.launch {
            val res = snackbar.showSnackbar("$names removed from ${page?.group?.name}.", "Undo", withDismissAction = true)
            if (res == SnackbarResult.ActionPerformed) undo()
        }
    }
    BackHandler(searching) { closeSearch() }
    BackHandler(picked != null && !searching) { picked = null }
    val shown = page?.let { p -> p.rowsFor(p.selected?.id).filter { query.isBlank() || matches(it.person, query.trim()) } }.orEmpty()
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            if (page != null) {
                Column {
                    val sel = picked
                    if (sel != null && !searching) {
                        val all = shown.isNotEmpty() && shown.all { it.person.id in sel }
                        SelectTopBar(all, if (sel.isEmpty()) "Select people" else "${sel.size} selected", onAll = {
                            val ids = shown.map { it.person.id }
                            picked = if (all) sel - ids.toSet() else sel + ids
                        }) { picked = null }
                    } else {
                        GroupBar(page, searching, query, {
                            query = it
                        }, onBack = { if (searching) closeSearch() else onBack() }, onSearch = {
                            searching = true
                        }, onSettings = { sheetFor = page.group }, onRecolour = { viewModel.recolour(page.group.id, it) })
                    }
                    SubTabs(page, viewModel::pick) { newSub = NewSub.Empty }
                    page.selected?.let { s ->
                        SubStrip(s, page.counts[s.id] ?: 0, page.keep[s.id], { viewModel.recolour(s.id, it) }) { sheetFor = s }
                    }
                    BarEdge()
                }
            }
        },
        floatingActionButton = {
            if (page != null && picked == null) {
                FloatingActionButton(
                    { onAddPeople(page.current.id, false) },
                    containerColor = accentButtonColors().containerColor,
                    contentColor = accentButtonColors().contentColor
                ) { Icon(Icons.Default.Add, "Add people") }
            }
        }
    ) { padding ->
        if (page == null) return@Scaffold
        val order = listOf<String?>(null) + page.subs.map { it.id }
        Box(Modifier.fillMaxSize().padding(padding)) {
            AnimatedContent(
                page.selected?.id,
                Modifier.fillMaxSize(),
                transitionSpec = {
                    val dir = if (order.indexOf(targetState) >= order.indexOf(initialState)) 1 else -1
                    slideInHorizontally { it * dir } togetherWith slideOutHorizontally { -it * dir }
                },
                label = "sub-group tab"
            ) { subId ->
                val tab = page.subs.firstOrNull { it.id == subId } ?: page.group
                val all = page.rowsFor(subId)
                val q = query.trim()
                val rows = if (q.isEmpty()) all else all.filter { matches(it.person, q) }
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 96.dp)) {
                    if (searching) {
                        item {
                            Text(
                                "In ${tab.name} · ${rows.size} of ${all.size}",
                                Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (rows.isEmpty()) {
                        item {
                            Text(
                                if (q.isEmpty()) "No one in ${tab.name} yet." else "No matches.",
                                Modifier.fillMaxWidth().padding(32.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    items(rows, key = { it.person.id }) { row ->
                        val id = row.person.id
                        MemberItem(
                            row,
                            page,
                            showSubs = subId == null,
                            picked = picked?.let { id in it },
                            onOpen = { if (picked != null) pick(id) else onOpenPerson(id) },
                            onPick = { pick(id) },
                            onToggle = { viewModel.toggleSub(row, it) },
                            onNewSub = { newSub = NewSub.With(setOf(id)) }
                        ) { viewModel.remove(setOf(id)) { removed(row.person.displayName, it) } }
                    }
                }
            }
            picked?.let { sel ->
                PickedBar(sel.isNotEmpty(), Modifier.align(Alignment.BottomCenter)) { a ->
                    if (a == PickAction.REMOVE) {
                        picked = null
                        viewModel.remove(sel) { removed(peopleLabel(sel.size), it) }
                    } else {
                        pickAction = a
                    }
                }
            }
        }
    }
    if (page == null) return
    sheetFor?.let { t ->
        // The tag as it is now, so the sheet shows a colour or switch change at once.
        val tag = (page.subs + page.group).firstOrNull { it.id == t.id } ?: return@let
        val isSub = tag.id != page.group.id
        GroupSheet(
            tag,
            parent = if (isSub) page.group else null,
            subs = page.subs,
            counts = page.counts,
            keepDays = page.keep[tag.id],
            onRename = { viewModel.rename(tag.id, it) },
            onRecolour = { viewModel.recolour(tag.id, it) },
            onKeep = { keepFor = tag },
            onEveryoneKnows = { viewModel.setEveryoneKnows(tag.id, it) },
            onOpenSub = { s ->
                sheetFor = null
                viewModel.pick(s.id)
                // Opened once the tab has slid in, as if from its strip.
                scope.launch {
                    delay(350)
                    sheetFor = s
                }
            },
            onNewSub = {
                sheetFor = null
                newSub = NewSub.Empty
            },
            onDelete = {
                sheetFor = null
                deleting = tag
            },
            onDismiss = { sheetFor = null }
        )
    }
    keepFor?.let { t ->
        IntervalSheet(
            "Keep in touch with ${t.name}",
            page.keep[t.id]?.let { Often.Every(it) } ?: Often.Off,
            followLabel = null,
            offLabel = "Off",
            onPick = { viewModel.setKeep(t.id, it) },
            onDismiss = { keepFor = null }
        )
    }
    val sel = picked.orEmpty()
    when (pickAction) {
        PickAction.SUB_GROUP -> PickSubGroupsSheet(
            sel.size,
            page.subs,
            page.subs.associate { s -> s.id to page.members.count { it.person.id in sel && s in it.subs } },
            onNew = {
                pickAction = null
                newSub = NewSub.With(sel)
            },
            onDismiss = { pickAction = null }
        ) {
            viewModel.setSubs(sel, it)
            pickAction = null
            picked = null
        }
        PickAction.GROUP -> AddToGroupSheet(sel.size, page.others, viewModel::createGroup, { pickAction = null }) {
            viewModel.addTo(sel, it)
            pickAction = null
            picked = null
        }
        PickAction.KEEP -> IntervalSheet(
            "Keep in touch with ${peopleLabel(sel.size)}",
            Often.Follow,
            followLabel = "Use their groups' setting",
            offLabel = "Never remind me",
            onPick = {
                viewModel.setKeepFor(sel, it)
                picked = null
            },
            onDismiss = { pickAction = null }
        )
        else -> Unit
    }
    newSub?.let { ask ->
        NewTagDialog(emptyList(), onDismiss = { newSub = null }, title = "New sub-group in ${page.group.name}") { name, color, _ ->
            newSub = null
            when (ask) {
                NewSub.Empty -> {
                    val id = viewModel.newSub(name, color)
                    viewModel.pick(id)
                    onAddPeople(id, true)
                }
                is NewSub.With -> {
                    viewModel.newSub(name, color, ask.people)
                    picked = null
                }
            }
        }
    }
    deleting?.let { t -> DeleteDialog(t, page, onDismiss = { deleting = null }) { keep -> viewModel.delete(t, keep) } }
}

internal fun matches(p: Person, q: String) =
    p.displayName.contains(q, ignoreCase = true) || p.nicknames?.contains(q, ignoreCase = true) == true

/** The group's own bar, the same on every tab: colour, name and counts, search past 8 people, settings. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GroupBar(
    page: GroupPage,
    searching: Boolean,
    query: String,
    onQuery: (String) -> Unit,
    onBack: () -> Unit,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
    onRecolour: (Int) -> Unit
) {
    val g = page.group
    TopAppBar(
        title = {
            if (searching) {
                PeopleSearchField(
                    query,
                    onQuery,
                    Modifier.fillMaxWidth().padding(end = 16.dp),
                    placeholder = "Search ${g.name}",
                    focus = true
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ColourSquare(g.color, 36.dp, g.name, onRecolour)
                    Column {
                        Text(g.name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                        Text(
                            peopleLabel(page.members.size) + if (page.overdue > 0) " · ${page.overdue} to catch up" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
        actions = {
            if (!searching) {
                if (page.members.size > 8) IconButton(onSearch) { Icon(Icons.Default.Search, "Search ${g.name}") }
                IconButton(onSettings) { Icon(Icons.Default.Settings, "${g.name} settings") }
            }
        },
        colors = pageTopAppBarColors()
    )
}

/** Everyone, each sub-group with its colour dot and count, then + for a new one. The open tab's line is in its colour. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SubTabs(page: GroupPage, onPick: (String?) -> Unit, onNew: () -> Unit) {
    val back = LocalContrast.current.bar ?: MaterialTheme.colorScheme.surface
    val scroll = rememberScrollState()
    Column(Modifier.background(back)) {
        Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            // Everyone stays put; only the sub-groups scroll under the fades.
            SubTab("Everyone", page.members.size, null, page.selected == null, Modifier.padding(start = 4.dp)) { onPick(null) }
            Box(Modifier.size(1.dp, 24.dp).background(MaterialTheme.colorScheme.outlineVariant))
            Box(Modifier.weight(1f).fillMaxHeight()) {
                Row(Modifier.fillMaxHeight().horizontalScroll(scroll)) {
                    page.subs.forEach { s ->
                        SubTab(s.name, page.counts[s.id] ?: 0, s.color, page.selected?.id == s.id) { onPick(s.id) }
                    }
                }
                if (scroll.canScrollBackward) Fade(back, Alignment.CenterStart)
                if (scroll.canScrollForward) Fade(back, Alignment.CenterEnd)
            }
            Surface(
                onNew,
                Modifier.padding(start = 4.dp, end = 12.dp).size(36.dp).semantics { contentDescription = "New sub-group" },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = LocalContrast.current.accentFill
            ) { Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Add, null, Modifier.size(20.dp)) } }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

/** A tab whose underline runs under its words only, in its sub-group's colour (accent for Everyone). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SubTab(name: String, count: Int, color: Int?, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val tint = color?.let { Color(it) } ?: LocalContrast.current.accentFill
    val view = remember { BringIntoViewRequester() }
    LaunchedEffect(selected) { if (selected) view.bringIntoView() }
    Box(
        modifier.fillMaxHeight().bringIntoViewRequester(view)
            .selectable(selected, role = Role.Tab, onClick = onClick).padding(horizontal = 12.dp)
    ) {
        Row(
            Modifier.fillMaxHeight().drawBehind {
                if (selected) {
                    val h = 3.dp.toPx()
                    // Drawn twice as tall and clipped, so only the top corners are round.
                    clipRect { drawRoundRect(tint, Offset(0f, size.height - h), Size(size.width, h * 2), CornerRadius(h)) }
                }
            },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            color?.let { Box(Modifier.size(8.dp).clip(CircleShape).background(Color(it))) }
            Text(
                name,
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Surface(
                shape = CircleShape,
                color = if (selected) tint else MaterialTheme.colorScheme.surfaceVariant,
                contentColor = when {
                    !selected -> MaterialTheme.colorScheme.onSurfaceVariant
                    tint.luminance() > 0.5f -> Color.Black
                    else -> Color.White
                }
            ) {
                Text(
                    "$count",
                    Modifier.padding(horizontal = 6.dp).widthIn(min = 8.dp),
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun BoxScope.Fade(to: Color, side: Alignment) {
    val colors = if (side == Alignment.CenterStart) listOf(to, Color.Transparent) else listOf(Color.Transparent, to)
    Box(Modifier.align(side).width(32.dp).fillMaxHeight().background(Brush.horizontalGradient(colors)))
}

/** A member's row; [picked] is null outside select mode. Its menu ticks the sub-groups they're in, makes a new one with them, or takes them out of the group. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MemberItem(
    row: MemberRow,
    page: GroupPage,
    showSubs: Boolean,
    picked: Boolean?,
    onOpen: () -> Unit,
    onPick: () -> Unit,
    onToggle: (Tag) -> Unit,
    onNewSub: () -> Unit,
    onRemove: () -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    ListItem(
        headlineContent = { Text(row.person.displayName + if (row.person.isMe) " (you)" else "") },
        supportingContent = row.subs.takeIf {
            showSubs && it.isNotEmpty()
        }?.let { subs -> @Composable { Text(subs.joinToString { it.name }) } },
        leadingContent = { if (picked == true) Pick(true, 40.dp) else Avatar(row.person, 40.dp, color = Color(page.group.color)) },
        trailingContent = if (picked != null) {
            null
        } else {
            {
                Box {
                    IconButton({ menu = true }) { Icon(Icons.Default.MoreVert, "Options for ${row.person.displayName}") }
                    DropdownMenu(menu, { menu = false }) {
                        val muted = MaterialTheme.colorScheme.onSurfaceVariant
                        val fill = LocalContrast.current
                        Text(
                            "Sub-groups",
                            Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = muted
                        )
                        page.subs.forEach { s ->
                            DropdownMenuItem(
                                { Text(s.name) },
                                { onToggle(s) },
                                leadingIcon = { Box(Modifier.size(18.dp).clip(RoundedCornerShape(5.dp)).background(Color(s.color))) },
                                trailingIcon = {
                                    Checkbox(
                                        s.id in row.tagIds,
                                        null,
                                        colors = CheckboxDefaults.colors(checkedColor = fill.accentFill, checkmarkColor = fill.onAccentFill)
                                    )
                                }
                            )
                        }
                        val accent = MaterialTheme.colorScheme.primary
                        DropdownMenuItem({ Text("New sub-group", color = accent) }, {
                            menu = false
                            onNewSub()
                        }, leadingIcon = { Icon(Icons.Default.Add, null, tint = accent) })
                        HorizontalDivider(Modifier.padding(vertical = 4.dp))
                        DropdownMenuItem({ Text("Open profile") }, {
                            menu = false
                            onOpen()
                        }, leadingIcon = { Icon(ProfileIcon, null, tint = muted) })
                        DropdownMenuItem({ Text("Select") }, {
                            menu = false
                            onPick()
                        }, leadingIcon = { Icon(SelectIcon, null, tint = muted) })
                        HorizontalDivider(Modifier.padding(vertical = 4.dp))
                        val error = MaterialTheme.colorScheme.error
                        DropdownMenuItem({ Text("Remove from ${page.group.name}", color = error) }, {
                            menu = false
                            onRemove()
                        }, leadingIcon = { Icon(RemovePersonIcon, null, tint = error) })
                    }
                }
            }
        },
        colors = ListItemDefaults.colors(
            containerColor = if (picked == true) MaterialTheme.colorScheme.surfaceContainerHighest else Color.Transparent
        ),
        modifier = Modifier.combinedClickable(onLongClick = onPick, onClick = onOpen)
    )
}

private enum class PickAction { SUB_GROUP, GROUP, KEEP, REMOVE }

private val SubGroupIcon = strokeIcon("Sub-group", "M4 4h7v7H4zM13 13h7v7h-7zM7.5 11v5.5H13")
private val ProfileIcon = strokeIcon("Profile", "M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8zM4 21c1-4 4-6 8-6s7 2 8 6")
private val SelectIcon = strokeIcon("Select", "M9 12l2 2 4-4M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18z")
private val RemovePersonIcon = strokeIcon("Remove", "M14 8a4 4 0 1 1-8 0a4 4 0 1 1 8 0M2 21c1-4 4-6 8-6c2 0 3.5.5 5 1.5M16 18h6")

/** What select mode can do with the picked people, floating over the list. */
@Composable
private fun PickedBar(any: Boolean, modifier: Modifier, onAction: (PickAction) -> Unit) {
    FloatingBar(modifier) {
        BarIcon(rememberVectorPainter(SubGroupIcon), "Sub-group", { onAction(PickAction.SUB_GROUP) }, enabled = any)
        BarIcon(painterResource(R.drawable.ic_nav_groups), "Add to group", { onAction(PickAction.GROUP) }, enabled = any)
        BarIcon(rememberVectorPainter(Icons.Default.Notifications), "Keep in touch", { onAction(PickAction.KEEP) }, enabled = any)
        BarIcon(
            rememberVectorPainter(RemovePersonIcon),
            "Remove from group",
            { onAction(PickAction.REMOVE) },
            enabled = any,
            tint = MaterialTheme.colorScheme.error
        )
    }
}

@Composable
private fun DeleteDialog(t: Tag, page: GroupPage, onDismiss: () -> Unit, onDelete: (keepSubGroups: Boolean) -> Unit) {
    val subCount = if (t.id == page.group.id) page.subs.size else 0
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete ${t.name}?") },
        text = {
            Text(
                when {
                    t.id != page.group.id -> "People in it stay in ${page.group.name}."
                    subCount == 0 -> "People stay in Banyan. Only the group goes."
                    else -> {
                        val which = if (subCount ==
                            1
                        ) {
                            "1 sub-group. Keep it as a group of its own"
                        } else {
                            "$subCount sub-groups. Keep them as groups of their own"
                        }
                        "${t.name} has $which, or delete ${if (subCount == 1) "it" else "them"} too? People stay in Banyan either way."
                    }
                }
            )
        },
        confirmButton = {
            Row {
                if (subCount > 0) {
                    TextButton({
                        onDismiss()
                        onDelete(true)
                    }) { Text("Keep sub-groups") }
                }
                TextButton({
                    onDismiss()
                    onDelete(false)
                }) { Text(if (subCount > 0) "Delete all" else "Delete") }
            }
        },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } }
    )
}
