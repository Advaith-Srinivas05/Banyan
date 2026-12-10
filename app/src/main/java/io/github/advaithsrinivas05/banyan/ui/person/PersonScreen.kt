package io.github.advaithsrinivas05.banyan.ui.person

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MoreVert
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import io.github.advaithsrinivas05.banyan.data.PhotoStore
import io.github.advaithsrinivas05.banyan.data.db.DateType
import io.github.advaithsrinivas05.banyan.data.db.ImportantDate
import io.github.advaithsrinivas05.banyan.data.db.Interaction
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.PersonDetails
import io.github.advaithsrinivas05.banyan.data.db.Relationship
import io.github.advaithsrinivas05.banyan.data.db.Tag
import io.github.advaithsrinivas05.banyan.data.db.TagDao
import io.github.advaithsrinivas05.banyan.data.db.asFamilyLink
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.data.repo.RelationshipRepository
import io.github.advaithsrinivas05.banyan.domain.FamilyLink
import io.github.advaithsrinivas05.banyan.domain.Link
import io.github.advaithsrinivas05.banyan.domain.LinkProblem
import io.github.advaithsrinivas05.banyan.domain.RelationStatus
import io.github.advaithsrinivas05.banyan.domain.RelationType
import io.github.advaithsrinivas05.banyan.domain.Sex
import io.github.advaithsrinivas05.banyan.domain.socialUrl
import io.github.advaithsrinivas05.banyan.domain.whatsAppUrl
import io.github.advaithsrinivas05.banyan.ui.common.Avatar
import io.github.advaithsrinivas05.banyan.ui.common.displayName
import io.github.advaithsrinivas05.banyan.ui.nav.NewLink
import io.github.advaithsrinivas05.banyan.ui.nav.PersonRoute
import io.github.advaithsrinivas05.banyan.ui.theme.BarEdge
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import io.github.advaithsrinivas05.banyan.ui.theme.pageTopAppBarColors
import io.github.advaithsrinivas05.banyan.ui.touch.ActivityTab
import io.github.advaithsrinivas05.banyan.ui.touch.ActivityViewModel
import io.github.advaithsrinivas05.banyan.ui.touch.LogIcon
import io.github.advaithsrinivas05.banyan.ui.touch.LogSheet
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Another person linked to this one, with their role from this person's side ("Mom · Parent"). */
data class Connection(val other: Person, val role: String, val choice: RelationChoice, val link: Relationship)

/** [people] is everyone and [links] every stored link, for the add-connection picker and its follow-on suggestions. */
data class ProfileState(
    val details: PersonDetails,
    val tags: List<Tag>,
    val connections: List<Connection>,
    val people: List<Person>,
    val links: List<FamilyLink>
)

@HiltViewModel(assistedFactory = PersonViewModel.Factory::class)
class PersonViewModel
@AssistedInject
constructor(
    @Assisted route: PersonRoute,
    private val people: PersonRepository,
    private val relationships: RelationshipRepository,
    tagDao: TagDao,
    private val photos: PhotoStore
) : ViewModel() {
    @AssistedFactory
    interface Factory {
        fun create(route: PersonRoute): PersonViewModel
    }

    val state =
        combine(people.details(route.id), tagDao.observeAll(), relationships.all(), people.people()) {
                d,
                tags,
                allLinks,
                all
            ->
            d ?: return@combine null
            val byId = all.associateBy { it.id }
            val tagById = tags.associateBy { it.id }
            ProfileState(
                d,
                d.tags.mapNotNull { tagById[it.tagId] },
                allLinks.filter { it.personA == route.id || it.personB == route.id }.mapNotNull { r ->
                    val otherId = if (r.personA == route.id) r.personB else r.personA
                    // Stored as "personA is <type> of personB", so personA's role is the type itself.
                    val type = if (r.personA == otherId) r.type else r.type.inverse
                    byId[otherId]?.let {
                        Connection(
                            it,
                            roleLabel(type, r.status, r.customLabel, d.person, it.sex),
                            RelationChoice(type, r.status, r.customLabel),
                            r
                        )
                    }
                },
                all,
                allLinks.map { it.asFamilyLink() }
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /**
     * Links [other] to this person, replacing [existing] when editing, then adds the ticked follow-on links [also].
     * Returns an error message, or null when saved.
     */
    suspend fun saveLink(other: Person, choice: RelationChoice, existing: Relationship?, also: List<Link> = emptyList()): String? {
        val me = state.value?.details?.person ?: return null
        val r = (existing ?: Relationship(personA = other.id, personB = me.id, type = choice.type))
            .copy(personA = other.id, personB = me.id, type = choice.type, status = choice.status, customLabel = choice.label)
        val problem = relationships.save(r)
        // Follow-ons were checked against existing links when offered; a clash now just skips that one.
        if (problem == null) also.forEach { relationships.save(Relationship(personA = it.from, personB = it.to, type = it.type)) }
        return when (problem) {
            null -> null
            LinkProblem.DUPLICATE -> "They're already linked this way."
            LinkProblem.CONTRADICTION -> "They're already linked the other way round."
            LinkProblem.SELF_LINK -> "A person can't be linked to themselves."
        }
    }

    fun removeLink(id: String) {
        viewModelScope.launch { relationships.delete(id) }
    }

    fun delete(onDone: () -> Unit) {
        viewModelScope.launch {
            state.value?.details?.person?.let {
                people.delete(it.id)
                photos.delete(it.photoPath)
            }
            onDone()
        }
    }
}

/** What someone is to [profile], in the words for their [sex] ("Mother"), or neutral ("Parent") when it isn't set. */
internal fun roleLabel(type: RelationType, status: RelationStatus?, custom: String?, profile: Person, sex: Sex? = null): String {
    fun word(male: String, female: String, either: String) = when (sex) {
        Sex.MALE -> male
        Sex.FEMALE -> female
        null -> either
    }
    val first = profile.displayName.substringBefore(' ')
    return when (type) {
        RelationType.PARENT -> word("Father", "Mother", "Parent")
        RelationType.CHILD -> word("Son", "Daughter", "Child")
        RelationType.STEP_PARENT -> word("Stepfather", "Stepmother", "Step-parent")
        RelationType.STEP_CHILD -> word("Stepson", "Stepdaughter", "Step-child")
        RelationType.ADOPTIVE_PARENT -> word("Adoptive father", "Adoptive mother", "Adoptive parent")
        RelationType.ADOPTED_CHILD -> word("Adopted son", "Adopted daughter", "Adopted child")
        RelationType.PARENT_IN_LAW -> word("Father-in-law", "Mother-in-law", "Parent-in-law")
        RelationType.CHILD_IN_LAW -> word("Son-in-law", "Daughter-in-law", "Child-in-law")
        RelationType.INTRODUCER -> "Introduced $first"
        RelationType.INTRODUCED_BY -> "Introduced by $first"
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
        RelationType.FRIEND -> "Friend"
        RelationType.COLLEAGUE -> "Colleague"
        RelationType.CLASSMATE -> "Classmate"
        RelationType.CUSTOM -> custom ?: "Connection"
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
    startAdding: Boolean = false,
    startActivity: Boolean = false
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var confirmDelete by remember { mutableStateOf(false) }
    // The sheet is open when this is non-null; Unit means adding, a Connection means editing it.
    var sheetFor by remember { mutableStateOf<Any?>(null) }
    var removing by remember { mutableStateOf<Connection?>(null) }
    // 0 About, 1 Connections, 2 Activity.
    var tab by rememberSaveable {
        mutableIntStateOf(
            if (startAdding) {
                1
            } else if (startActivity) {
                2
            } else {
                0
            }
        )
    }
    var logging by remember { mutableStateOf(false) }
    var editingLog by remember { mutableStateOf<Interaction?>(null) }
    // Opened to add a connection (from the tree): show the sheet once, not again on coming back.
    var startHandled by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (startAdding && !startHandled) {
            sheetFor = Unit
            startHandled = true
        }
    }
    val s = state
    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {},
                    navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                    actions = {
                        if (s != null) {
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
                if (s.tags.isNotEmpty()) {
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
                    }
                }
            }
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
                if (s.connections.isEmpty()) Empty("No connections yet.")
                Section(null) {
                    s.connections.forEach { c ->
                        var menu by remember { mutableStateOf(false) }
                        ListItem(
                            headlineContent = { Text(c.other.displayName) },
                            supportingContent = { Text(c.role) },
                            leadingContent = { Avatar(c.other, 40.dp) },
                            trailingContent = {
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
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier.clickable { onOpenPerson(c.other.id) }
                        )
                    }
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
            val hasDetails =
                listOf(d.phones, d.emails, d.addresses, d.handles, d.dates, d.customFields).any { it.isNotEmpty() } || p.notes != null
            if (!hasDetails) Empty("Nothing added yet. Tap the pencil to add phone numbers, dates and more.")
            if (d.phones.isNotEmpty()) {
                Section("Phone") {
                    d.phones.forEach { ph ->
                        Line(ph.number, ph.label) {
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
                        Line(e.address, e.label) {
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
                Section("Dates") { d.dates.sortedBy { it.month * 100 + it.day }.forEach { Line(formatDate(it), dateLabel(it)) {} } }
            }
            if (d.customFields.isNotEmpty()) {
                Section("Other details") { d.customFields.forEach { Line(it.value, it.label) {} } }
            }
            p.notes?.let { Section("Notes") { Text(it) } }
            Spacer(Modifier.height(24.dp))
        }
    }
    if (sheetFor != null && s != null) {
        val editing = sheetFor as? Connection
        ConnectionSheet(
            s.details.person,
            s.people,
            s.links,
            editing,
            onSave = { other, choice, sex, also ->
                if (other == null) {
                    onAddPerson(NewLink(s.details.person.id, choice.type, choice.status, choice.label, sex, also))
                    null
                } else {
                    viewModel.saveLink(other, choice, editing?.link, also)
                }
            },
            onDismiss = { sheetFor = null }
        )
    }
    if (s != null && (logging || editingLog != null)) {
        LogSheet(s.details.person, {
            logging = false
            editingLog = null
        }, editingLog)
    }
    removing?.let { c ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text("Remove link to ${c.other.displayName}?") },
            text = { Text("Only the link goes. ${c.other.displayName} stays in People.") },
            confirmButton = {
                TextButton({
                    viewModel.removeLink(c.link.id)
                    removing = null
                }) { Text("Remove") }
            },
            dismissButton = { TextButton({ removing = null }) { Text("Cancel") } }
        )
    }
    if (confirmDelete && s != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete ${s.details.person.displayName}?") },
            text = { Text("This removes their details and every link to other people. You can't undo it.") },
            confirmButton = { TextButton({ viewModel.delete(onBack) }) { Text("Delete") } },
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
private fun Line(value: String, label: String?, actions: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(value, style = MaterialTheme.typography.bodyLarge)
            label?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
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
