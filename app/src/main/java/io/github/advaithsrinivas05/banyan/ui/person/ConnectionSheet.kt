package io.github.advaithsrinivas05.banyan.ui.person

import android.Manifest
import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.Relationship
import io.github.advaithsrinivas05.banyan.data.repo.RelationshipRepository
import io.github.advaithsrinivas05.banyan.data.system.PhoneContact
import io.github.advaithsrinivas05.banyan.domain.FamilyLink
import io.github.advaithsrinivas05.banyan.domain.Link
import io.github.advaithsrinivas05.banyan.domain.LinkProblem
import io.github.advaithsrinivas05.banyan.domain.NEW_PERSON
import io.github.advaithsrinivas05.banyan.domain.RelationStatus
import io.github.advaithsrinivas05.banyan.domain.RelationType
import io.github.advaithsrinivas05.banyan.domain.RelationType.ADOPTED_CHILD
import io.github.advaithsrinivas05.banyan.domain.RelationType.ADOPTIVE_PARENT
import io.github.advaithsrinivas05.banyan.domain.RelationType.CHILD
import io.github.advaithsrinivas05.banyan.domain.RelationType.CHILD_IN_LAW
import io.github.advaithsrinivas05.banyan.domain.RelationType.HALF_SIBLING
import io.github.advaithsrinivas05.banyan.domain.RelationType.KNOWS
import io.github.advaithsrinivas05.banyan.domain.RelationType.PARENT
import io.github.advaithsrinivas05.banyan.domain.RelationType.PARENT_IN_LAW
import io.github.advaithsrinivas05.banyan.domain.RelationType.SIBLING
import io.github.advaithsrinivas05.banyan.domain.RelationType.SIBLING_IN_LAW
import io.github.advaithsrinivas05.banyan.domain.RelationType.SPOUSE
import io.github.advaithsrinivas05.banyan.domain.RelationType.STEP_CHILD
import io.github.advaithsrinivas05.banyan.domain.RelationType.STEP_PARENT
import io.github.advaithsrinivas05.banyan.domain.RelationType.STEP_SIBLING
import io.github.advaithsrinivas05.banyan.domain.Sex
import io.github.advaithsrinivas05.banyan.domain.followOnLinks
import io.github.advaithsrinivas05.banyan.ui.common.Avatar
import io.github.advaithsrinivas05.banyan.ui.common.SexPicker
import io.github.advaithsrinivas05.banyan.ui.common.displayName
import io.github.advaithsrinivas05.banyan.ui.people.ContactsBookIcon
import io.github.advaithsrinivas05.banyan.ui.settings.rememberPermissionAsk
import io.github.advaithsrinivas05.banyan.ui.theme.accentButtonColors
import kotlinx.coroutines.launch

/** How the other person relates to the profile: the type from their side, plus ex status. */
data class RelationChoice(val type: RelationType, val status: RelationStatus? = null)

private val choiceGroups =
    listOf(
        "Family" to listOf(PARENT, CHILD, SPOUSE, SIBLING).map { RelationChoice(it) },
        "Extended family" to
            listOf(STEP_PARENT, STEP_CHILD, ADOPTIVE_PARENT, ADOPTED_CHILD, HALF_SIBLING, STEP_SIBLING)
                .plus(listOf(PARENT_IN_LAW, CHILD_IN_LAW, SIBLING_IN_LAW))
                .map { RelationChoice(it) }
                .plus(listOf(RelationChoice(SPOUSE, RelationStatus.EX), RelationChoice(SPOUSE, RelationStatus.DIVORCED))),
        "Not family" to listOf(RelationChoice(KNOWS))
    )

/**
 * Picks a person (or "New person", passed to [onSave] as null, with an optional sex), then how they relate to
 * [profile], plus any follow-on links worked out from [links] that are still ticked. When [editing] is set, the
 * person is fixed and only the relation changes. [onSave] returns an error to show, or null to close.
 *
 * "From contacts" opens the phone's contact picker: [pickContact] turns its answer into the contact and the person
 * already linked to it. An unlinked contact is passed to [onSave] with a null person, to be added on save.
 * [contactsOn] says whether contacts can be read; [onContactsAnswer] gets Android's answer when they can't.
 * Without [pickContact] there's no "From contacts" row. [start] skips the person step, linking them as new.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ConnectionSheet(
    profile: Person,
    people: List<Person>,
    links: List<FamilyLink>,
    editing: Connection?,
    onSave: suspend (Person?, RelationChoice, Sex?, List<Link>, PhoneContact?) -> String?,
    onDismiss: () -> Unit,
    contactsOn: () -> Boolean = { false },
    onContactsAnswer: (Boolean) -> Unit = {},
    pickContact: (suspend (Uri) -> Pair<PhoneContact, String?>?)? = null,
    start: Person? = null
) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var other by remember { mutableStateOf(editing?.other ?: start) }
    var isNew by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var choice by remember { mutableStateOf(editing?.choice) }
    var error by remember { mutableStateOf<String?>(null) }
    var newSex by remember { mutableStateOf<Sex?>(null) }
    // Follow-on links whose tick the user flipped from its default.
    var flipped by remember { mutableStateOf(setOf<Link>()) }
    val first = profile.displayName.substringBefore(' ')
    val byId = remember(people) { people.associateBy { it.id } }
    var contact by remember { mutableStateOf<PhoneContact?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickContact()) { uri ->
        if (uri != null) {
            scope.launch {
                val (c, linked) = pickContact?.invoke(uri) ?: return@launch run { error = "Couldn't read that contact." }
                when (val p = linked?.let(byId::get)) {
                    null -> {
                        contact = c
                        isNew = true
                    }
                    profile -> error = "That contact is $first's own."
                    else -> other = p
                }
            }
        }
    }
    val openPicker = {
        error = null
        // No contacts app on the phone: nothing to pick from.
        try {
            picker.launch(null)
        } catch (_: ActivityNotFoundException) {
            error = "No contacts app found."
        }
    }
    val ask = rememberPermissionAsk(Manifest.permission.READ_CONTACTS) { granted ->
        onContactsAnswer(granted)
        if (granted) openPicker()
    }

    ModalBottomSheet(onDismiss, sheetState = sheet) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (other == null && !isNew) {
                Text("Add a connection to $first", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    query,
                    { query = it },
                    Modifier.fillMaxWidth(),
                    placeholder = { Text("Search people") },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    singleLine = true,
                    shape = RoundedCornerShape(28.dp)
                )
                val q = query.trim()
                val matches =
                    people.filter {
                        it.id != profile.id &&
                            (q.isEmpty() || it.displayName.contains(q, true) || it.nicknames.orEmpty().contains(q, true))
                    }
                LazyColumn {
                    item {
                        PickRow({ isNew = true }, label = "New person") {
                            Icon(Icons.Default.Add, null, Modifier.size(40.dp).padding(8.dp))
                        }
                    }
                    if (pickContact != null) {
                        item {
                            PickRow({ if (contactsOn()) openPicker() else ask() }, label = "From contacts") {
                                Icon(ContactsBookIcon, null, Modifier.size(40.dp).padding(8.dp))
                            }
                        }
                    }
                    items(matches, key = { it.id }) { p -> PickRow({ other = p }, p) }
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            } else {
                val name = (other?.displayName ?: contact?.name)?.substringBefore(' ')
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "How is ${name ?: "the new person"} related to $first?",
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (isNew) SexPicker(newSex, { newSex = it })
                }
                val otherSex = other?.sex ?: newSex
                val picked = choice
                // Only when adding a current relation; changing an existing one never adds others.
                val suggestions =
                    if (editing != null || picked == null || picked.status != null) {
                        emptyList()
                    } else {
                        followOnLinks(other?.id ?: NEW_PERSON, profile.id, picked.type, links)
                    }
                val scroll = rememberScrollState()
                // The suggestions sit below every chip, so bring them into view when they appear.
                LaunchedEffect(suggestions) { if (suggestions.isNotEmpty()) scroll.animateScrollTo(scroll.maxValue) }
                Column(
                    Modifier.weight(1f, fill = false).verticalScroll(scroll),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    choiceGroups.forEach { (title, choices) ->
                        Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            choices.forEach { c ->
                                FilterChip(
                                    selected = c == choice,
                                    onClick = {
                                        choice = c
                                        error = null
                                    },
                                    label = { Text(roleLabel(c.type, c.status, otherSex)) }
                                )
                            }
                        }
                    }
                    if (suggestions.isNotEmpty()) {
                        Text("Also", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        suggestions.forEach { sug ->
                            val ticked = sug.on != (sug.link in flipped)
                            Row(
                                Modifier.fillMaxWidth().toggleable(ticked, role = Role.Checkbox) {
                                    flipped =
                                        flipped.symmetricToggle(sug.link)
                                },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(ticked, null)
                                Text(describe(sug.link, byId, otherSex), Modifier.padding(start = 8.dp))
                            }
                        }
                    }
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Button(
                    {
                        scope.launch {
                            val also = suggestions.filter { it.on != (it.link in flipped) }.map { it.link }
                            error = onSave(other, picked!!, newSex.takeIf { isNew }, also, contact)
                            if (error == null) sheet.hide().also { onDismiss() }
                        }
                    },
                    Modifier.fillMaxWidth(),
                    enabled = picked != null,
                    colors = accentButtonColors()
                ) { Text(if (isNew && contact == null) "Next" else "Save") }
            }
        }
    }
}

/**
 * Saves "[a] is [choice] of [b]", replacing [existing] when editing, then the ticked follow-on links [also].
 * Returns an error message, or null when saved.
 */
internal suspend fun RelationshipRepository.link(
    a: String,
    b: String,
    choice: RelationChoice,
    also: List<Link>,
    existing: Relationship? = null
): String? {
    val r = (existing ?: Relationship(personA = a, personB = b, type = choice.type))
        .copy(personA = a, personB = b, type = choice.type, status = choice.status)
    val problem = save(r)
    // Follow-ons were checked against existing links when offered; a clash now just skips that one.
    if (problem == null) also.forEach { save(Relationship(personA = it.from, personB = it.to, type = it.type)) }
    return when (problem) {
        null -> null
        LinkProblem.DUPLICATE -> "They're already linked this way."
        LinkProblem.CONTRADICTION -> "They're already linked the other way round."
        LinkProblem.SELF_LINK -> "A person can't be linked to themselves."
    }
}

private fun Set<Link>.symmetricToggle(l: Link) = if (l in this) this - l else this + l

/** "Lakshmi is Meera's mother", naming the person being added "the new person". */
private fun describe(link: Link, byId: Map<String, Person>, newSex: Sex?): String {
    fun name(id: String) = if (id == NEW_PERSON) "the new person" else byId[id]?.displayName?.substringBefore(' ').orEmpty()
    val sex = if (link.from == NEW_PERSON) newSex else byId[link.from]?.sex
    val role = roleLabel(link.type, null, sex).lowercase()
    return "${name(link.from).replaceFirstChar { it.uppercase() }} is ${name(link.to)}'s $role"
}

@Composable
private fun PickRow(onClick: () -> Unit, person: Person? = null, label: String = "", icon: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (person == null) icon() else Avatar(person, 40.dp)
        Text(person?.displayName ?: label, style = MaterialTheme.typography.bodyLarge)
    }
}
