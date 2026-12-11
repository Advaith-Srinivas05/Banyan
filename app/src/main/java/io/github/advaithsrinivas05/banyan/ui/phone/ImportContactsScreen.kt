package io.github.advaithsrinivas05.banyan.ui.phone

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.advaithsrinivas05.banyan.data.db.TagDao
import io.github.advaithsrinivas05.banyan.data.repo.ContactCandidate
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.data.repo.PhoneSync
import io.github.advaithsrinivas05.banyan.ui.common.displayName
import io.github.advaithsrinivas05.banyan.ui.settings.SettingsHeading
import io.github.advaithsrinivas05.banyan.ui.theme.BarEdge
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import io.github.advaithsrinivas05.banyan.ui.theme.accentButtonColors
import io.github.advaithsrinivas05.banyan.ui.theme.pageTopAppBarColors
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class ImportContactsViewModel
@Inject
constructor(private val sync: PhoneSync, people: PersonRepository, tagDao: TagDao) : ViewModel() {
    /** Null while the phonebook is being read. */
    val candidates = MutableStateFlow<List<ContactCandidate>?>(null)
    val names = people.people().map { all -> all.associate { it.id to (it.firstName ?: it.displayName) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())
    val groups = tagDao.observeAll().map { all -> all.filter { it.parentTagId == null } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        load()
    }

    private fun load() {
        viewModelScope.launch { candidates.value = sync.contactCandidates() }
    }

    fun link(personId: String, key: String) {
        viewModelScope.launch {
            sync.link(personId, key)
            load()
        }
    }

    fun import(keys: Set<String>, tagId: String?, onDone: () -> Unit) {
        viewModelScope.launch {
            sync.importContacts(keys, tagId)
            onDone()
        }
    }
}

/** Initials on a soft circle, for a phone contact that isn't a Banyan person yet. */
@Composable
fun Initials(name: String, size: Dp = 40.dp) {
    val letters = name.split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.take(1).uppercase() }
    Box(Modifier.size(size).background(MaterialTheme.colorScheme.secondary, CircleShape), contentAlignment = Alignment.Center) {
        Text(letters, color = MaterialTheme.colorScheme.onSecondary, style = MaterialTheme.typography.titleSmall)
    }
}

/** One row of a section drawn as a card: rounded only at the section's top and bottom. */
private fun rowShape(first: Boolean, last: Boolean) =
    RoundedCornerShape(if (first) 18.dp else 0.dp, if (first) 18.dp else 0.dp, if (last) 18.dp else 0.dp, if (last) 18.dp else 0.dp)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportContactsScreen(onBack: () -> Unit, viewModel: ImportContactsViewModel = hiltViewModel()) {
    val all by viewModel.candidates.collectAsStateWithLifecycle()
    val names by viewModel.names.collectAsStateWithLifecycle()
    val groups by viewModel.groups.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var picked by rememberSaveable { mutableStateOf(setOf<String>()) }
    var groupId by rememberSaveable { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("Import from contacts") },
                    navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                    colors = pageTopAppBarColors()
                )
                BarEdge()
            }
        },
        bottomBar = {
            Surface(color = LocalContrast.current.bar ?: MaterialTheme.colorScheme.surfaceContainer, shadowElevation = 6.dp) {
                Row(
                    Modifier.navigationBarsPadding().fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GroupPicker(groups.map { it.id to it.name }, groupId, Modifier.weight(1f)) { groupId = it }
                    Button(
                        {
                            busy = true
                            viewModel.import(picked, groupId, onBack)
                        },
                        enabled = picked.isNotEmpty() && !busy,
                        colors = accentButtonColors()
                    ) { Text(if (picked.size == 1) "Add 1 person" else "Add ${picked.size} people") }
                }
            }
        }
    ) { padding ->
        val list = all
        if (list == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        val q = query.trim().lowercase()
        val shown = list.filter { q.isEmpty() || q in it.contact.name.lowercase() }
        val matches = shown.filter { !it.linked && it.matches.isNotEmpty() }
        val others = shown.filter { !it.linked && it.matches.isEmpty() }
        val linked = shown.filter { it.linked }
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
            item {
                OutlinedTextField(
                    query,
                    { query = it },
                    Modifier.fillMaxWidth().padding(top = 12.dp),
                    placeholder = { Text("Search ${list.size} contacts") },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    singleLine = true,
                    shape = RoundedCornerShape(28.dp)
                )
            }
            fun section(title: String, rows: List<ContactCandidate>, row: @Composable (ContactCandidate) -> Unit) {
                if (rows.isEmpty()) return
                item { SettingsHeading(title) }
                items(rows, key = { title + it.contact.key }) { c ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = rowShape(c === rows.first(), c === rows.last())
                    ) { row(c) }
                }
            }
            section("LOOK LIKE PEOPLE YOU HAVE", matches) { c ->
                // shortcut: links to the first match only; add a picker if two people often share a contact's name.
                val who = c.matches.first()
                ContactRow(c, detail = c.contact.phones.firstOrNull()?.first) {
                    OutlinedButton({ viewModel.link(who, c.contact.key) }) { Text("Link to ${names[who] ?: "them"}", maxLines = 1) }
                }
            }
            section("EVERYONE ELSE", others) { c ->
                val on = c.contact.key in picked
                ContactRow(
                    c,
                    detail = c.contact.phones.firstOrNull()?.first ?: c.contact.emails.firstOrNull()?.first,
                    leading = { Checkbox(on, null) },
                    modifier = Modifier.toggleable(on, role = Role.Checkbox) {
                        picked = if (it) picked + c.contact.key else picked - c.contact.key
                    }
                )
            }
            section("ALREADY LINKED", linked) { c -> ContactRow(c, "Linked to someone in Banyan", Modifier.alpha(0.6f)) }
            if (shown.isEmpty()) {
                item {
                    Text(
                        if (list.isEmpty()) "No contacts to show. Check that Phone contacts is on in Settings." else "No contacts match.",
                        Modifier.fillMaxWidth().padding(vertical = 32.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ContactRow(
    c: ContactCandidate,
    detail: String?,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) = ListItem(
    headlineContent = { Text(c.contact.name) },
    supportingContent = detail?.let { { Text(it) } },
    leadingContent = {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            leading?.invoke()
            Initials(c.contact.name)
        }
    },
    trailingContent = trailing,
    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    modifier = modifier
)

@Composable
private fun GroupPicker(groups: List<Pair<String, String>>, current: String?, modifier: Modifier, onPick: (String?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        Column(Modifier.clickable(onClickLabel = "Change group") { open = true }.padding(vertical = 4.dp)) {
            Text(
                "ADD TO GROUP",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(groups.firstOrNull { it.first == current }?.second ?: "None", style = MaterialTheme.typography.bodyLarge)
                Icon(Icons.Default.KeyboardArrowDown, null, Modifier.size(18.dp))
            }
        }
        DropdownMenu(open, { open = false }) {
            DropdownMenuItem({ Text("None") }, {
                onPick(null)
                open = false
            })
            groups.forEach { (id, name) ->
                DropdownMenuItem({ Text(name) }, {
                    onPick(id)
                    open = false
                })
            }
        }
    }
}
