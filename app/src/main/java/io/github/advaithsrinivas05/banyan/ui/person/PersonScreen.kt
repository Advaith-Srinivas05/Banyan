package io.github.advaithsrinivas05.banyan.ui.person

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.PhotoStore
import io.github.advaithsrinivas05.banyan.data.db.ImportantDate
import io.github.advaithsrinivas05.banyan.data.db.Interaction
import io.github.advaithsrinivas05.banyan.data.db.InteractionSource
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.PersonDetails
import io.github.advaithsrinivas05.banyan.data.db.PersonTag
import io.github.advaithsrinivas05.banyan.data.db.Relationship
import io.github.advaithsrinivas05.banyan.data.db.Tag
import io.github.advaithsrinivas05.banyan.data.db.TagDao
import io.github.advaithsrinivas05.banyan.data.db.asFamilyLink
import io.github.advaithsrinivas05.banyan.data.reminderDefaults
import io.github.advaithsrinivas05.banyan.data.repo.CONTACT_PREFIX
import io.github.advaithsrinivas05.banyan.data.repo.ConnectionSaver
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.data.repo.PhoneSync
import io.github.advaithsrinivas05.banyan.data.repo.RelationshipRepository
import io.github.advaithsrinivas05.banyan.data.system.ContactRow
import io.github.advaithsrinivas05.banyan.data.system.PhoneContact
import io.github.advaithsrinivas05.banyan.domain.DateType
import io.github.advaithsrinivas05.banyan.domain.FamilyLink
import io.github.advaithsrinivas05.banyan.domain.Link
import io.github.advaithsrinivas05.banyan.domain.RelationChoice
import io.github.advaithsrinivas05.banyan.domain.RelationStatus
import io.github.advaithsrinivas05.banyan.domain.RelationType
import io.github.advaithsrinivas05.banyan.domain.Sex
import io.github.advaithsrinivas05.banyan.domain.offsetsLabel
import io.github.advaithsrinivas05.banyan.domain.socialUrl
import io.github.advaithsrinivas05.banyan.domain.whatsAppUrl
import io.github.advaithsrinivas05.banyan.ui.common.Avatar
import io.github.advaithsrinivas05.banyan.ui.common.BellIcon
import io.github.advaithsrinivas05.banyan.ui.common.BellOffIcon
import io.github.advaithsrinivas05.banyan.ui.common.BellRingIcon
import io.github.advaithsrinivas05.banyan.ui.common.StarIcon
import io.github.advaithsrinivas05.banyan.ui.common.displayName
import io.github.advaithsrinivas05.banyan.ui.common.strokeIcon
import io.github.advaithsrinivas05.banyan.ui.groups.AddToGroupSheet
import io.github.advaithsrinivas05.banyan.ui.groups.groupOrder
import io.github.advaithsrinivas05.banyan.ui.nav.NewLink
import io.github.advaithsrinivas05.banyan.ui.nav.PersonRoute
import io.github.advaithsrinivas05.banyan.ui.people.PhoneContactsViewModel
import io.github.advaithsrinivas05.banyan.ui.settings.ContactIcon
import io.github.advaithsrinivas05.banyan.ui.settings.SyncIcon
import io.github.advaithsrinivas05.banyan.ui.settings.rememberPermissionAsk
import io.github.advaithsrinivas05.banyan.ui.theme.BarEdge
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import io.github.advaithsrinivas05.banyan.ui.theme.pageTopAppBarColors
import io.github.advaithsrinivas05.banyan.ui.touch.ActivityTab
import io.github.advaithsrinivas05.banyan.ui.touch.ActivityViewModel
import io.github.advaithsrinivas05.banyan.ui.touch.LogIcon
import io.github.advaithsrinivas05.banyan.ui.touch.LogSheet
import io.github.advaithsrinivas05.banyan.ui.touch.PhoneEntrySheet
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Another person linked to this one, with their role from this person's side ("Mom · Parent"). */
data class Connection(val other: Person, val role: String, val choice: RelationChoice, val link: Relationship?)

/** [people] is everyone and [links] every stored link, for the add-connection picker and its follow-on suggestions. */
data class ProfileState(
    val details: PersonDetails,
    val tags: List<Tag>,
    val connections: List<Connection>,
    val people: List<Person>,
    val links: List<FamilyLink>,
    val groups: GroupConnections = GroupConnections(),
    val allGroups: List<Tag> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel(assistedFactory = PersonViewModel.Factory::class)
class PersonViewModel
@AssistedInject
constructor(
    @Assisted route: PersonRoute,
    private val people: PersonRepository,
    private val relationships: RelationshipRepository,
    private val tagDao: TagDao,
    private val photos: PhotoStore,
    private val sync: PhoneSync,
    private val connections: ConnectionSaver,
    settings: AppSettings
) : ViewModel() {
    // Opened from a phone contact nobody is linked to: the profile shows the contact until something saves it, then
    // follows the person it became.
    private val contactKey = route.id.takeIf { it.startsWith(CONTACT_PREFIX) }?.removePrefix(CONTACT_PREFIX)
    private val pid: StateFlow<String> = if (contactKey == null) {
        MutableStateFlow(route.id)
    } else {
        sync.contactLinks.map { links -> links.firstOrNull { it.lookupKey == contactKey }?.personId ?: route.id }
            .distinctUntilChanged()
            .stateIn(viewModelScope, SharingStarted.Eagerly, route.id)
    }
    private val id get() = pid.value

    /** True while this is a phone contact not yet saved in Banyan. */
    val unsaved = pid.map { it.startsWith(CONTACT_PREFIX) }.stateIn(viewModelScope, SharingStarted.Eagerly, contactKey != null)

    private val saving = Mutex()
    private var savedId: String? = null

    /** Saves the contact into Banyan if it isn't yet, and returns the person's id. */
    suspend fun ensureSaved(): String = saving.withLock {
        savedId?.let { return it }
        val key = contactKey?.takeIf { unsaved.value } ?: return id
        (sync.importContact(key, null, null) ?: id).also { savedId = it }
    }

    /** This person's link to their phone contact, if any. */
    val link = combine(pid, sync.contactLinks) { id, links -> links.firstOrNull { it.personId == id } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Whether the contact behind this profile can be changed from Banyan; false for WhatsApp or SIM only copies. */
    val writable = link.map { l -> (l?.lookupKey ?: contactKey)?.let { sync.canWrite(it) } ?: true }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    /** Turns syncing with the phone contact off, or back on, which merges the two. */
    fun setSync(on: Boolean) {
        val l = link.value ?: return
        viewModelScope.launch { sync.setSync(l.personId, l.lookupKey, on) }
    }

    /** Null while phone contacts are off; otherwise the card for the linked contact, which may be none. */
    val contact = sync.contactLinks.map { if (sync.contactsOn()) ContactCard(sync.linkedContact(id)) else null }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Whether rows copied from a contact are being kept up to date. */
    fun contactsOn() = sync.contactsOn()

    fun linkPicked(uri: Uri) {
        viewModelScope.launch { sync.linkPicked(id, uri) }
    }

    /** Stars or unstars; the phone's favourite follows. A contact not yet in Banyan is starred on the phone alone. */
    fun star(on: Boolean) {
        viewModelScope.launch {
            if (unsaved.value) {
                contactKey?.let { sync.starContact(it, on) }
            } else {
                people.setStarred(id, on)
                sync.star(id, on)
            }
        }
    }

    /** Whether Android lets Banyan change phone contacts; starring or deleting a contact asks for it first. */
    fun canChangeContacts() = sync.canChangeContacts()

    fun unlink(key: String) {
        viewModelScope.launch { sync.unlink(id, key) }
    }

    /** Null while every date kind is off in Settings, so the About tab shows no bells. */
    val reminders = combine(settings.kinds, settings.notificationsOn, settings.rememberDeceased) { kinds, on, remember ->
        reminderDefaults(kinds, on, remember).takeIf { it.days.isNotEmpty() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun saveDate(date: ImportantDate) {
        viewModelScope.launch { people.saveDate(date) }
    }

    @AssistedFactory
    interface Factory {
        fun create(route: PersonRoute): PersonViewModel
    }

    val state =
        combine(
            pid.flatMapLatest { id ->
                val key = id.takeIf { it.startsWith(CONTACT_PREFIX) }?.removePrefix(CONTACT_PREFIX)
                if (key != null) sync.phoneContacts.map { sync.draft(key) } else people.details(id)
            },
            tagDao.observeAll(),
            relationships.all(),
            people.people(),
            combine(people.personTags(), tagDao.observeGroupLinks(), ::Pair)
        ) { d, tags, allLinks, all, (personTags, groupLinks) ->
            d ?: return@combine null
            val me = d.person.id
            val byId = all.associateBy { it.id }
            val connections =
                allLinks.filter {
                    (it.personA == me || it.personB == me) && it.type != RelationType.NOT_KNOWS
                }.mapNotNull { r ->
                    val otherId = if (r.personA == me) r.personB else r.personA
                    // Stored as "personA is <type> of personB", so personA's role is the type itself.
                    val type = if (r.personA == otherId) r.type else r.type.inverse
                    byId[otherId]?.let {
                        Connection(
                            it,
                            roleLabel(type, r.status, it.sex),
                            RelationChoice(type, r.status),
                            r
                        )
                    }
                }
            // Children of exactly the same parents are siblings even without a saved link; listed but not editable.
            val parentsOf = allLinks.filter { it.type == RelationType.PARENT }
                .groupBy({ it.personB }, { it.personA })
                .mapValues { it.value.toSet() }
            val linked = connections.map { it.other.id }.toSet()
            val shared = parentsOf[me]?.let { mine ->
                parentsOf.filter { (kid, ps) -> ps == mine && kid != me && kid !in linked }.keys.mapNotNull(byId::get).map {
                    Connection(it, roleLabel(RelationType.SIBLING, null, it.sex), RelationChoice(RelationType.SIBLING), null)
                }
            }.orEmpty()
            ProfileState(
                d,
                groupOrder(tags, personTags).filter { t -> d.tags.any { it.tagId == t.id } },
                connections + shared,
                all,
                allLinks.map { it.asFamilyLink() },
                groupConnections(
                    me,
                    tags,
                    personTags,
                    groupLinks,
                    byId,
                    connections.map { it.other.id }.toSet(),
                    allLinks.filter { it.type == RelationType.NOT_KNOWS }.map { it.personA to it.personB }
                ),
                tags.sortedBy { it.name.lowercase() }
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /**
     * Links [other] to this person, replacing [existing] when editing, then adds the ticked follow-on links [also].
     * A [sex] picked with the relation is kept when [other] had none.
     * Returns an error message, or null when saved.
     */
    suspend fun saveLink(
        other: Person,
        choice: RelationChoice,
        sex: Sex?,
        existing: Relationship?,
        also: List<Link> = emptyList()
    ): String? {
        if (state.value == null) return null
        return connections.link(other, ensureSaved(), choice, sex, also, existing)
    }

    fun removeLink(id: String) {
        viewModelScope.launch { relationships.delete(id) }
    }

    /** Marks [other] and this person as not knowing each other, or undoes that. */
    fun setApart(other: String, apart: Boolean) {
        val id = state.value?.details?.person?.id ?: return
        viewModelScope.launch {
            if (apart) {
                relationships.save(Relationship(personA = id, personB = other, type = RelationType.NOT_KNOWS))
            } else {
                relationships.unlink(id, other, RelationType.NOT_KNOWS)
            }
        }
    }

    fun createGroup(tag: Tag) {
        viewModelScope.launch { tagDao.upsert(tag) }
    }

    fun addToGroups(ids: Set<String>) {
        viewModelScope.launch {
            val id = ensureSaved()
            tagDao.addMembers(ids.map { PersonTag(id, it) })
        }
    }

    fun removeGroupLink(tagId: String) {
        val id = state.value?.details?.person?.id ?: return
        viewModelScope.launch { tagDao.removeGroupLink(id, tagId) }
    }

    /** Deletes this person and their linked phone contact; a contact not yet in Banyan is deleted from the phone. */
    fun delete(onDone: () -> Unit) {
        viewModelScope.launch {
            val p = state.value?.details?.person
            when {
                unsaved.value -> contactKey?.let { sync.deleteContact(it) }
                p != null -> {
                    sync.deleting(p.id)
                    people.delete(p.id)
                    photos.delete(p.photoPath)
                }
            }
            onDone()
        }
    }
}

/** The About tab's phone contact card; [contact] null offers to link one. */
data class ContactCard(val contact: PhoneContact?)

/** What someone is, in the words for their [sex] ("Mother"), or neutral ("Parent") when it isn't set. */
internal fun roleLabel(type: RelationType, status: RelationStatus?, sex: Sex? = null): String {
    fun word(male: String, female: String, either: String) = when (sex) {
        Sex.MALE -> male
        Sex.FEMALE -> female
        null -> either
    }
    return when (type) {
        RelationType.PARENT -> word("Father", "Mother", "Parent")
        RelationType.CHILD -> word("Son", "Daughter", "Child")
        RelationType.STEP_PARENT -> word("Stepfather", "Stepmother", "Step-parent")
        RelationType.STEP_CHILD -> word("Stepson", "Stepdaughter", "Step-child")
        RelationType.ADOPTIVE_PARENT -> word("Adoptive father", "Adoptive mother", "Adoptive parent")
        RelationType.ADOPTED_CHILD -> word("Adopted son", "Adopted daughter", "Adopted child")
        RelationType.PARENT_IN_LAW -> word("Father-in-law", "Mother-in-law", "Parent-in-law")
        RelationType.CHILD_IN_LAW -> word("Son-in-law", "Daughter-in-law", "Child-in-law")
        RelationType.SPOUSE ->
            when (status) {
                RelationStatus.EX -> "Ex-partner"
                RelationStatus.DIVORCED -> word("Ex-husband", "Ex-wife", "Ex-spouse")
                else -> word("Husband", "Wife", "Spouse")
            }
        RelationType.SIBLING -> word("Brother", "Sister", "Sibling")
        RelationType.HALF_SIBLING -> word("Half-brother", "Half-sister", "Half-sibling")
        RelationType.STEP_SIBLING -> word("Stepbrother", "Stepsister", "Step-sibling")
        RelationType.SIBLING_IN_LAW -> word("Brother-in-law", "Sister-in-law", "Sibling-in-law")
        RelationType.KNOWS -> "Knows"
        RelationType.NOT_KNOWS -> "Doesn't know"
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PersonScreen(
    viewModel: PersonViewModel,
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    onOpenPerson: (String) -> Unit,
    onAddPerson: (NewLink) -> Unit,
    onOpenGroup: (String) -> Unit,
    startActivity: Boolean = false,
    startLogging: Boolean = false,
    phone: PhoneContactsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var confirmDelete by remember { mutableStateOf(false) }
    // The sheet is open when this is non-null; Unit means adding, a Connection means editing it.
    var sheetFor by remember { mutableStateOf<Any?>(null) }
    var removing by remember { mutableStateOf<Connection?>(null) }
    var removingGroup by remember { mutableStateOf<Tag?>(null) }
    var addingGroup by remember { mutableStateOf(false) }
    // 0 About, 1 Connections, 2 Activity.
    var tab by rememberSaveable {
        mutableIntStateOf(if (startActivity || startLogging) 2 else 0)
    }
    var logging by remember { mutableStateOf(false) }
    var syncSheet by remember { mutableStateOf(false) }
    var editingLog by remember { mutableStateOf<Interaction?>(null) }
    // Opened from a reminder to log: show the sheet once, not again on coming back.
    var startHandled by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!startHandled) {
            if (startLogging) logging = true
            startHandled = true
        }
    }
    val s = state
    val unsaved by viewModel.unsaved.collectAsStateWithLifecycle()
    val writable by viewModel.writable.collectAsStateWithLifecycle()
    val linked = viewModel.contact.collectAsStateWithLifecycle().value?.contact != null
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    // Starring or deleting someone on the phone needs Android's leave to change contacts; asked for the first time.
    var afterWrite by remember { mutableStateOf<(() -> Unit)?>(null) }
    val askWrite = rememberPermissionAsk(Manifest.permission.WRITE_CONTACTS) { ok ->
        if (ok) afterWrite?.invoke()
        afterWrite = null
    }
    fun onPhone(action: () -> Unit) {
        if ((unsaved || linked) && !viewModel.canChangeContacts()) {
            afterWrite = action
            askWrite()
        } else {
            action()
        }
    }
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            Column {
                TopAppBar(
                    title = {},
                    navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                    actions = {
                        if (s != null) {
                            val p = s.details.person
                            if (!p.isMe) {
                                IconButton({ onPhone { viewModel.star(!p.starred) } }) {
                                    if (p.starred) {
                                        Icon(Icons.Default.Star, "Remove from favourites", tint = MaterialTheme.colorScheme.tertiary)
                                    } else {
                                        Icon(StarIcon, "Add to favourites")
                                    }
                                }
                            }
                            IconButton({ onEdit(s.details.person.id) }) { Icon(Icons.Default.Edit, "Edit") }
                            if (!s.details.person.isMe) IconButton({ confirmDelete = true }) { Icon(Icons.Default.Delete, "Delete") }
                        }
                    },
                    colors = pageTopAppBarColors()
                )
                BarEdge()
            }
        },
        floatingActionButton = {
            if (tab == 2) {
                ExtendedFloatingActionButton(
                    onClick = { logging = true },
                    icon = { Icon(LogIcon, null) },
                    text = { Text("Log") },
                    containerColor = LocalContrast.current.accentFill,
                    contentColor = LocalContrast.current.onAccentFill
                )
            }
        }
    ) { padding ->
        if (s == null) return@Scaffold
        val d = s.details
        val p = d.person
        val context = LocalContext.current
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Avatar(p, 112.dp, color = s.tags.firstOrNull()?.let { Color(it.color) } ?: MaterialTheme.colorScheme.secondary)
                Text(
                    p.displayName,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
                val sub =
                    listOfNotNull(
                        p.nicknames?.takeIf {
                            p.firstName != null || p.lastName != null
                        },
                        "You".takeIf { p.isMe },
                        "Passed away".takeIf { p.isDeceased }
                    )
                if (sub.isNotEmpty()) Text(sub.joinToString(" · "), color = MaterialTheme.colorScheme.onSurfaceVariant)
                val link by viewModel.link.collectAsStateWithLifecycle()
                if ((linked || unsaved) && !writable) {
                    AssistChip({}, { Text("Read from phone") }, leadingIcon = { Icon(ContactIcon, null, Modifier.size(18.dp)) })
                } else if (linked && link?.sync == false) {
                    AssistChip(
                        { syncSheet = true },
                        { Text("Not synced") },
                        leadingIcon = { Icon(NotSyncedIcon, null, Modifier.size(18.dp)) }
                    )
                } else if (unsaved || linked) {
                    AssistChip(
                        { if (linked) syncSheet = true },
                        { Text("Synced with Contacts") },
                        leadingIcon = { Icon(SyncIcon, null, Modifier.size(18.dp)) },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = LocalContrast.current.accentFill,
                            labelColor = LocalContrast.current.onAccentFill,
                            leadingIconContentColor = LocalContrast.current.onAccentFill
                        ),
                        border = null
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                    s.tags.forEach { tag ->
                        val detail = d.tags.firstOrNull { it.tagId == tag.id }?.detail
                        AssistChip(
                            {},
                            { Text(listOfNotNull(tag.name, detail).joinToString(": ")) },
                            colors = AssistChipDefaults.assistChipColors(containerColor = Color(tag.color), labelColor = Color.White),
                            border = null
                        )
                    }
                    AssistChip(
                        { addingGroup = true },
                        { Text(if (s.tags.isEmpty()) "Add to a group" else "Group") },
                        leadingIcon = { Icon(Icons.Default.Add, null, Modifier.size(18.dp)) }
                    )
                }
            }
            if (!unsaved) {
                SecondaryTabRow(
                    tab,
                    containerColor = Color.Transparent,
                    indicator = {
                        TabRowDefaults.SecondaryIndicator(
                            Modifier.tabIndicatorOffset(tab, matchContentSize = false),
                            color = LocalContrast.current.accentFill
                        )
                    }
                ) {
                    Tab(tab == 0, { tab = 0 }, text = { Text("About") })
                    Tab(tab == 1, { tab = 1 }, text = { Text("Connections", maxLines = 1) })
                    if (!p.isMe) Tab(tab == 2, { tab = 2 }, text = { Text("Activity") })
                }
            }
            if (tab == 2) {
                ActivityTab(
                    p,
                    hiltViewModel<ActivityViewModel, ActivityViewModel.Factory>(creationCallback = { it.create(p.id) }),
                    onEdit = { editingLog = it }
                )
                Spacer(Modifier.height(88.dp))
                return@Column
            }
            if (tab == 1) {
                val g = s.groups
                val (family, knows) = s.connections.partition { it.choice.type.isFamily }
                if (s.connections.isEmpty() && g.linked.isEmpty() && g.people.isEmpty() && g.groups.isEmpty()) {
                    Empty("No connections yet.")
                }
                @Composable
                fun ConnectionRow(c: Connection) {
                    var menu by remember { mutableStateOf(false) }
                    ListItem(
                        headlineContent = { Text(c.other.displayName) },
                        supportingContent = { Text(c.role) },
                        leadingContent = { Avatar(c.other, 40.dp) },
                        trailingContent = if (c.link == null) {
                            null
                        } else {
                            {
                                Box {
                                    IconButton({ menu = true }) { Icon(Icons.Default.MoreVert, "Options for ${c.other.displayName}") }
                                    DropdownMenu(menu, { menu = false }) {
                                        DropdownMenuItem({ Text("Change relation") }, {
                                            menu = false
                                            sheetFor = c
                                        })
                                        DropdownMenuItem({ Text("Remove link") }, {
                                            menu = false
                                            removing = c
                                        })
                                    }
                                }
                            }
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.clickable { onOpenPerson(c.other.id) }
                    )
                }
                if (family.isNotEmpty()) {
                    Heading("Family")
                    Section(null) { family.forEach { key(it.link?.id ?: it.other.id) { ConnectionRow(it) } } }
                }
                if (knows.isNotEmpty() || g.linked.isNotEmpty()) {
                    Heading("Knows")
                    Section(null) {
                        knows.forEach { key(it.link?.id ?: it.other.id) { ConnectionRow(it) } }
                        g.linked.forEach { (t, n) ->
                            GroupRow(t, "Everyone in ${t.name}", people(n), { onOpenGroup(t.id) }) {
                                IconButton({ removingGroup = t }) { Icon(Icons.Default.Close, "Remove link to ${t.name}") }
                            }
                        }
                    }
                }
                if (g.people.isNotEmpty() || g.groups.isNotEmpty()) {
                    Heading("Through groups")
                    Section(null) {
                        g.people.forEach { (other, why) ->
                            ListItem(
                                headlineContent = { Text(other.displayName) },
                                supportingContent = { Text(why) },
                                leadingContent = { Avatar(other, 40.dp) },
                                trailingContent = {
                                    IconButton({
                                        viewModel.setApart(other.id, true)
                                        scope.launch {
                                            snackbar.currentSnackbarData?.dismiss()
                                            val msg = "${p.displayName} and ${other.displayName} don't know each other"
                                            if (snackbar.showSnackbar(msg, "Undo", duration = SnackbarDuration.Long) ==
                                                SnackbarResult.ActionPerformed
                                            ) {
                                                viewModel.setApart(other.id, false)
                                            }
                                        }
                                    }) { Icon(Icons.Default.Close, "${other.displayName} doesn't know ${p.displayName}") }
                                },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.clickable { onOpenPerson(other.id) }
                            )
                        }
                        g.groups.forEach { (t, n) ->
                            GroupRow(t, t.name, if (n == 1) "1 other person" else "$n other people", { onOpenGroup(t.id) }) {}
                        }
                    }
                }
                Section(null) {
                    ListItem(
                        headlineContent = { Text("Add connection") },
                        leadingContent = { Icon(Icons.Default.Add, null, Modifier.size(40.dp).padding(8.dp)) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.clickable { sheetFor = Unit }
                    )
                }
                Spacer(Modifier.height(24.dp))
                return@Column
            }
            val card by viewModel.contact.collectAsStateWithLifecycle()
            val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickContact()) { uri -> uri?.let(viewModel::linkPicked) }
            card?.takeUnless { unsaved }?.let { (linked) ->
                Section(null) {
                    ListItem(
                        headlineContent = { Text(linked?.let { "Linked to ${it.name}" } ?: "Link to a phone contact") },
                        supportingContent = linked?.let { { Text("Phone contact, updates when you open Banyan") } },
                        leadingContent = { Icon(ContactIcon, null, Modifier.size(40.dp).padding(8.dp)) },
                        trailingContent = linked?.let { c -> { TextButton({ viewModel.unlink(c.key) }) { Text("Unlink") } } },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = if (linked == null) Modifier.clickable { pick.launch(null) } else Modifier
                    )
                }
            }
            val syncing = remember(card) { viewModel.contactsOn() }
            val hasDetails =
                listOf(d.phones, d.emails, d.addresses, d.handles, d.dates, d.customFields).any { it.isNotEmpty() } || p.notes != null
            if (!hasDetails) Empty("Nothing added yet. Tap the pencil to add phone numbers, dates and more.")
            if (d.phones.isNotEmpty()) {
                Section("Phone") {
                    d.phones.forEach { ph ->
                        Line(ph.number, ph.label, syncing && ph.contactKey != null) {
                            IconButton({
                                context.open(Intent(Intent.ACTION_DIAL, "tel:${ph.number}".toUri()))
                            }) { Icon(Icons.Default.Call, "Call") }
                            IconButton({
                                context.open(Intent(Intent.ACTION_SENDTO, "smsto:${ph.number}".toUri()))
                            }) { Icon(Icons.AutoMirrored.Filled.Send, "Text") }
                            whatsAppUrl(ph.number)?.let { url ->
                                TextButton({ context.open(Intent(Intent.ACTION_VIEW, url.toUri())) }) { Text("WhatsApp") }
                            }
                        }
                    }
                }
            }
            if (d.emails.isNotEmpty()) {
                Section("Email") {
                    d.emails.forEach { e ->
                        Line(e.address, e.label, syncing && e.contactKey != null) {
                            IconButton({
                                context.open(Intent(Intent.ACTION_SENDTO, "mailto:${e.address}".toUri()))
                            }) { Icon(Icons.Default.Email, "Email") }
                        }
                    }
                }
            }
            if (d.addresses.isNotEmpty()) {
                Section("Address") {
                    d.addresses.forEach { a ->
                        Line(a.value, a.label) {
                            IconButton({
                                context.open(Intent(Intent.ACTION_VIEW, "geo:0,0?q=${android.net.Uri.encode(a.value)}".toUri()))
                            }) {
                                Icon(Icons.Default.LocationOn, "Open in maps")
                            }
                        }
                    }
                }
            }
            if (d.handles.isNotEmpty()) {
                Section("Social") {
                    d.handles.forEach { h ->
                        val url = h.url ?: socialUrl(h.platform, h.handle)
                        Line(h.handle, h.platform) {
                            if (url != null) TextButton({ context.open(Intent(Intent.ACTION_VIEW, url.toUri())) }) { Text("Open") }
                        }
                    }
                }
            }
            if (d.dates.isNotEmpty()) {
                val reminders by viewModel.reminders.collectAsStateWithLifecycle()
                var belling by remember { mutableStateOf<ImportantDate?>(null) }
                Section("Dates") {
                    d.dates.sortedBy { it.month * 100 + it.day }.forEach { date ->
                        val r = reminders.takeUnless { unsaved }
                        val offsets = r?.let { date.offsets(it, p.isDeceased) }
                        val label = when {
                            offsets == null -> dateLabel(date)
                            offsets.isEmpty() -> "${dateLabel(date)}, no reminder"
                            else -> "${dateLabel(date)}, reminds ${offsetsLabel(offsets).replaceFirstChar { it.lowercase() }}"
                        }
                        Line(formatDate(date), label, syncing && date.contactKey != null) {
                            if (offsets != null) {
                                IconButton({ belling = date }) {
                                    Icon(
                                        when {
                                            offsets.isEmpty() -> BellOffIcon
                                            date.reminderOffsets != null -> BellRingIcon
                                            else -> BellIcon
                                        },
                                        "Reminders for ${dateLabel(date)}",
                                        tint = MaterialTheme.colorScheme.run { if (offsets.isEmpty()) onSurfaceVariant else primary }
                                    )
                                }
                            }
                        }
                    }
                }
                val b = belling
                val r = reminders
                if (b != null && r != null) {
                    DateReminderDialog(dateLabel(b), b, p.isDeceased, r, onDismiss = { belling = null }) {
                        viewModel.saveDate(it)
                        belling = null
                    }
                }
            }
            if (d.customFields.isNotEmpty()) {
                Section("Other details") { d.customFields.forEach { Line(it.value, it.label) {} } }
            }
            p.notes?.let { Section("Notes") { Text(it) } }
            if (unsaved) {
                Section("Family") {
                    ListItem(
                        headlineContent = { Text("Add a relative") },
                        leadingContent = { Icon(Icons.Default.Add, null, Modifier.size(40.dp).padding(8.dp)) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.clickable { sheetFor = Unit }
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
    if (syncSheet && s != null) {
        val on = viewModel.link.collectAsStateWithLifecycle().value?.sync == true
        SyncSheet(s.details.person.displayName, on, { syncSheet = false }) { want ->
            if (want) onPhone { viewModel.setSync(true) } else viewModel.setSync(false)
        }
    }
    if (sheetFor != null && s != null) {
        val editing = sheetFor as? Connection
        val save: suspend (Person?, RelationChoice, Sex?, List<Link>, ContactRow?) -> String? = { other, choice, sex, also, contact ->
            when {
                other != null -> viewModel.saveLink(other, choice, sex, editing?.link, also)
                contact != null ->
                    phone.addAsRelative(contact.key, viewModel.ensureSaved(), choice, sex, also).let {
                        if (it == null) "That contact is no longer on your phone." else null
                    }
                else -> {
                    onAddPerson(NewLink(viewModel.ensureSaved(), choice.type, choice.status, sex, also))
                    null
                }
            }
        }
        if (editing != null) {
            ConnectionSheet(s.details.person, s.people, s.links, editing, save, onDismiss = { sheetFor = null })
        } else {
            AddConnection(s.details.person, s.people, s.links, save, onDismiss = { sheetFor = null })
        }
    }
    val phoneEntry = editingLog?.takeIf { it.source != InteractionSource.MANUAL }
    if (phoneEntry != null) {
        PhoneEntrySheet(phoneEntry, { editingLog = null }, onDeleted = { undo ->
            scope.launch {
                snackbar.currentSnackbarData?.dismiss()
                val result = snackbar.showSnackbar("Deleted from Activity.", "Undo", withDismissAction = true)
                if (result == SnackbarResult.ActionPerformed) undo()
            }
        })
    } else if (s != null && (logging || editingLog != null)) {
        LogSheet(s.details.person, {
            logging = false
            editingLog = null
        }, editingLog, onDeleted = { undo ->
            scope.launch {
                snackbar.currentSnackbarData?.dismiss()
                if (snackbar.showSnackbar("Log entry deleted.", "Undo", withDismissAction = true) == SnackbarResult.ActionPerformed) undo()
            }
        })
    }
    if (addingGroup && s != null) {
        val mine = s.tags.map { it.id }.toSet()
        AddToGroupSheet(1, s.allGroups.filter { it.id !in mine }, viewModel::createGroup, { addingGroup = false }) {
            viewModel.addToGroups(it)
            addingGroup = false
        }
    }
    removingGroup?.let { t ->
        AlertDialog(
            onDismissRequest = { removingGroup = null },
            title = { Text("Remove link to ${t.name}?") },
            text = { Text("They'll no longer count as knowing everyone in ${t.name}. Nobody leaves the group.") },
            confirmButton = {
                TextButton({
                    viewModel.removeGroupLink(t.id)
                    removingGroup = null
                }) { Text("Remove") }
            },
            dismissButton = { TextButton({ removingGroup = null }) { Text("Cancel") } }
        )
    }
    removing?.let { c ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text("Remove link to ${c.other.displayName}?") },
            text = { Text("Only the link goes. ${c.other.displayName} stays in People.") },
            confirmButton = {
                TextButton({
                    c.link?.let { viewModel.removeLink(it.id) }
                    removing = null
                }) { Text("Remove") }
            },
            dismissButton = { TextButton({ removing = null }) { Text("Cancel") } }
        )
    }
    if (confirmDelete && s != null) {
        val name = s.details.person.displayName
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete $name?") },
            text = {
                Text(
                    when {
                        unsaved -> "$name will be deleted from your phone's Contacts. You can't undo it."
                        linked ->
                            "This removes their details and every link to other people, and deletes them from your phone's Contacts. " +
                                "You can't undo it."
                        else -> "This removes their details and every link to other people. You can't undo it."
                    }
                )
            },
            confirmButton = {
                TextButton({
                    confirmDelete = false
                    onPhone { viewModel.delete(onBack) }
                }) { Text("Delete") }
            },
            dismissButton = { TextButton({ confirmDelete = false }) { Text("Cancel") } }
        )
    }
}

internal fun Context.open(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // No app on the phone handles this link type; nothing to open.
    }
}

private fun dateLabel(d: ImportantDate) = when (d.type) {
    DateType.BIRTHDAY -> "Birthday"
    DateType.ANNIVERSARY -> "Anniversary"
    DateType.DEATH -> "Passed away"
    DateType.CUSTOM -> d.label ?: "Date"
}

private fun formatDate(d: ImportantDate) = listOfNotNull(
    d.day.toString(),
    Month.of(d.month).getDisplayName(TextStyle.FULL, Locale.getDefault()),
    d.year?.toString()
).joinToString(" ")

private fun people(n: Int) = if (n == 1) "1 person" else "$n people"

@Composable
private fun Heading(text: String) = Text(
    text,
    Modifier.padding(start = 4.dp, top = 8.dp),
    style = MaterialTheme.typography.titleSmall,
    fontWeight = FontWeight.SemiBold
)

@Composable
private fun GroupRow(tag: Tag, title: String, subtitle: String, onClick: () -> Unit, trailing: @Composable () -> Unit) = ListItem(
    headlineContent = { Text(title) },
    supportingContent = { Text(subtitle) },
    leadingContent = { Box(Modifier.size(40.dp).padding(12.dp).clip(CircleShape).background(Color(tag.color))) },
    trailingContent = trailing,
    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    modifier = Modifier.clickable(onClick = onClick)
)

@Composable
private fun Section(title: String?, content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = LocalContrast.current.cardBorder
    ) {
        Column(Modifier.fillMaxWidth().padding(if (title == null) 0.dp else 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            title?.let { Text(it, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold) }
            content()
        }
    }
}

@Composable
private fun Line(value: String, label: String?, synced: Boolean = false, actions: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(value, style = MaterialTheme.typography.bodyLarge)
            label?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            if (synced) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(SyncIcon, null, Modifier.size(12.dp), tint = MaterialTheme.colorScheme.primary)
                    Text(" From contacts", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        actions()
    }
}

@Composable
private fun Empty(text: String) {
    Text(
        text,
        Modifier.fillMaxWidth().padding(vertical = 24.dp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
}

private val NotSyncedIcon = strokeIcon("Not synced", "M4 4l16 16M7 7a7 7 0 0 0 10 10M17 7a7 7 0 0 0-9-1")
