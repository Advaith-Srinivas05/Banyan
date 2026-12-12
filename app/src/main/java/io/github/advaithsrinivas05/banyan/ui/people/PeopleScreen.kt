package io.github.advaithsrinivas05.banyan.ui.people

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.advaithsrinivas05.banyan.R
import io.github.advaithsrinivas05.banyan.data.PhotoStore
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.PersonTag
import io.github.advaithsrinivas05.banyan.data.db.Tag
import io.github.advaithsrinivas05.banyan.data.db.TagDao
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.data.repo.PhoneSync
import io.github.advaithsrinivas05.banyan.domain.MatchIndex
import io.github.advaithsrinivas05.banyan.ui.common.Avatar
import io.github.advaithsrinivas05.banyan.ui.common.BarIcon
import io.github.advaithsrinivas05.banyan.ui.common.ComingLater
import io.github.advaithsrinivas05.banyan.ui.common.ContactAvatar
import io.github.advaithsrinivas05.banyan.ui.common.FloatingBar
import io.github.advaithsrinivas05.banyan.ui.common.LocalBarHidden
import io.github.advaithsrinivas05.banyan.ui.common.StarIcon
import io.github.advaithsrinivas05.banyan.ui.common.TabTitle
import io.github.advaithsrinivas05.banyan.ui.common.displayName
import io.github.advaithsrinivas05.banyan.ui.common.lifeSpan
import io.github.advaithsrinivas05.banyan.ui.common.strokeIcon
import io.github.advaithsrinivas05.banyan.ui.groups.AddToGroupSheet
import io.github.advaithsrinivas05.banyan.ui.settings.rememberPermissionAsk
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** [lifeSpan] is "1938 to 2016" or "Passed away" for someone who has died, else null. */
data class PersonRow(val person: Person, val tags: List<Tag>, val lifeSpan: String? = null)

data class PeopleState(
    val query: String = "",
    val searching: Boolean = false,
    val tagFilter: String? = null,
    val showPhone: Boolean = true,
    val tags: List<Tag> = emptyList(),
    val me: Person? = null,
    val list: PeopleList = PeopleList(emptyList(), emptyList()),
    val contactsOn: Boolean = false,
    val loaded: Boolean = false,
    val selected: Set<String> = emptySet(),
    val allSelected: Boolean = false,
    val selectMode: Boolean = false
) {
    val selecting get() = selectMode || selected.isNotEmpty()
    val count get() = list.sections.sumOf { it.entries.size }
    val filters get() = listOf(tagFilter != null, !showPhone).count { it }
    val filtered get() = filters > 0
}

private data class Filters(val query: String, val searching: Boolean, val tag: String?, val phone: Boolean, val banyanOnly: Boolean)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PeopleViewModel
@Inject
constructor(
    private val people: PersonRepository,
    private val tagDao: TagDao,
    private val sync: PhoneSync,
    private val photos: PhotoStore
) : ViewModel() {
    // Picked rows, kept as they were when picked so a filter or search that hides them doesn't drop them. Null outside
    // select mode, which stays on with nobody picked until it's cancelled.
    private val picked = MutableStateFlow<Map<String, Entry>?>(null)

    private val filters = MutableStateFlow(Filters("", searching = false, tag = null, phone = true, banyanOnly = false))

    private val results = filters.map { it.query to it.tag }.distinctUntilChanged().flatMapLatest { (q, t) -> people.search(q, t) }

    private val phonebook = combine(sync.phoneContacts, sync.contactLinks, people.people()) { contacts, links, all ->
        val linked = links.associate { it.lookupKey to it.personId }
        val index = MatchIndex(sync.matchables())
        val byId = all.associateBy { it.id }
        val looks = contacts.filter { it.key !in linked }
            .mapNotNull { c -> index.byName(c.name)?.let(byId::get)?.let { c.key to it } }
            .toMap()
        Triple(contacts, linked, looks)
    }.flowOn(Dispatchers.Default)

    private val rows = combine(results, tagDao.observeAll(), people.personTags(), people.dates()) { found, tags, links, dates ->
        val byId = tags.associateBy { it.id }
        val tagsOf = links.groupBy({ it.personId }, { byId[it.tagId] })
        val datesOf = dates.groupBy { it.personId }
        tags to found.map { PersonRow(it, tagsOf[it.id].orEmpty().filterNotNull(), lifeSpan(it, datesOf[it.id].orEmpty())) }
    }

    val state =
        combine(filters, rows, phonebook, people.me(), picked) { f, (tags, found), book, me, sel ->
            val (contacts, linked, looks) = book
            val on = sync.contactsOn()
            val phone = f.phone && f.tag == null && !f.banyanOnly
            val shown = if (phone) searchContacts(contacts, if (f.searching) f.query else "") else emptyList()
            val list = peopleList(found, shown, linked, looks, f.searching, phone)
            val all = pickable(list).map { it.key }
            PeopleState(
                f.query,
                f.searching,
                f.tag,
                f.phone,
                tags,
                me,
                list,
                on,
                loaded = true,
                selected = sel?.keys.orEmpty(),
                allSelected = all.isNotEmpty() && sel.orEmpty().keys.containsAll(all),
                selectMode = sel != null
            ).also {
                if (f == Filters("", searching = false, tag = null, phone = true, banyanOnly = false) && sel == null) lastTab = it
            }
        }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PeopleState())

    fun setQuery(q: String) = filters.update { it.copy(query = q) }

    companion object {
        /** The People tab as last shown with no search, filter or picks. */
        @Volatile
        var lastTab: PeopleState? = null
    }

    fun search(on: Boolean) = filters.update { it.copy(searching = on, query = "") }

    /** Search over Banyan people only, for picking someone to jump to on the tree. */
    fun pickOnly() = filters.update { it.copy(searching = true, banyanOnly = true) }

    fun toggleTag(id: String) = filters.update { it.copy(tag = if (it.tag == id) null else id) }

    fun showPhone(on: Boolean) = filters.update { it.copy(phone = on) }

    fun contactsAllowed() = sync.turnOnContacts()

    fun toggle(e: Entry) = picked.update {
        val sel = it.orEmpty()
        if (e.key in sel) sel - e.key else sel + (e.key to e)
    }

    /** Picks everyone shown, or nobody when everyone shown is already picked. */
    fun toggleAll() {
        val shown = pickable(state.value.list)
        picked.update {
            val sel = it.orEmpty()
            if (shown.all { e -> e.key in sel }) sel - shown.map { e -> e.key }.toSet() else sel + shown.associateBy { e -> e.key }
        }
    }

    fun clearSelection() = picked.update { null }

    /** Whether Android must first let Banyan change contacts before starring or deleting what's picked. */
    fun needsWrite() = sync.contactsOn() && !sync.canChangeContacts()

    fun createGroup(tag: Tag) {
        viewModelScope.launch { tagDao.upsert(tag) }
    }

    /** Adds everyone picked to [groups]; phone contacts are saved into Banyan first. */
    fun addPickedTo(groups: Set<String>) = act { all ->
        val ids = all.mapNotNull { e ->
            when (e) {
                is Entry.Banyan -> e.row.person.id
                is Entry.Phone -> sync.importContact(e.contact.key, null, null)
            }
        }
        groups.forEach { g -> tagDao.addMembers(ids.map { PersonTag(it, g) }) }
    }

    fun starPicked() = act { all ->
        val on = starsPicked(all)
        all.forEach { e ->
            when (e) {
                is Entry.Banyan -> {
                    people.setStarred(e.row.person.id, on)
                    sync.star(e.row.person.id, on)
                }
                is Entry.Phone -> sync.starContact(e.contact.key, on)
            }
        }
    }

    /** Deletes everyone picked from Banyan and from the phone's Contacts. */
    fun deletePicked() = act { all ->
        all.forEach { e ->
            when (e) {
                is Entry.Banyan -> {
                    sync.deleting(e.row.person.id)
                    people.delete(e.row.person.id)
                    photos.delete(e.row.person.photoPath)
                }
                is Entry.Phone -> sync.deleteContact(e.contact.key)
            }
        }
    }

    private fun act(block: suspend (Collection<Entry>) -> Unit) {
        val all = picked.value.orEmpty().values
        picked.value = null
        viewModelScope.launch { block(all) }
    }
}

/** The People tab, or full-screen search for picking someone on the tree when [onBack] is set. */
@Composable
fun PeopleScreen(
    onOpen: (String) -> Unit,
    onAdd: (tagId: String?) -> Unit,
    onBack: (() -> Unit)? = null,
    viewModel: PeopleViewModel = hiltViewModel()
) {
    if (onBack != null) LaunchedEffect(Unit) { viewModel.pickOnly() }
    val live by viewModel.state.collectAsStateWithLifecycle()
    // The tab opens on its last list while this visit's loads, so it fades in filled instead of filling mid-fade.
    val state = if (!live.loaded && onBack == null) PeopleViewModel.lastTab ?: live else live
    val askContacts = rememberPermissionAsk(Manifest.permission.READ_CONTACTS) { if (it) viewModel.contactsAllowed() }
    var filtering by remember { mutableStateOf(false) }
    var grouping by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    // Starring or deleting phone contacts needs Android's leave to change them; asked the first time.
    var afterWrite by remember { mutableStateOf<(() -> Unit)?>(null) }
    val askWrite = rememberPermissionAsk(Manifest.permission.WRITE_CONTACTS) { ok ->
        if (ok) afterWrite?.invoke()
        afterWrite = null
    }
    fun onPhone(action: () -> Unit) {
        if (viewModel.needsWrite()) {
            afterWrite = action
            askWrite()
        } else {
            action()
        }
    }
    val bar = LocalBarHidden.current
    LaunchedEffect(state.selecting) { bar.value = state.selecting }
    DisposableEffect(Unit) { onDispose { bar.value = false } }
    PeopleContent(
        state,
        PeopleActions(
            onQuery = viewModel::setQuery,
            onSearch = { if (onBack != null && !it) onBack() else viewModel.search(it) },
            onOpen = onOpen,
            onAdd = { onAdd(state.tagFilter) },
            onFilter = { filtering = true },
            onAskContacts = askContacts,
            onSelect = viewModel::toggle,
            onSelectAll = viewModel::toggleAll,
            onClearSelection = viewModel::clearSelection,
            onGroupPicked = { grouping = true },
            onStarPicked = { onPhone(viewModel::starPicked) },
            onDeletePicked = { deleting = true }
        ),
        pick = onBack != null
    )
    if (filtering) FilterSheet(state, viewModel::toggleTag, viewModel::showPhone) { filtering = false }
    if (grouping) {
        AddToGroupSheet(state.selected.size, state.tags.sortedBy { it.name.lowercase() }, viewModel::createGroup, { grouping = false }) {
            viewModel.addPickedTo(it)
            grouping = false
        }
    }
    if (deleting) {
        val n = state.selected.size
        AlertDialog(
            onDismissRequest = { deleting = false },
            title = { Text(if (n == 1) "Delete 1 person?" else "Delete $n people?") },
            text = { Text("They'll be deleted from Banyan and from your phone's Contacts. You can't undo it.") },
            confirmButton = {
                TextButton({
                    deleting = false
                    onPhone(viewModel::deletePicked)
                }) { Text("Delete") }
            },
            dismissButton = { TextButton({ deleting = false }) { Text("Cancel") } }
        )
    }
}

@Immutable
class PeopleActions(
    val onQuery: (String) -> Unit,
    val onSearch: (Boolean) -> Unit,
    val onOpen: (String) -> Unit,
    val onAdd: () -> Unit,
    val onFilter: () -> Unit,
    val onAskContacts: () -> Unit,
    val onSelect: (Entry) -> Unit = {},
    val onSelectAll: () -> Unit = {},
    val onClearSelection: () -> Unit = {},
    val onGroupPicked: () -> Unit = {},
    val onStarPicked: () -> Unit = {},
    val onDeletePicked: () -> Unit = {}
)

private val NewPersonIcon = strokeIcon("New person", "M14 8a4 4 0 1 1-8 0a4 4 0 1 1 8 0M2 21c1-4 4-6 8-6c2 0 3.5.5 5 1.5M19 14v6M16 17h6")
private val FilterIcon = strokeIcon("Filter", "M4 6h16M7 12h10M10 18h4")
private val ContactsBookIcon = strokeIcon(
    "Contacts",
    "M7 3h11a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2zM15.5 10a3 3 0 1 1-6 0a3 3 0 1 1 6 0" +
        "M9 17c1-2 2-3 3.5-3s2.5 1 3.5 3M3 8h4M3 16h4"
)

private const val STAR = "\u2605"

/** What the list shows, in order; [Letter] blocks are what the strip jumps to. */
private sealed interface Block {
    val key: String

    data object Header : Block {
        override val key = "header"
    }

    data class You(val me: Person) : Block {
        override val key = "you"
    }

    data class Letter(val letter: String) : Block {
        override val key = "L$letter"
    }

    /** One row of [letter]'s card; rows are separate list items so only the visible ones are built. */
    data class Item(val letter: String, val entry: Entry, val first: Boolean, val last: Boolean) : Block {
        override val key = "$letter/${entry.key}"
    }

    data object ContactsOff : Block {
        override val key = "contacts-off"
    }

    data class Empty(val text: String) : Block {
        override val key = "empty"
    }
}

private fun blocks(state: PeopleState, pick: Boolean) = buildList {
    if (!state.searching) add(Block.Header)
    if (!state.searching) state.me?.let { add(Block.You(it)) }
    fun section(letter: String, entries: List<Entry>) {
        if (entries.isEmpty()) return
        add(Block.Letter(letter))
        entries.forEachIndexed { i, e -> add(Block.Item(letter, e, i == 0, i == entries.lastIndex)) }
    }
    section(STAR, state.list.favourites)
    state.list.sections.forEach { section(it.letter, it.entries) }
    if (state.loaded && state.count == 0 && state.list.favourites.isEmpty()) {
        add(Block.Empty(if (state.searching || state.filtered) "No matches." else "No one here yet. Tap + to add someone."))
    }
    if (state.loaded && !state.contactsOn && !pick && !state.searching) add(Block.ContactsOff)
}

@Composable
fun PeopleContent(state: PeopleState, actions: PeopleActions, pick: Boolean = false) {
    val list = rememberLazyListState()
    val blocks = blocks(state, pick)
    val scope = rememberCoroutineScope()
    val selecting = state.selecting && !pick
    BackHandler(selecting && !state.searching) { actions.onClearSelection() }
    Box(Modifier.fillMaxSize().statusBarsPadding()) {
        Column(Modifier.fillMaxSize()) {
            if (state.searching) SearchField(state.query, actions)
            LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(bottom = if (selecting) 104.dp else 24.dp)) {
                items(blocks, key = { it.key }) { b ->
                    when (b) {
                        Block.Header -> if (selecting) {
                            SelectHeader(state, actions)
                        } else {
                            TabTitle("People") { Icons(state.filters, actions) }
                        }
                        is Block.You -> YouCard(b.me, enabled = !selecting) { actions.onOpen(b.me.id) }
                        is Block.Letter -> LetterLabel(b.letter)
                        is Block.Item -> PersonRow(b, actions, b.entry.key in state.selected, selecting, pick)
                        Block.ContactsOff -> ContactsOffRow(actions.onAskContacts)
                        is Block.Empty -> ComingLater(b.text)
                    }
                }
            }
        }
        if (!state.searching) {
            val show by remember { derivedStateOf { list.firstVisibleItemIndex > 0 } }
            if (selecting) {
                AnimatedVisibility(show, Modifier.align(Alignment.TopStart).padding(8.dp), enter = fadeIn(), exit = fadeOut()) {
                    FloatingPill { AllCircle(state.allSelected, "${state.selected.size}", actions.onSelectAll, inline = true) }
                }
            }
            AnimatedVisibility(show, Modifier.align(Alignment.TopEnd).padding(8.dp), enter = fadeIn(), exit = fadeOut()) {
                FloatingPill { if (selecting) SelectIcons(state.filters, actions) else Icons(state.filters, actions) }
            }
        }
        if (selecting) PickedBar(actions, state.selected.isNotEmpty(), Modifier.align(Alignment.BottomCenter))
        val letters = blocks.mapIndexedNotNull { i, b -> (b as? Block.Letter)?.let { it.letter to i } }.toMap()
        if (!state.searching && state.count >= 30) {
            LetterStrip(letters.keys, Modifier.align(Alignment.CenterEnd)) { l ->
                letters[l]?.let { scope.launch { list.scrollToItem(it) } }
            }
        }
    }
}

@Composable
private fun Icons(filters: Int, actions: PeopleActions) {
    IconButton(actions.onAdd) { Icon(NewPersonIcon, "Add person") }
    IconButton({ actions.onSearch(true) }) { Icon(Icons.Default.Search, "Search people") }
    FilterButton(filters, actions.onFilter)
}

@Composable
private fun FloatingPill(content: @Composable () -> Unit) = Surface(
    shape = CircleShape,
    color = MaterialTheme.colorScheme.surfaceContainer,
    border = LocalContrast.current.cardBorder ?: BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    shadowElevation = 3.dp
) { Row(verticalAlignment = Alignment.CenterVertically) { content() } }

@Composable
private fun FilterButton(filters: Int, onClick: () -> Unit) = IconButton(onClick) {
    BadgedBox({ if (filters > 0) Badge { Text("$filters") } }) {
        Icon(FilterIcon, if (filters > 0) "Filter, $filters on" else "Filter")
    }
}

/** The select-mode header: an "All" circle, the count, then Cancel, search and filter. */
@Composable
private fun SelectHeader(state: PeopleState, actions: PeopleActions) {
    Row(
        Modifier.fillMaxWidth().padding(start = 8.dp, end = 4.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AllCircle(state.allSelected, "All", actions.onSelectAll)
        Text(
            if (state.selected.isEmpty()) "Select people" else "${state.selected.size} selected",
            Modifier.weight(1f).padding(start = 8.dp),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        SelectIcons(state.filters, actions)
    }
}

@Composable
private fun SelectIcons(filters: Int, actions: PeopleActions) {
    TextButton(actions.onClearSelection) { Text("Cancel") }
    IconButton({ actions.onSearch(true) }) { Icon(Icons.Default.Search, "Search people") }
    FilterButton(filters, actions.onFilter)
}

/** A circle that picks everyone shown, ticked once they all are, with [label] under it. */
@Composable
private fun AllCircle(all: Boolean, label: String, onClick: () -> Unit, inline: Boolean = false) {
    val modifier = Modifier
        .clip(RoundedCornerShape(12.dp))
        .toggleable(all, role = Role.Checkbox) { onClick() }
        .padding(horizontal = 10.dp, vertical = 4.dp)
    if (inline) {
        Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pick(all, 22.dp)
            Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        }
    } else {
        Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
            Pick(all, 22.dp)
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}

/** A tick in the accent fill when [on], else an empty ring. */
@Composable
private fun Pick(on: Boolean, size: Dp) {
    val fill = LocalContrast.current
    if (on) {
        Box(Modifier.size(size).clip(CircleShape).background(fill.accentFill), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.Check, null, Modifier.size(size * 0.6f), tint = fill.onAccentFill)
        }
    } else {
        Box(Modifier.size(size).border(2.dp, MaterialTheme.colorScheme.outline, CircleShape))
    }
}

/** What select mode can do with the picked people, floating over the list. */
@Composable
private fun PickedBar(actions: PeopleActions, any: Boolean, modifier: Modifier) {
    FloatingBar(modifier) {
        BarIcon(painterResource(R.drawable.ic_nav_groups), "Add to group", actions.onGroupPicked, enabled = any)
        BarIcon(rememberVectorPainter(StarIcon), "Favourite", actions.onStarPicked, enabled = any)
        val delete = rememberVectorPainter(Icons.Default.Delete)
        BarIcon(delete, "Delete", actions.onDeletePicked, enabled = any, tint = MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun SearchField(query: String, actions: PeopleActions) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    BackHandler { actions.onSearch(false) }
    Row(Modifier.padding(start = 4.dp, end = 16.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton({ actions.onSearch(false) }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
        OutlinedTextField(
            query,
            actions.onQuery,
            Modifier.weight(1f).focusRequester(focus),
            placeholder = { Text("Search people", maxLines = 1) },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            trailingIcon = { if (query.isNotEmpty()) IconButton({ actions.onQuery("") }) { Icon(Icons.Default.Clear, "Clear search") } },
            singleLine = true,
            shape = RoundedCornerShape(28.dp)
        )
    }
}

@Composable
private fun PeopleCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = LocalContrast.current.cardBorder,
        content = content
    )
}

@Composable
private fun YouCard(me: Person, enabled: Boolean = true, onClick: () -> Unit) {
    Column(Modifier.padding(bottom = 8.dp).alpha(if (enabled) 1f else 0.45f)) {
        PeopleCard {
            Row(
                Modifier.fillMaxWidth().clickable(enabled, onClick = onClick).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Avatar(me, 52.dp)
                Column {
                    Text(me.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Your profile", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun LetterLabel(letter: String) = Text(
    if (letter == STAR) "$STAR  Favourites" else letter,
    Modifier.padding(start = 28.dp, top = 12.dp, bottom = 6.dp),
    style = MaterialTheme.typography.labelLarge,
    fontWeight = FontWeight.SemiBold,
    color = MaterialTheme.colorScheme.primary
)

@Composable
private fun PersonRow(block: Block.Item, actions: PeopleActions, on: Boolean, selecting: Boolean, pick: Boolean) {
    val e = block.entry
    val tap = { if (selecting) actions.onSelect(e) else actions.onOpen(e.key) }
    val hold = if (pick) null else ({ actions.onSelect(e) })
    Box(Modifier.padding(start = 16.dp, end = 28.dp).cardSlice(block.first, block.last)) {
        when (e) {
            is Entry.Banyan -> PersonListItem(e.row, on, hold, tap)
            is Entry.Phone -> PhoneRow(e, on, hold, tap)
        }
    }
}

// This row's part of its section's card: the card's rounded rect, run past the row's top or bottom where the card goes
// on, and cut to the row. Rows stacked this way look like one card.
@Composable
private fun Modifier.cardSlice(first: Boolean, last: Boolean): Modifier {
    val fill = MaterialTheme.colorScheme.surfaceContainer
    val border = LocalContrast.current.cardBorder
    val corner = 12.dp
    val upper = if (first) corner else 0.dp
    val lower = if (last) corner else 0.dp
    return clip(RoundedCornerShape(upper, upper, lower, lower)).drawBehind {
        val r = corner.toPx()
        val top = if (first) 0f else -r
        val bottom = if (last) size.height else size.height + r
        drawRoundRect(fill, Offset(0f, top), Size(size.width, bottom - top), CornerRadius(r))
        border?.let {
            val w = it.width.toPx()
            val inset = Offset(w / 2, top + w / 2)
            drawRoundRect(it.brush, inset, Size(size.width - w, bottom - top - w), CornerRadius(r - w / 2), style = Stroke(w))
        }
    }
}

@Composable
private fun PhoneRow(entry: Entry.Phone, selected: Boolean, onLongClick: (() -> Unit)?, onClick: () -> Unit) {
    Row(
        Modifier.pickRow(selected, onLongClick, onClick).padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (selected) Pick(true, 44.dp) else ContactAvatar(entry.contact, 44.dp)
        Column(Modifier.weight(1f)) {
            Text(entry.contact.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            entry.mightBe?.let {
                Text(
                    "Might be ${it.displayName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ContactsOffRow(onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 28.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(ContactsBookIcon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Show your phone contacts here", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** ★, A to Z and #, drawn whole so it never jumps; dragging or tapping jumps to [letters] that have anyone. */
@Composable
private fun LetterStrip(letters: Set<String>, modifier: Modifier, onLetter: (String) -> Unit) {
    val all = remember { listOf(STAR) + ('A'..'Z').map(Char::toString) + "#" }
    var held by remember { mutableStateOf<String?>(null) }
    var height by remember { mutableIntStateOf(1) }
    var y by remember { mutableFloatStateOf(0f) }
    fun at(pos: Float) {
        y = pos.coerceIn(0f, height.toFloat())
        val l = all[(y / height * all.size).toInt().coerceIn(0, all.lastIndex)]
        if (l != held) {
            held = l
            if (l in letters) onLetter(l)
        }
    }
    Box(modifier) {
        Column(
            Modifier
                .align(Alignment.TopEnd)
                .width(24.dp)
                .onSizeChanged { height = it.height.coerceAtLeast(1) }
                .pointerInput(letters) {
                    detectVerticalDragGestures(
                        onDragStart = { at(it.y) },
                        onDragEnd = { held = null },
                        onDragCancel = { held = null }
                    ) { change, _ -> at(change.position.y) }
                }
                .pointerInput(letters) {
                    detectTapGestures(onPress = {
                        at(it.y)
                        tryAwaitRelease()
                        held = null
                    })
                },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            all.forEach {
                Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        held?.let { l ->
            val density = LocalDensity.current
            // Pinned to the strip's right edge so the bubble widening the box doesn't shift the letters.
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset { IntOffset(-with(density) { 40.dp.roundToPx() }, (y - with(density) { 28.dp.toPx() }).toInt()) }
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.tertiary),
                contentAlignment = Alignment.Center
            ) { Text(l, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onTertiary) }
        }
    }
}

private val SheetPadding = Modifier.navigationBarsPadding().padding(horizontal = 24.dp).padding(bottom = 16.dp)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun FilterSheet(state: PeopleState, onTag: (String) -> Unit, onPhone: (Boolean) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismiss) {
        Column(SheetPadding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Filter", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            val visible = state.tags.filter { it.parentTagId == null || it.parentTagId == state.tagFilter || it.id == state.tagFilter }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                visible.forEach { tag ->
                    FilterChip(
                        selected = tag.id == state.tagFilter,
                        onClick = { onTag(tag.id) },
                        label = { Text(tag.name) },
                        leadingIcon = { Box(Modifier.size(10.dp).clip(CircleShape).background(Color(tag.color))) }
                    )
                }
            }
            if (state.contactsOn) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Show phone contacts")
                        if (state.tagFilter != null) {
                            Text(
                                "Hidden while a group is picked",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(state.showPhone, onPhone)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Modifier.pickRow(selected: Boolean, onLongClick: (() -> Unit)?, onClick: () -> Unit) = fillMaxWidth()
    .background(if (selected) MaterialTheme.colorScheme.surfaceContainerHighest else Color.Transparent)
    .combinedClickable(onLongClick = onLongClick, onClick = onClick)

@Composable
private fun PersonListItem(row: PersonRow, selected: Boolean, onLongClick: (() -> Unit)?, onClick: () -> Unit) {
    val p = row.person
    Row(
        Modifier.pickRow(selected, onLongClick, onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (selected) {
            Pick(true, 44.dp)
        } else {
            Avatar(p, 44.dp, color = row.tags.firstOrNull()?.let { Color(it.color) } ?: MaterialTheme.colorScheme.secondary)
        }
        Column(Modifier.weight(1f)) {
            val muted = MaterialTheme.colorScheme.onSurfaceVariant
            val nickname = p.nicknames?.takeIf { p.firstName != null || p.lastName != null }
            Text(
                buildAnnotatedString {
                    append(p.displayName + if (p.isMe) " (you)" else "")
                    nickname?.let { withStyle(SpanStyle(color = muted)) { append(" ($it)") } }
                },
                style = MaterialTheme.typography.bodyLarge,
                color = if (p.isDeceased) muted else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val sub = listOfNotNull(row.lifeSpan, row.tags.joinToString { it.name }.ifBlank { null })
            if (sub.isNotEmpty()) {
                Text(
                    sub.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
