package io.github.advaithsrinivas05.banyan.ui.people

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.Tag
import io.github.advaithsrinivas05.banyan.data.db.TagDao
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.ui.common.Avatar
import io.github.advaithsrinivas05.banyan.ui.common.ComingLater
import io.github.advaithsrinivas05.banyan.ui.common.displayName
import io.github.advaithsrinivas05.banyan.ui.common.lifeSpan
import io.github.advaithsrinivas05.banyan.ui.common.strokeIcon
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

/** [lifeSpan] is "1938 to 2016" or "Passed away" for someone who has died, else null. */
data class PersonRow(val person: Person, val tags: List<Tag>, val lifeSpan: String? = null)

data class PeopleState(
    val query: String = "",
    val tagFilter: String? = null,
    val tags: List<Tag> = emptyList(),
    val rows: List<PersonRow> = emptyList(),
    val loaded: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PeopleViewModel
@Inject
constructor(private val people: PersonRepository, tagDao: TagDao) : ViewModel() {
    private val query = MutableStateFlow("")
    private val tagFilter = MutableStateFlow<String?>(null)

    private val results =
        combine(query, tagFilter) { q, t -> q to t }
            .flatMapLatest { (q, t) -> people.search(q, t) }

    val state =
        combine(query, tagFilter, tagDao.observeAll(), results, combine(people.personTags(), people.dates(), ::Pair)) {
                q,
                t,
                tags,
                found,
                (links, dates)
            ->
            val byId = tags.associateBy { it.id }
            val tagsOf = links.groupBy({ it.personId }, { byId[it.tagId] })
            val datesOf = dates.groupBy { it.personId }
            val rows = found.map { PersonRow(it, tagsOf[it.id].orEmpty().filterNotNull(), lifeSpan(it, datesOf[it.id].orEmpty())) }
            PeopleState(q, t, tags, rows, loaded = true)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PeopleState())

    fun setQuery(q: String) {
        query.value = q
    }

    fun toggleTag(id: String) {
        tagFilter.value = if (tagFilter.value == id) null else id
    }
}

/** The People tab, or full-screen search when [onBack] is set. */
@Composable
fun PeopleScreen(
    onOpen: (String) -> Unit,
    onAdd: (tagId: String?) -> Unit,
    onBack: (() -> Unit)? = null,
    onImport: () -> Unit = {},
    viewModel: PeopleViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    PeopleContent(state, viewModel::setQuery, viewModel::toggleTag, onOpen, onAdd, onBack, onImport)
}

private val NewPersonIcon = strokeIcon("New person", "M14 8a4 4 0 1 1-8 0a4 4 0 1 1 8 0M2 21c1-4 4-6 8-6c2 0 3.5.5 5 1.5M19 14v6M16 17h6")
internal val ContactsBookIcon = strokeIcon(
    "Contacts",
    "M7 3h11a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2zM15.5 10a3 3 0 1 1-6 0a3 3 0 1 1 6 0" +
        "M9 17c1-2 2-3 3.5-3s2.5 1 3.5 3M3 8h4M3 16h4"
)

@Composable
fun PeopleContent(
    state: PeopleState,
    onQuery: (String) -> Unit,
    onTag: (String) -> Unit,
    onOpen: (String) -> Unit,
    onAdd: (tagId: String?) -> Unit,
    onBack: (() -> Unit)?,
    onImport: () -> Unit = {}
) {
    var adding by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    if (onBack != null) LaunchedEffect(Unit) { focus.requestFocus() }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().then(if (onBack != null) Modifier.statusBarsPadding() else Modifier)) {
            Row(Modifier.padding(start = 8.dp, end = 16.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                onBack?.let { IconButton(it) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } }
                OutlinedTextField(
                    state.query,
                    onQuery,
                    Modifier.weight(1f).padding(start = if (onBack == null) 8.dp else 0.dp).focusRequester(focus),
                    placeholder = { Text("Search people", maxLines = 1) },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    trailingIcon = {
                        if (state.query.isNotEmpty()) IconButton({ onQuery("") }) { Icon(Icons.Default.Clear, "Clear search") }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(28.dp)
                )
            }
            val selected = state.tags.firstOrNull { it.id == state.tagFilter }
            val visibleTags = state.tags.filter { it.parentTagId == null || it.parentTagId == state.tagFilter || it.id == state.tagFilter }
            if (visibleTags.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(visibleTags, key = { it.id }) { tag ->
                        FilterChip(
                            selected = tag.id == state.tagFilter,
                            onClick = { onTag(tag.id) },
                            label = { Text(tag.name) },
                            leadingIcon = { Box(Modifier.size(10.dp).clip(CircleShape).background(Color(tag.color))) }
                        )
                    }
                }
            }
            when {
                !state.loaded -> Unit
                state.rows.isEmpty() && state.query.isBlank() && selected == null -> ComingLater("No one here yet. Tap + to add someone.")
                state.rows.isEmpty() -> ComingLater("No matches.")
                else ->
                    LazyColumn(contentPadding = PaddingValues(bottom = 88.dp)) {
                        items(state.rows, key = { it.person.id }) { PersonListItem(it) { onOpen(it.person.id) } }
                    }
            }
        }
        if (onBack == null) {
            FloatingActionButton({ adding = true }, Modifier.align(Alignment.BottomEnd).padding(16.dp)) {
                Icon(Icons.Default.Add, "Add people")
            }
        }
    }
    if (adding) AddSheet({ adding = false }, { onAdd(state.tagFilter) }, onImport)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddSheet(onDismiss: () -> Unit, onNew: () -> Unit, onImport: () -> Unit) {
    ModalBottomSheet(onDismiss) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 16.dp)) {
            Text(
                "Add people",
                Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            listOf(
                Triple(NewPersonIcon, "New person", "Start from a name") to onNew,
                Triple(ContactsBookIcon, "Import from contacts", "Pick people from your phone, linked so numbers stay current") to onImport
            ).forEach { (row, action) ->
                ListItem(
                    headlineContent = { Text(row.second) },
                    supportingContent = { Text(row.third) },
                    leadingContent = { Icon(row.first, null, tint = MaterialTheme.colorScheme.primary) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable {
                        onDismiss()
                        action()
                    }.padding(horizontal = 8.dp)
                )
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
