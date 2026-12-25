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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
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
import io.github.advaithsrinivas05.banyan.domain.DateType
import io.github.advaithsrinivas05.banyan.domain.MatchIndex
import io.github.advaithsrinivas05.banyan.domain.upcoming
import io.github.advaithsrinivas05.banyan.ui.common.Avatar
import io.github.advaithsrinivas05.banyan.ui.common.BannerButton
import io.github.advaithsrinivas05.banyan.ui.common.BannerHeight
import io.github.advaithsrinivas05.banyan.ui.common.BannerOverhang
import io.github.advaithsrinivas05.banyan.ui.common.BannerSearch
import io.github.advaithsrinivas05.banyan.ui.common.BarIcon
import io.github.advaithsrinivas05.banyan.ui.common.ComingLater
import io.github.advaithsrinivas05.banyan.ui.common.ContactAvatar
import io.github.advaithsrinivas05.banyan.ui.common.FloatingBar
import io.github.advaithsrinivas05.banyan.ui.common.LocalBarHidden
import io.github.advaithsrinivas05.banyan.ui.common.PeopleSearchField
import io.github.advaithsrinivas05.banyan.ui.common.StarIcon
import io.github.advaithsrinivas05.banyan.ui.common.TabBanner
import io.github.advaithsrinivas05.banyan.ui.common.displayName
import io.github.advaithsrinivas05.banyan.ui.common.lifeSpan
import io.github.advaithsrinivas05.banyan.ui.common.strokeIcon
import io.github.advaithsrinivas05.banyan.ui.common.yearlyDates
import io.github.advaithsrinivas05.banyan.ui.groups.AddToGroupSheet
import io.github.advaithsrinivas05.banyan.ui.groups.GroupFilterSheet
import io.github.advaithsrinivas05.banyan.ui.groups.groupOrder
import io.github.advaithsrinivas05.banyan.ui.groups.peopleCount
import io.github.advaithsrinivas05.banyan.ui.groups.togglePicked
import io.github.advaithsrinivas05.banyan.ui.settings.rememberPermissionAsk
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import io.github.advaithsrinivas05.banyan.ui.theme.accentButtonColors
import io.github.advaithsrinivas05.banyan.ui.theme.pageTopAppBarColors
import io.github.advaithsrinivas05.banyan.ui.touch.LogFlow
import io.github.advaithsrinivas05.banyan.ui.touch.LogIcon
import io.github.advaithsrinivas05.banyan.ui.touch.Logging
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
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
    /** The groups picked to show people in; none is everyone. */
    val groups: Set<String> = emptySet(),
    val showPhone: Boolean = true,
    /** Every group, in the order they're listed everywhere. */
    val tags: List<Tag> = emptyList(),
    val me: Person? = null,
    val myTags: List<Tag> = emptyList(),
    val list: PeopleList = PeopleList(emptyList(), emptyList()),
    val contactsOn: Boolean = false,
    val loaded: Boolean = false,
    val selected: Set<String> = emptySet(),
    val allSelected: Boolean = false,
    val selectMode: Boolean = false,
    val locked: Set<String> = emptySet(),
    val scope: Scope? = null,
    /** Birthdays of the people listed, today and in the next six days. */
    val birthdays: Int = 0,
    /** How many people are in each group, its sub-groups included. */
    val sizes: Map<String, Int> = emptyMap()
) {
    val selecting get() = selectMode || selected.isNotEmpty()
    val count get() = list.sections.sumOf { it.entries.size }
    val filters get() = groups.size + if (showPhone) 0 else 1
    val filtered get() = filters > 0
}

/**
 * Picking for a sub-group of [parent]: [inParent] narrows the list to its people, [family] is the parent's and its
 * sub-groups' ids, and the counts are what each side of the switch shows.
 */
data class Scope(val parent: Tag, val family: Set<String>, val inParent: Boolean, val inCount: Int, val allCount: Int) {
    /** Whether [e] isn't in the parent group yet, so picking them adds them to it too. */
    fun outside(e: Entry) = e is Entry.Phone || e is Entry.Banyan && e.row.tags.none { it.id in family }
}

/** [except] is left out of the list; members of [group] show ticked and locked. */
private data class Filters(
    val query: String = "",
    val searching: Boolean = false,
    val groups: Set<String> = emptySet(),
    val phone: Boolean = true,
    val banyanOnly: Boolean = false,
    val except: String? = null,
    val group: String? = null,
    // Picking for a sub-group: only the parent group's people, until widened to everyone.
    val inParent: Boolean = true,
    // Only these people, when set: the tree's search lists who is on the tree.
    val only: Set<String>? = null
)

/** The people found, with every group, its size and which are [picked]; one deleted while it was picked no longer is. */
private class Found(
    val rows: List<PersonRow>,
    val tags: List<Tag>,
    val picked: Set<String>,
    val sizes: Map<String, Int>,
    val birthdays: Int
)

/** What the list is open for, when it isn't the People tab. */
sealed interface PeoplePick {
    /** The tree's search: the people on the tree, [onTree] (everyone in Banyan when not known), to glide to. */
    data class Find(val onTree: Set<String>?) : PeoplePick

    /**
     * One person or phone contact, leaving out [except]; [title] heads the page. With [banyanOnly], Banyan people
     * only and no adding someone new.
     */
    data class One(val title: String, val except: String? = null, val banyanOnly: Boolean = false) : PeoplePick

    /** Several people in Banyan, starting with [ticked] and leaving out [except]; [button] is its label for how many. */
    data class Many(val title: String, val button: (Int) -> String, val ticked: List<String> = emptyList(), val except: String? = null) :
        PeoplePick

    /** People to add to group [tagId]; its members show ticked and can't be unticked. [withMe] starts with you ticked. */
    data class Group(val tagId: String, val withMe: Boolean = false) : PeoplePick
}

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

    private val filters = MutableStateFlow(Filters())

    private val results = filters.map { it.query }.distinctUntilChanged().flatMapLatest { people.search(it) }

    private val phonebook = combine(sync.phoneContacts, sync.contactLinks, people.people()) { contacts, links, all ->
        val linked = links.associate { it.lookupKey to it.personId }
        val index = MatchIndex(sync.matchables())
        val byId = all.associateBy { it.id }
        val looks = contacts.filter { it.key !in linked }
            .mapNotNull { c -> index.byName(c.name)?.let(byId::get)?.let { c.key to it } }
            .toMap()
        Triple(contacts, linked, looks)
    }.flowOn(Dispatchers.Default)

    private val groups = filters.map { it.groups }.distinctUntilChanged()

    private val rows =
        combine(results, tagDao.observeAll(), people.personTags(), people.dates(), groups) { all, tags, links, dates, groups ->
            val order = groupOrder(tags, links)
            val tagsOf = links.groupBy({ it.personId }, { it.tagId })
            val inTag = links.groupBy({ it.tagId }, { it.personId })
            val members = tags.associate { t ->
                t.id to (tags.filter { it.parentTagId == t.id } + t).flatMapTo(HashSet()) { inTag[it.id].orEmpty() }
            }
            val picked = groups.filterTo(HashSet()) { it in members }
            val found = if (picked.isEmpty()) all else all.filter { p -> picked.any { p.id in members.getValue(it) } }
            val datesOf = dates.groupBy { it.personId }
            val birthdays = upcoming(yearlyDates(found.filterNot { it.isMe }, dates), LocalDate.now(), 6)
                .count { it.type == DateType.BIRTHDAY && !it.remembering }
            val rows = found.map { p ->
                val mine = tagsOf[p.id].orEmpty()
                PersonRow(p, order.filter { it.id in mine }, lifeSpan(p, datesOf[p.id].orEmpty()))
            }
            Found(rows, order, picked, members.mapValues { it.value.size }, birthdays)
        }

    val state =
        combine(filters, rows, phonebook, people.me(), picked) { f, found, book, me, sel ->
            val tags = found.tags
            val (contacts, linked, looks) = book
            val on = sync.contactsOn()
            val phone = f.phone && found.picked.isEmpty() && !f.banyanOnly
            val shown = if (phone) searchContacts(contacts, if (f.searching) f.query else "") else emptyList()
            val rows = found.rows.filter { r -> r.person.id != f.except && f.only?.contains(r.person.id) != false }
            val parent = tags.firstOrNull { it.id == f.group }?.parentTagId?.let { id -> tags.firstOrNull { it.id == id } }
            var scope: Scope? = null
            val list = if (parent == null) {
                peopleList(rows, shown, linked, looks, f.searching, phone)
            } else {
                val family = tags.filter { it.id == parent.id || it.parentTagId == parent.id }.mapTo(HashSet()) { it.id }
                val (inside, out) = rows.partition { r -> r.tags.any { it.id in family } }
                val others = if (phone) contacts.count { it.key !in linked && it.key !in looks } else 0
                scope = Scope(parent, family, f.inParent, inside.count { !it.person.isMe }, rows.count { !it.person.isMe } + others)
                when {
                    // Search reaches past the parent group, with those outside it in a section of their own.
                    f.searching && f.query.isNotBlank() -> {
                        val mine = peopleList(inside, emptyList(), linked, looks, true, false)
                        val rest = peopleList(out, shown, linked, looks, true, phone).sections.flatMap { it.entries }
                        if (rest.isEmpty()) mine else mine.copy(sections = mine.sections + Section("Not in ${parent.name} yet", rest))
                    }
                    f.inParent -> peopleList(inside, emptyList(), linked, looks, f.searching, false)
                    else -> peopleList(rows, shown, linked, looks, f.searching, phone)
                }
            }
            val locked = if (f.group ==
                null
            ) {
                emptySet()
            } else {
                rows.filter { r -> r.tags.any { it.id == f.group } }.mapTo(HashSet()) { it.person.id }
            }
            val all = pickable(list).map { it.key } - locked
            PeopleState(
                f.query,
                f.searching,
                found.picked,
                f.phone,
                tags,
                me?.takeIf { it.id != f.except && f.only?.contains(it.id) != false },
                rows.firstOrNull { it.person.isMe }?.tags.orEmpty(),
                list,
                on,
                loaded = true,
                selected = sel?.keys.orEmpty(),
                allSelected = all.isNotEmpty() && sel.orEmpty().keys.containsAll(all),
                selectMode = sel != null,
                locked = locked,
                scope = scope,
                birthdays = found.birthdays,
                sizes = found.sizes
            ).also {
                if (f == Filters() && sel == null) lastTab = it
            }
        }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PeopleState())

    fun setQuery(q: String) = filters.update { it.copy(query = q) }

    companion object {
        /** The People tab as last shown with no search, filter or picks. */
        @Volatile
        var lastTab: PeopleState? = null
    }

    fun search(on: Boolean) = filters.update { it.copy(searching = on, query = "") }

    /** Starts a fresh list of Banyan people, only [only] when given, for picking someone to jump to on the tree. */
    fun pickFrom(only: Set<String>?) {
        filters.value = Filters(banyanOnly = true, only = only)
        picked.value = null
    }

    /** Starts a fresh list for picking one person, leaving out [except]; Banyan people only with [banyanOnly]. */
    fun pickOne(except: String?, banyanOnly: Boolean = false) {
        filters.value = Filters(except = except, banyanOnly = banyanOnly)
        picked.value = null
    }

    /** Starts a fresh list of Banyan people for picking several, with [ticked] already picked and [except] left out. */
    fun pickMany(ticked: List<String>, except: String?) {
        filters.value = Filters(except = except, banyanOnly = true)
        picked.value = emptyMap()
        if (ticked.isEmpty()) return
        viewModelScope.launch {
            val rows = rows.first().rows.associateBy { it.person.id }
            val was = ticked.mapNotNull { rows[it] }.map(Entry::Banyan).associateBy { it.key }
            picked.update { it?.plus(was) }
        }
    }

    /** Opens select mode for adding people to group [tagId], with you already ticked when [withMe]. */
    fun pickFor(tagId: String, withMe: Boolean = false) {
        filters.update { it.copy(group = tagId) }
        if (picked.value != null) return
        picked.value = emptyMap()
        if (!withMe) return
        viewModelScope.launch {
            val me = rows.first().rows.firstOrNull { it.person.isMe }?.let(Entry::Banyan) ?: return@launch
            picked.update { it?.plus(me.key to me) }
        }
    }

    /** Narrows a sub-group's picker to its parent group's people, or widens it to everyone. */
    fun inParent(on: Boolean) = filters.update { it.copy(inParent = on) }

    fun toggleGroup(id: String) = filters.update { it.copy(groups = togglePicked(it.groups, id, state.value.tags)) }

    fun clearGroups() = filters.update { it.copy(groups = emptySet()) }

    fun showPhone(on: Boolean) = filters.update { it.copy(phone = on) }

    fun contactsAllowed() = sync.turnOnContacts()

    fun toggle(e: Entry) = picked.update {
        val sel = it.orEmpty()
        if (e.key in sel) sel - e.key else sel + (e.key to e)
    }

    /** Picks everyone shown, or nobody when everyone shown is already picked. */
    fun toggleAll() {
        val shown = pickable(state.value.list).filter { it.key !in state.value.locked }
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

    /**
     * Adds everyone picked to [groups], then calls [onDone]; phone contacts are saved into Banyan first. Picking for a
     * sub-group, those not in its parent group yet join that too.
     */
    fun addPickedTo(groups: Set<String>, onDone: () -> Unit = {}) {
        val scope = state.value.scope
        act(onDone) { all ->
            val rows = all.mapNotNull { e ->
                val id = when (e) {
                    is Entry.Banyan -> e.row.person.id
                    is Entry.Phone -> sync.importContact(e.contact.key, null, null)
                }
                id?.let { it to (scope?.outside(e) == true) }
            }
            groups.forEach { g -> tagDao.addMembers(rows.map { PersonTag(it.first, g) }) }
            scope?.let { s -> tagDao.addMembers(rows.filter { it.second }.map { PersonTag(it.first, s.parent.id) }) }
        }
    }

    /** Leaves select mode and gives [onReady] everyone picked; phone contacts are saved into Banyan first. */
    fun takePicked(onReady: (List<String>) -> Unit) {
        val ids = mutableListOf<String>()
        act({ if (ids.isNotEmpty()) onReady(ids) }) { all ->
            all.mapNotNullTo(ids) { e ->
                when (e) {
                    is Entry.Banyan -> e.row.person.id
                    is Entry.Phone -> sync.importContact(e.contact.key, null, null)
                }
            }
        }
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

    private fun act(onDone: () -> Unit = {}, block: suspend (Collection<Entry>) -> Unit) {
        val all = picked.value.orEmpty().values
        picked.value = null
        viewModelScope.launch {
            block(all)
            onDone()
        }
    }
}

/**
 * The People tab, or the same list opened to [pick] from, which [onBack] closes. [onPick] gets the one
 * picked, or [onPickMany] everyone's ids.
 */
@Composable
fun PeopleScreen(
    onOpen: (String) -> Unit,
    onAdd: (tagId: String?) -> Unit,
    onBack: () -> Unit = {},
    pick: PeoplePick? = null,
    onPick: (Entry) -> Unit = {},
    onBanner: (Boolean) -> Unit = {},
    onPickMany: (List<String>) -> Unit = {},
    viewModel: PeopleViewModel = hiltViewModel()
) {
    LaunchedEffect(Unit) {
        when (pick) {
            is PeoplePick.Find -> viewModel.pickFrom(pick.onTree)
            is PeoplePick.One -> viewModel.pickOne(pick.except, pick.banyanOnly)
            is PeoplePick.Many -> viewModel.pickMany(pick.ticked, pick.except)
            is PeoplePick.Group -> viewModel.pickFor(pick.tagId, pick.withMe)
            null -> Unit
        }
    }
    val live by viewModel.state.collectAsStateWithLifecycle()
    // The tab opens on its last list while this visit's loads, so it fades in filled instead of filling mid-fade.
    val state = if (!live.loaded && pick == null) PeopleViewModel.lastTab ?: live else live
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
    if (pick == null) {
        val bar = LocalBarHidden.current
        LaunchedEffect(state.selecting) { bar.value = state.selecting }
        DisposableEffect(Unit) { onDispose { bar.value = false } }
    }
    val logging = remember { Logging() }
    val snackbar = remember { SnackbarHostState() }
    PeopleContent(
        state,
        PeopleActions(
            onQuery = viewModel::setQuery,
            onSearch = viewModel::search,
            onOpen = onOpen,
            onAdd = { onAdd(state.groups.singleOrNull()) },
            onFilter = { filtering = true },
            onAskContacts = askContacts,
            onSelect = if (pick is PeoplePick.One) onPick else viewModel::toggle,
            onSelectAll = viewModel::toggleAll,
            onClearSelection = if (pick is PeoplePick.Group || pick is PeoplePick.Many) onBack else viewModel::clearSelection,
            onGroupPicked = when (pick) {
                is PeoplePick.Group -> ({ viewModel.addPickedTo(setOf(pick.tagId), onBack) })
                is PeoplePick.Many -> ({ onPickMany(state.selected.toList()) })
                else -> ({ grouping = true })
            },
            onLogPicked = { viewModel.takePicked(logging::log) },
            onStarPicked = { onPhone(viewModel::starPicked) },
            onDeletePicked = { deleting = true },
            onBack = onBack,
            onInParent = viewModel::inParent,
            onGroup = viewModel::toggleGroup,
            onClearGroups = viewModel::clearGroups
        ),
        pick = pick,
        onBanner = onBanner
    )
    if (pick == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) { SnackbarHost(snackbar) }
        LogFlow(logging, snackbar)
    }
    if (filtering) FilterSheet(state, viewModel::toggleGroup, viewModel::clearGroups, viewModel::showPhone) { filtering = false }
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
    val onLogPicked: () -> Unit = {},
    val onStarPicked: () -> Unit = {},
    val onDeletePicked: () -> Unit = {},
    val onBack: () -> Unit = {},
    val onInParent: (Boolean) -> Unit = {},
    val onGroup: (String) -> Unit = {},
    val onClearGroups: () -> Unit = {}
)

internal val NewPersonIcon = strokeIcon("New person", "M14 8a4 4 0 1 1-8 0a4 4 0 1 1 8 0M2 21c1-4 4-6 8-6c2 0 3.5.5 5 1.5M19 14v6M16 17h6")
private val FilterIcon = strokeIcon("Filter", "M4 6h16M7 12h10M10 18h4")
private val ContactsBookIcon = strokeIcon(
    "Contacts",
    "M7 3h11a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2zM15.5 10a3 3 0 1 1-6 0a3 3 0 1 1 6 0" +
        "M9 17c1-2 2-3 3.5-3s2.5 1 3.5 3M3 8h4M3 16h4"
)

/** The space between the banner and the first row. */
private val BannerGap = 12.dp

private const val STAR = "\u2605"

/** What the list shows, in order; [Letter] blocks are what the strip jumps to. */
private sealed interface Block {
    val key: String

    data object Header : Block {
        override val key = "header"
    }

    data object Groups : Block {
        override val key = "groups"
    }

    data class Widen(val scope: Scope) : Block {
        override val key = "switch"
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

private fun blocks(state: PeopleState, pick: PeoplePick?) = buildList {
    if (!state.searching) add(Block.Header)
    if (!state.searching && state.groups.isNotEmpty()) add(Block.Groups)
    if (!state.searching) state.scope?.let { add(Block.Widen(it)) }
    // Adding to a group, you stay on top even while only the parent group's people are listed.
    if (!state.searching && (pick is PeoplePick.Group || state.scope?.inParent != true)) state.me?.let { add(Block.You(it)) }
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
    val phone = pick !is PeoplePick.Find && pick !is PeoplePick.Many
    if (state.loaded && !state.contactsOn && phone && !state.searching) add(Block.ContactsOff)
}

@Composable
fun PeopleContent(state: PeopleState, actions: PeopleActions, pick: PeoplePick? = null, onBanner: (Boolean) -> Unit = {}) {
    val list = rememberLazyListState()
    val blocks = blocks(state, pick)
    val scope = rememberCoroutineScope()
    // Adding to a group and picking several are select mode throughout, even for the moment before leaving.
    val selecting = state.selecting && pick !is PeoplePick.Find || pick is PeoplePick.Group || pick is PeoplePick.Many
    val group = (pick as? PeoplePick.Group)?.let { g -> state.tags.firstOrNull { it.id == g.tagId }?.name.orEmpty() }
    // The tree's search and a Banyan-only pick choose among people who exist, so there's nobody to add.
    val canAdd = pick == null || pick is PeoplePick.One && !pick.banyanOnly
    BackHandler(selecting && !state.searching) { actions.onClearSelection() }
    // The tab has Home's banner and a picking page a plain header. Both scroll away with the list, leaving their icons floating.
    val banner = pick == null && !state.searching
    val density = LocalDensity.current
    val status = WindowInsets.statusBars.getTop(density)
    // Once the banner's bottom edge is up past the status bar, the rows are what's under the clock.
    val past by remember(density, status) {
        val below = with(density) { (BannerOverhang + BannerGap).roundToPx() }
        derivedStateOf {
            val first = list.layoutInfo.visibleItemsInfo.firstOrNull()
            list.firstVisibleItemIndex > 0 || first != null && first.offset + first.size - below < status
        }
    }
    LaunchedEffect(banner && !past) { onBanner(banner && !past) }
    Box(if (banner) Modifier.fillMaxSize() else Modifier.fillMaxSize().statusBarsPadding()) {
        Column(Modifier.fillMaxSize()) {
            if (state.searching) SearchField(state.query, actions)
            if (state.searching && selecting) {
                Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    AllCircle(state.allSelected, "All", actions.onSelectAll, inline = true)
                    Text(
                        "${state.selected.size} selected",
                        Modifier.weight(1f).padding(start = 8.dp),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    TextButton(actions.onClearSelection) { Text("Cancel") }
                }
            }
            LazyColumn(
                Modifier.fillMaxSize(),
                state = list,
                contentPadding = PaddingValues(bottom = if (selecting) 104.dp else 24.dp)
            ) {
                items(blocks, key = { it.key }) { b ->
                    when (b) {
                        Block.Header -> when {
                            banner -> Column(Modifier.padding(bottom = BannerGap)) { PeopleBanner(state, actions) }
                            selecting -> {
                                val title = (pick as? PeoplePick.Many)?.title ?: group?.let { "Add to $it" }
                                SelectHeader(state, actions, title ?: "Select people")
                            }
                            pick is PeoplePick.One -> PickTitle(pick.title, actions) { Icons(state.filters, actions, canAdd) }
                            else -> PickTitle("Find in tree", actions) { Icons(state.filters, actions, canAdd) }
                        }
                        Block.Groups -> PickedGroups(state, actions)
                        is Block.Widen -> ScopeSwitch(b.scope, actions.onInParent)
                        is Block.You -> {
                            val you = Entry.Banyan(PersonRow(b.me, state.myTags))
                            val locked = you.key in state.locked
                            val on = group != null && (you.key in state.selected || locked)
                            val note = when {
                                group == null -> "Your profile"
                                locked -> "Already in $group"
                                on && state.scope?.outside(you) == true -> "Joins ${state.scope.parent.name} too"
                                else -> "You"
                            }
                            YouCard(b.me, note, on, enabled = if (group != null) !locked else !selecting) {
                                if (pick is PeoplePick.One || group != null) actions.onSelect(you) else actions.onOpen(b.me.id)
                            }
                        }
                        is Block.Letter -> LetterLabel(b.letter)
                        is Block.Item -> {
                            val locked = b.entry.key in state.locked
                            val on = b.entry.key in state.selected || locked
                            PersonRow(
                                b,
                                actions,
                                on,
                                selecting || pick is PeoplePick.One,
                                pick != null,
                                locked,
                                state.scope?.takeIf { on && !locked && it.outside(b.entry) }?.let { "Joins ${it.parent.name} too" }
                            )
                        }
                        Block.ContactsOff -> ContactsOffRow(actions.onAskContacts)
                        is Block.Empty -> ComingLater(b.text)
                    }
                }
            }
        }
        if (banner && past) {
            // The same page colour as the list's, so the clock reads over the rows.
            Box(
                Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars)
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.9f))
            )
        }
        if (!state.searching) {
            val edge = if (banner) Modifier.statusBarsPadding().padding(8.dp) else Modifier.padding(8.dp)
            val show by remember { derivedStateOf { list.firstVisibleItemIndex > 0 } }
            if (selecting) {
                AnimatedVisibility(show, Modifier.align(Alignment.TopStart).then(edge), enter = fadeIn(), exit = fadeOut()) {
                    FloatingPill { AllCircle(state.allSelected, "${state.selected.size}", actions.onSelectAll, inline = true) }
                }
            }
            AnimatedVisibility(show, Modifier.align(Alignment.TopEnd).then(edge), enter = fadeIn(), exit = fadeOut()) {
                FloatingPill { if (selecting) SelectIcons(state.filters, actions) else Icons(state.filters, actions, canAdd) }
            }
        }
        if (group != null || pick is PeoplePick.Many) {
            val n = state.selected.size
            val label = (pick as? PeoplePick.Many)?.button?.invoke(n) ?: if (n == 1) "Add 1 person" else "Add $n people"
            AddBar(label, n > 0, actions.onGroupPicked, Modifier.align(Alignment.BottomCenter))
        } else if (selecting) {
            PickedBar(actions, state.selected.isNotEmpty(), Modifier.align(Alignment.BottomCenter))
        }
        val letters = blocks.mapIndexedNotNull { i, b -> (b as? Block.Letter)?.let { it.letter to i } }.toMap()
        if (!state.searching && state.count >= 30) {
            // Room for the floating pills over the letter jumped to.
            val clear = if (banner) status + with(density) { 56.dp.roundToPx() } else 0
            val top = if (banner) Modifier.statusBarsPadding().padding(top = BannerHeight + BannerGap) else Modifier
            LetterStrip(letters.keys, Modifier.align(Alignment.CenterEnd).then(top)) { l ->
                letters[l]?.let { scope.launch { list.scrollToItem(it, -clear) } }
            }
        }
    }
}

/** The People tab's banner, at the top of the list. While picking people its words make way for the old select header. */
@Composable
private fun PeopleBanner(state: PeopleState, actions: PeopleActions) {
    val people = if (state.count == 0) "" else peopleCount(state.count)
    val birthdays = when (state.birthdays) {
        0 -> ""
        1 -> ", 1 birthday this week"
        else -> ", ${state.birthdays} birthdays this week"
    }
    TabBanner(
        "People",
        if (people.isEmpty()) "" else people + birthdays,
        select = if (!state.selecting) {
            null
        } else {
            {
                AllCircle(state.allSelected, "All", actions.onSelectAll)
                Text(
                    if (state.selected.isEmpty()) "Select people" else "${state.selected.size} selected",
                    Modifier.weight(1f).padding(start = 8.dp),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                TextButton(actions.onClearSelection, colors = ButtonDefaults.textButtonColors(contentColor = LocalContentColor.current)) {
                    Text("Cancel")
                }
            }
        },
        buttons = {
            FilterButton(state.filters, actions.onFilter)
            if (!state.selecting) BannerButton(rememberVectorPainter(NewPersonIcon), "Add person", actions.onAdd)
        }
    ) { BannerSearch("Search people", "Search people", { actions.onSearch(true) }, end = 104.dp) }
}

/** The groups the list is showing, each with a cross to drop it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PickedGroups(state: PeopleState, actions: PeopleActions) {
    FlowRow(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        state.tags.filter { it.id in state.groups }.forEach { g ->
            InputChip(
                true,
                { actions.onGroup(g.id) },
                { Text(g.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Box(Modifier.padding(start = 4.dp).size(10.dp).clip(CircleShape).background(Color(g.color))) },
                trailingIcon = { Icon(Icons.Default.Close, "Remove", Modifier.size(18.dp)) },
                shape = CircleShape
            )
        }
        TextButton(actions.onClearGroups) { Text("Clear") }
    }
}

@Composable
private fun Icons(filters: Int, actions: PeopleActions, add: Boolean = true) {
    if (add) IconButton(actions.onAdd) { Icon(NewPersonIcon, "Add person") }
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

/** The filter icon, with how many [filters] are on. */
@Composable
internal fun FilterButton(filters: Int, onClick: () -> Unit) = IconButton(onClick) {
    BadgedBox({ if (filters > 0) Badge { Text("$filters") } }) {
        Icon(FilterIcon, if (filters > 0) "Filter, $filters on" else "Filter")
    }
}

/** A picking page's header: back, [title], then [icons]. */
@Composable
private fun PickTitle(title: String, actions: PeopleActions, icons: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = 4.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(actions.onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
        Text(
            title,
            Modifier.weight(1f).padding(start = 4.dp),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        icons()
    }
}

/** "In Family · 18 | Everyone · 240": who a sub-group's picker lists. */
@Composable
private fun ScopeSwitch(scope: Scope, onInParent: (Boolean) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(start = 16.dp, end = 28.dp, bottom = 8.dp)) {
        SegmentedButton(scope.inParent, { onInParent(true) }, SegmentedButtonDefaults.itemShape(0, 2)) {
            Text("In ${scope.parent.name} · ${scope.inCount}", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        SegmentedButton(!scope.inParent, { onInParent(false) }, SegmentedButtonDefaults.itemShape(1, 2)) {
            Text("Everyone · ${scope.allCount}", maxLines = 1)
        }
    }
}

/** Picking several people for one thing: one button for everyone picked. */
@Composable
private fun AddBar(label: String, enabled: Boolean, onAdd: () -> Unit, modifier: Modifier) {
    Button(
        onAdd,
        modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp).height(52.dp),
        enabled = enabled,
        colors = accentButtonColors()
    ) { Text(label) }
}

/** The select-mode header: an "All" circle, the count (or [title] before anyone but you is picked), then Cancel, search and filter. */
@Composable
private fun SelectHeader(state: PeopleState, actions: PeopleActions, title: String) {
    Row(
        Modifier.fillMaxWidth().padding(start = 8.dp, end = 4.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AllCircle(state.allSelected, "All", actions.onSelectAll)
        Text(
            if (state.selected.all { it == state.me?.id }) title else "${state.selected.size} selected",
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

/** Select mode's header on a page with a top bar: an "All" circle, [title], Cancel. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SelectTopBar(all: Boolean, title: String, onAll: () -> Unit, onCancel: () -> Unit) {
    TopAppBar(
        title = { Text(title, fontWeight = FontWeight.SemiBold) },
        navigationIcon = { AllCircle(all, "All", onAll) },
        actions = { TextButton(onCancel) { Text("Cancel") } },
        colors = pageTopAppBarColors()
    )
}

/** A circle that picks everyone shown, ticked once they all are, with [label] under it. */
@Composable
internal fun AllCircle(all: Boolean, label: String, onClick: () -> Unit, inline: Boolean = false) {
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

private val DashIcon = strokeIcon("Some", "M6 12h12")

/** A tick in the accent fill when [on], or a dash when only [partly] so, else an empty ring. */
@Composable
internal fun Pick(on: Boolean, size: Dp, partly: Boolean = false, ring: Color = MaterialTheme.colorScheme.outline) {
    val fill = LocalContrast.current
    if (on) {
        Box(Modifier.size(size).clip(CircleShape).background(fill.accentFill), contentAlignment = Alignment.Center) {
            Icon(if (partly) DashIcon else Icons.Default.Check, null, Modifier.size(size * 0.6f), tint = fill.onAccentFill)
        }
    } else {
        Box(Modifier.size(size).border(2.dp, ring, CircleShape))
    }
}

/** What select mode can do with the picked people, floating over the list. */
@Composable
private fun PickedBar(actions: PeopleActions, any: Boolean, modifier: Modifier) {
    FloatingBar(modifier) {
        BarIcon(rememberVectorPainter(LogIcon), "Log a catch-up", actions.onLogPicked, on = any, enabled = any)
        BarIcon(painterResource(R.drawable.ic_nav_groups), "Add to group", actions.onGroupPicked, enabled = any)
        BarIcon(rememberVectorPainter(StarIcon), "Favourite", actions.onStarPicked, enabled = any)
        val delete = rememberVectorPainter(Icons.Default.Delete)
        BarIcon(delete, "Delete", actions.onDeletePicked, enabled = any, tint = MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun SearchField(query: String, actions: PeopleActions) {
    BackHandler { actions.onSearch(false) }
    Row(Modifier.padding(start = 4.dp, end = 16.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton({ actions.onSearch(false) }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
        PeopleSearchField(query, actions.onQuery, Modifier.weight(1f), focus = true)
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
private fun YouCard(me: Person, note: String, on: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Column(Modifier.padding(bottom = 8.dp).alpha(if (enabled) 1f else 0.45f)) {
        PeopleCard {
            Row(
                Modifier.fillMaxWidth().semantics { selected = on }.clickable(enabled, onClick = onClick).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (on) Pick(true, 52.dp) else Avatar(me, 52.dp)
                Column {
                    Text(me.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
private fun PersonRow(
    block: Block.Item,
    actions: PeopleActions,
    on: Boolean,
    selecting: Boolean,
    pick: Boolean,
    locked: Boolean,
    note: String? = null
) {
    val e = block.entry
    val tap = { if (selecting) actions.onSelect(e) else actions.onOpen(e.key) }
    val hold = if (pick) null else ({ actions.onSelect(e) })
    Box(Modifier.padding(start = 16.dp, end = 28.dp).cardSlice(block.first, block.last)) {
        when (e) {
            is Entry.Banyan -> PersonListItem(e.row, on, hold, tap, enabled = !locked, note = note)
            is Entry.Phone -> PhoneRow(e, on, hold, tap, note)
        }
    }
}

// This row's part of its section's card: the card's rounded rect, run past the row's top or bottom where the card goes
// on, and cut to the row. Rows stacked this way look like one card.
@Composable
internal fun Modifier.cardSlice(
    first: Boolean,
    last: Boolean,
    fill: Color = MaterialTheme.colorScheme.surfaceContainer,
    corner: Dp = 12.dp
): Modifier {
    val border = LocalContrast.current.cardBorder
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
private fun PhoneRow(entry: Entry.Phone, selected: Boolean, onLongClick: (() -> Unit)?, onClick: () -> Unit, note: String? = null) {
    Row(
        Modifier.pickRow(selected, onLongClick, onClick).padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (selected) Pick(true, 44.dp) else ContactAvatar(entry.contact, 44.dp)
        Column(Modifier.weight(1f)) {
            Text(entry.contact.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            (note ?: entry.mightBe?.let { "Might be ${it.displayName}" })?.let {
                Text(
                    it,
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

@Composable
internal fun FilterSheet(
    state: PeopleState,
    onGroup: (String) -> Unit,
    onClear: () -> Unit,
    onPhone: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val any = state.groups.isNotEmpty()
    GroupFilterSheet(
        "Show people in",
        state.tags,
        state.sizes,
        state.groups,
        onGroup,
        "Clear",
        onClear.takeIf { any },
        if (state.count == 0) "Done" else "Show ${peopleCount(state.count)}",
        onDismiss
    ) {
        if (state.contactsOn) {
            HorizontalDivider(Modifier.padding(horizontal = 24.dp, vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
            val on = state.showPhone && !any
            Row(
                Modifier.fillMaxWidth().toggleable(on, enabled = !any, role = Role.Switch, onValueChange = onPhone)
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                Arrangement.spacedBy(14.dp),
                Alignment.CenterVertically
            ) {
                Icon(ContactsBookIcon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Column(Modifier.weight(1f)) {
                    Text("Phone contacts")
                    if (any) {
                        Text(
                            "Hidden while a group is picked",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(on, null, enabled = !any)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Modifier.pickRow(selected: Boolean, onLongClick: (() -> Unit)?, onClick: () -> Unit, enabled: Boolean = true) = fillMaxWidth()
    .background(if (selected) MaterialTheme.colorScheme.surfaceContainerHighest else Color.Transparent)
    .combinedClickable(enabled, onLongClick = onLongClick, onClick = onClick)

/** [enabled] is false for someone already in the group being added to: shown ticked and faded. [note] replaces the line under the name. */
@Composable
internal fun PersonListItem(
    row: PersonRow,
    selected: Boolean,
    onLongClick: (() -> Unit)?,
    onClick: () -> Unit,
    enabled: Boolean = true,
    note: String? = null
) {
    val p = row.person
    Row(
        Modifier.pickRow(
            selected,
            onLongClick,
            onClick,
            enabled
        ).alpha(if (enabled) 1f else 0.5f).padding(horizontal = 16.dp, vertical = 10.dp),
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
            val sub = note?.let(::listOf) ?: listOfNotNull(row.lifeSpan, row.tags.joinToString { it.name }.ifBlank { null })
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
