package io.github.advaithsrinivas05.banyan.ui.people

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.advaithsrinivas05.banyan.data.db.FAMILY_TAG_ID
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.Tag
import io.github.advaithsrinivas05.banyan.data.db.TagDao
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.data.repo.PhoneSync
import io.github.advaithsrinivas05.banyan.domain.MatchIndex
import io.github.advaithsrinivas05.banyan.ui.common.Avatar
import io.github.advaithsrinivas05.banyan.ui.common.ComingLater
import io.github.advaithsrinivas05.banyan.ui.common.ContactAvatar
import io.github.advaithsrinivas05.banyan.ui.common.StarIcon
import io.github.advaithsrinivas05.banyan.ui.common.TabTitle
import io.github.advaithsrinivas05.banyan.ui.common.displayName
import io.github.advaithsrinivas05.banyan.ui.common.lifeSpan
import io.github.advaithsrinivas05.banyan.ui.common.strokeIcon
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
    val loaded: Boolean = false
) {
    val count get() = list.sections.sumOf { it.entries.size }
    val filtered get() = tagFilter != null || !showPhone
}

private data class Filters(val query: String, val searching: Boolean, val tag: String?, val phone: Boolean, val banyanOnly: Boolean)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PeopleViewModel
@Inject
constructor(private val people: PersonRepository, tagDao: TagDao, private val sync: PhoneSync) : ViewModel() {
    private val filters = MutableStateFlow(Filters("", searching = false, tag = null, phone = true, banyanOnly = false))

    private val results = filters.map { it.query to it.tag }.distinctUntilChanged().flatMapLatest { (q, t) -> people.search(q, t) }

    private val phonebook = combine(sync.phoneContacts, sync.contactLinks, people.people()) { contacts, links, all ->
        val linked = links.associate { it.lookupKey to it.personId }
        val index = MatchIndex(sync.matchables())
        val byId = all.associateBy { it.id }
        val looks = contacts.filter { it.key !in linked }
            .mapNotNull { c -> index.match(c.name, listOfNotNull(c.number))?.let(byId::get)?.let { c.key to it } }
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
        combine(filters, rows, phonebook, people.me()) { f, (tags, found), book, me ->
            val (contacts, linked, looks) = book
            val on = sync.contactsOn()
            val phone = f.phone && f.tag == null && !f.banyanOnly
            val shown = if (phone) searchContacts(contacts, if (f.searching) f.query else "") else emptyList()
            val list = peopleList(found, shown, linked, looks, f.searching, phone)
            PeopleState(f.query, f.searching, f.tag, f.phone, tags, me, list, on, loaded = true)
        }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PeopleState())

    fun setQuery(q: String) = filters.update { it.copy(query = q) }

    fun search(on: Boolean) = filters.update { it.copy(searching = on, query = "") }

    /** Search over Banyan people only, for picking someone to jump to on the tree. */
    fun pickOnly() = filters.update { it.copy(searching = true, banyanOnly = true) }

    fun toggleTag(id: String) = filters.update { it.copy(tag = if (it.tag == id) null else id) }

    fun showPhone(on: Boolean) = filters.update { it.copy(phone = on) }

    fun clearFilter() = filters.update { it.copy(tag = null, phone = true) }

    fun contactsAllowed() = sync.turnOnContacts()

    /** Adds contact [key] to Banyan, in group [tagId] if given, and starred if [star]. */
    fun add(key: String, tagId: String?, star: Boolean = false) {
        viewModelScope.launch {
            val id = sync.importContact(key, tagId, null) ?: return@launch
            if (star) people.setStarred(id, true)
        }
    }

    fun link(personId: String, key: String) {
        viewModelScope.launch { sync.link(personId, key) }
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
    val state by viewModel.state.collectAsStateWithLifecycle()
    val askContacts = rememberPermissionAsk(Manifest.permission.READ_CONTACTS) { if (it) viewModel.contactsAllowed() }
    var filtering by remember { mutableStateOf(false) }
    var contact by remember { mutableStateOf<Entry.Phone?>(null) }
    PeopleContent(
        state,
        PeopleActions(
            onQuery = viewModel::setQuery,
            onSearch = { if (onBack != null && !it) onBack() else viewModel.search(it) },
            onOpen = onOpen,
            onAdd = { onAdd(state.tagFilter) },
            onFilter = { filtering = true },
            onClearFilter = viewModel::clearFilter,
            onContact = { contact = it },
            onAskContacts = askContacts
        ),
        pick = onBack != null
    )
    if (filtering) FilterSheet(state, viewModel::toggleTag, viewModel::showPhone) { filtering = false }
    contact?.let { c ->
        ContactSheet(
            c,
            state.tags.filter { it.parentTagId == null },
            onAdd = { tag, star -> viewModel.add(c.contact.key, tag, star) },
            onLink = { viewModel.link(it, c.contact.key) },
            onDismiss = { contact = null }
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
    val onClearFilter: () -> Unit,
    val onContact: (Entry.Phone) -> Unit,
    val onAskContacts: () -> Unit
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

    data object Filtered : Block {
        override val key = "filtered"
    }

    data class You(val me: Person) : Block {
        override val key = "you"
    }

    data class Letter(val letter: String, val entries: List<Entry>) : Block {
        override val key = "L$letter"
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
    if (state.filtered && !pick) add(Block.Filtered)
    if (!state.searching) state.me?.let { add(Block.You(it)) }
    if (state.list.favourites.isNotEmpty()) add(Block.Letter(STAR, state.list.favourites))
    state.list.sections.forEach { add(Block.Letter(it.letter, it.entries)) }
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
    Box(Modifier.fillMaxSize().statusBarsPadding()) {
        Column(Modifier.fillMaxSize()) {
            if (state.searching) SearchField(state.query, actions)
            LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(bottom = 24.dp)) {
                items(blocks, key = { it.key }) { b ->
                    when (b) {
                        Block.Header -> TabTitle("People") { Icons(state.filtered, actions) }
                        Block.Filtered -> {
                            val name = state.tags.firstOrNull { it.id == state.tagFilter }?.name ?: "No phone contacts"
                            AssistChip(
                                actions.onClearFilter,
                                { Text("Filtered: $name") },
                                Modifier.padding(horizontal = 16.dp),
                                trailingIcon = { Icon(Icons.Default.Clear, "Clear filter", Modifier.size(18.dp)) }
                            )
                        }
                        is Block.You -> YouCard(b.me) { actions.onOpen(b.me.id) }
                        is Block.Letter -> LetterCard(b, actions)
                        Block.ContactsOff -> ContactsOffRow(actions.onAskContacts)
                        is Block.Empty -> ComingLater(b.text)
                    }
                }
            }
        }
        if (!state.searching) {
            val show by remember { derivedStateOf { list.firstVisibleItemIndex > 0 } }
            AnimatedVisibility(show, Modifier.align(Alignment.TopEnd).padding(8.dp), enter = fadeIn(), exit = fadeOut()) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = LocalContrast.current.cardBorder ?: BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = 3.dp
                ) { Row { Icons(state.filtered, actions) } }
            }
        }
        val letters = blocks.mapIndexedNotNull { i, b -> (b as? Block.Letter)?.let { it.letter to i } }.toMap()
        if (!state.searching && state.count >= 30) {
            LetterStrip(letters.keys, Modifier.align(Alignment.CenterEnd)) { l ->
                letters[l]?.let { scope.launch { list.scrollToItem(it) } }
            }
        }
    }
}

@Composable
private fun Icons(filtered: Boolean, actions: PeopleActions) {
    IconButton(actions.onAdd) { Icon(NewPersonIcon, "Add person") }
    IconButton({ actions.onSearch(true) }) { Icon(Icons.Default.Search, "Search people") }
    IconButton(actions.onFilter) {
        BadgedBox({ if (filtered) Badge() }) { Icon(FilterIcon, "Filter") }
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
private fun YouCard(me: Person, onClick: () -> Unit) {
    Column(Modifier.padding(bottom = 8.dp)) {
        PeopleCard {
            Row(
                Modifier.fillMaxWidth().clickable(onClick = onClick).padding(16.dp),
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
private fun LetterCard(block: Block.Letter, actions: PeopleActions) {
    Column {
        Text(
            if (block.letter == STAR) "$STAR  Favourites" else block.letter,
            Modifier.padding(start = 28.dp, top = 12.dp, bottom = 6.dp),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
        PeopleCard {
            block.entries.forEach { e ->
                when (e) {
                    is Entry.Banyan -> PersonListItem(e.row) { actions.onOpen(e.row.person.id) }
                    is Entry.Phone -> PhoneRow(e) { actions.onContact(e) }
                }
            }
        }
    }
}

@Composable
private fun PhoneRow(entry: Entry.Phone, onClick: () -> Unit) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ContactAvatar(entry.contact, 44.dp, MaterialTheme.colorScheme.surfaceVariant, muted)
        Column(Modifier.weight(1f)) {
            Text(
                entry.contact.name,
                style = MaterialTheme.typography.bodyLarge,
                color = muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            entry.mightBe?.let {
                Text("Might be ${it.displayName}", style = MaterialTheme.typography.bodySmall, color = muted, maxLines = 1)
            }
        }
        OutlinedIconButton(onClick, Modifier.size(36.dp)) { Icon(Icons.Default.Add, "Add ${entry.contact.name}", Modifier.size(18.dp)) }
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
            Box(
                Modifier
                    .offset { IntOffset(-with(density) { 72.dp.roundToPx() }, (y - with(density) { 28.dp.toPx() }).toInt()) }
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

/** A phone contact nobody is linked to: add them to Banyan in a group, star them, or open them in Contacts. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ContactSheet(
    entry: Entry.Phone,
    groups: List<Tag>,
    onAdd: (tagId: String?, star: Boolean) -> Unit,
    onLink: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val c = entry.contact
    val context = LocalContext.current
    var group by remember { mutableStateOf<String?>(null) }
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    fun done(action: () -> Unit) {
        action()
        scope.launch { sheet.hide() }.invokeOnCompletion { onDismiss() }
    }
    ModalBottomSheet(onDismiss, sheetState = sheet) {
        Column(SheetPadding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                ContactAvatar(c, 52.dp)
                Column {
                    Text(c.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    c.number?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
            entry.mightBe?.let { p ->
                OutlinedButton({ done { onLink(p.id) } }, Modifier.fillMaxWidth()) { Text("Link to ${p.displayName}") }
            }
            Text("Add to Banyan as", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val family = groups.filter { it.id == FAMILY_TAG_ID }
                (family + (groups - family.toSet())).forEach { tag ->
                    FilterChip(tag.id == group, { group = tag.id }, { Text(tag.name) })
                }
                FilterChip(group == null, { group = null }, { Text("No group") })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Button({ done { onAdd(group, false) } }) { Text("Add") }
                OutlinedButton({ done { onAdd(null, true) } }) {
                    Icon(StarIcon, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Star")
                }
                Spacer(Modifier.weight(1f))
                TextButton({
                    try {
                        val uri = Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_LOOKUP_URI, c.key)
                        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                    } catch (_: ActivityNotFoundException) {
                    }
                }) { Text("Open in Contacts") }
            }
        }
    }
}

@Composable
fun PersonListItem(row: PersonRow, onClick: () -> Unit) {
    val p = row.person
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Avatar(p, 44.dp, color = row.tags.firstOrNull()?.let { Color(it.color) } ?: MaterialTheme.colorScheme.secondary)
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
