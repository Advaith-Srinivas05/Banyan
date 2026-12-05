package io.github.advaithsrinivas05.banyan.ui.person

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.domain.RelationStatus
import io.github.advaithsrinivas05.banyan.domain.RelationType
import io.github.advaithsrinivas05.banyan.domain.RelationType.ADOPTED_CHILD
import io.github.advaithsrinivas05.banyan.domain.RelationType.ADOPTIVE_PARENT
import io.github.advaithsrinivas05.banyan.domain.RelationType.CHILD
import io.github.advaithsrinivas05.banyan.domain.RelationType.CHILD_IN_LAW
import io.github.advaithsrinivas05.banyan.domain.RelationType.CLASSMATE
import io.github.advaithsrinivas05.banyan.domain.RelationType.COLLEAGUE
import io.github.advaithsrinivas05.banyan.domain.RelationType.CUSTOM
import io.github.advaithsrinivas05.banyan.domain.RelationType.FRIEND
import io.github.advaithsrinivas05.banyan.domain.RelationType.HALF_SIBLING
import io.github.advaithsrinivas05.banyan.domain.RelationType.INTRODUCED_BY
import io.github.advaithsrinivas05.banyan.domain.RelationType.INTRODUCER
import io.github.advaithsrinivas05.banyan.domain.RelationType.PARENT
import io.github.advaithsrinivas05.banyan.domain.RelationType.PARENT_IN_LAW
import io.github.advaithsrinivas05.banyan.domain.RelationType.SIBLING
import io.github.advaithsrinivas05.banyan.domain.RelationType.SIBLING_IN_LAW
import io.github.advaithsrinivas05.banyan.domain.RelationType.SPOUSE
import io.github.advaithsrinivas05.banyan.domain.RelationType.STEP_CHILD
import io.github.advaithsrinivas05.banyan.domain.RelationType.STEP_PARENT
import io.github.advaithsrinivas05.banyan.domain.RelationType.STEP_SIBLING
import io.github.advaithsrinivas05.banyan.ui.common.Avatar
import io.github.advaithsrinivas05.banyan.ui.common.displayName
import io.github.advaithsrinivas05.banyan.ui.theme.accentButtonColors
import kotlinx.coroutines.launch

/** How the other person relates to the profile: the type from their side, plus ex status or a custom label. */
data class RelationChoice(val type: RelationType, val status: RelationStatus? = null, val label: String? = null)

private val choiceGroups =
    listOf(
        "Family" to listOf(PARENT, CHILD, SPOUSE, SIBLING).map { RelationChoice(it) },
        "Extended family" to
            listOf(STEP_PARENT, STEP_CHILD, ADOPTIVE_PARENT, ADOPTED_CHILD, HALF_SIBLING, STEP_SIBLING)
                .plus(listOf(PARENT_IN_LAW, CHILD_IN_LAW, SIBLING_IN_LAW))
                .map { RelationChoice(it) }
                .plus(listOf(RelationChoice(SPOUSE, RelationStatus.EX), RelationChoice(SPOUSE, RelationStatus.DIVORCED))),
        "Other" to listOf(FRIEND, COLLEAGUE, CLASSMATE, INTRODUCER, INTRODUCED_BY, CUSTOM).map { RelationChoice(it) }
    )

/**
 * Picks a person (or "New person", passed to [onSave] as null), then how they relate to [profile].
 * When [editing] is set, the person is fixed and only the relation changes. [onSave] returns an error to show, or null to close.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ConnectionSheet(
    profile: Person,
    people: List<Person>,
    editing: Connection?,
    onSave: suspend (Person?, RelationChoice) -> String?,
    onDismiss: () -> Unit
) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var other by remember { mutableStateOf(editing?.other) }
    var isNew by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var choice by remember { mutableStateOf(editing?.choice?.let { if (it.type == CUSTOM) it.copy(label = null) else it }) }
    var custom by remember { mutableStateOf(editing?.choice?.label.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }
    val first = profile.displayName.substringBefore(' ')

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
                    item { PickRow({ isNew = true }) { Icon(Icons.Default.Add, null, Modifier.size(40.dp).padding(8.dp)) } }
                    items(matches, key = { it.id }) { p -> PickRow({ other = p }, p) }
                }
            } else {
                val name = other?.displayName?.substringBefore(' ') ?: "They"
                Text(
                    if (other == null) "How is the new person related to $first?" else "How is $name related to $first?",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Column(
                    Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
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
                                    label = { Text(if (c.type == CUSTOM) "Custom" else roleLabel(c.type, c.status, null, profile)) }
                                )
                            }
                        }
                    }
                    if (choice?.type == CUSTOM) {
                        OutlinedTextField(
                            custom,
                            {
                                custom = it
                                error = null
                            },
                            Modifier.fillMaxWidth(),
                            label = { Text("Label, for example Godmother") },
                            singleLine = true
                        )
                    }
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                val picked = choice?.let { if (it.type == CUSTOM) it.copy(label = custom.trim().ifEmpty { null }) else it }
                Button(
                    {
                        scope.launch {
                            error = onSave(other, picked!!)
                            if (error == null) sheet.hide().also { onDismiss() }
                        }
                    },
                    Modifier.fillMaxWidth(),
                    enabled = picked != null && (picked.type != CUSTOM || picked.label != null),
                    colors = accentButtonColors()
                ) { Text(if (isNew) "Next" else "Save") }
            }
        }
    }
}

@Composable
private fun PickRow(onClick: () -> Unit, person: Person? = null, icon: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (person == null) icon() else Avatar(person, 40.dp)
        Text(person?.displayName ?: "New person", style = MaterialTheme.typography.bodyLarge)
    }
}
