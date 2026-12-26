package io.github.advaithsrinivas05.banyan.ui.orgs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import io.github.advaithsrinivas05.banyan.data.db.OrgMember
import io.github.advaithsrinivas05.banyan.data.db.OrgRole
import io.github.advaithsrinivas05.banyan.data.db.OrgUnit
import io.github.advaithsrinivas05.banyan.ui.common.Confirm
import io.github.advaithsrinivas05.banyan.ui.common.displayName
import io.github.advaithsrinivas05.banyan.ui.common.strokeIcon
import io.github.advaithsrinivas05.banyan.ui.edit.tagPalette
import io.github.advaithsrinivas05.banyan.ui.groups.CardDivider
import io.github.advaithsrinivas05.banyan.ui.groups.CardRow
import io.github.advaithsrinivas05.banyan.ui.groups.SheetCard
import io.github.advaithsrinivas05.banyan.ui.groups.Swatches
import io.github.advaithsrinivas05.banyan.ui.groups.Tile
import io.github.advaithsrinivas05.banyan.ui.groups.Value
import io.github.advaithsrinivas05.banyan.ui.settings.ContactIcon

private val ORG_KINDS = listOf("Company", "Organisation", "School", "Charity")
private val UNIT_KINDS = listOf("Department", "Team", "Division", "Branch")

internal val OrgIcon = strokeIcon("Organisation", "M4 21V4h10v17M14 9h6v12M2 21h20M8 8h2M8 12h2M8 16h2M17 13h.01M17 17h.01")
internal val RoleIcon = strokeIcon("Role", "M12 3l2.6 5.3l5.9.9l-4.2 4.1l1 5.8L12 16.4l-5.3 2.7l1-5.8L3.5 9.2l5.9-.9z")
internal val ChartIcon = strokeIcon("Reports to", "M9 3h6v5H9zM3 16h6v5H3zM15 16h6v5h-6zM12 8v4M6 16v-4h12v4")
private val TitleIcon = strokeIcon("Job title", "M4 8h16v11H4zM9 8V5h6v3M4 13h16")
private val UpIcon = strokeIcon("Up", "M6 15l6-6l6 6")
private val DownIcon = strokeIcon("Down", "M6 9l6 6l6-6")

/** Names a new organisation, or a new unit when [inside] something, or changes [editing]. Any kind can be typed in. */
@Composable
internal fun UnitDialog(
    inside: Boolean,
    onDismiss: () -> Unit,
    editing: OrgUnit? = null,
    onDone: (name: String, kind: String, color: Int) -> Unit
) {
    val kinds = if (inside) UNIT_KINDS else ORG_KINDS
    var name by remember { mutableStateOf(editing?.name.orEmpty()) }
    // Null once "Other" is picked, when the kind is what was typed.
    var kind by remember { mutableStateOf(if (editing == null) kinds.first() else editing.kind.takeIf { it in kinds }) }
    var own by remember { mutableStateOf(editing?.kind?.takeIf { it !in kinds }.orEmpty()) }
    var color by remember { mutableIntStateOf(editing?.color ?: tagPalette.first()) }
    val chosen = (kind ?: own).trim()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(editing?.let { "Edit ${it.name}" } ?: if (inside) "New department or team" else "New organisation") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true, keyboardOptions = Words)
                Text("Type", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    kinds.forEach { k -> FilterChip(kind == k, { kind = k }, { Text(k) }) }
                    FilterChip(kind == null, { kind = null }, { Text("Other") })
                }
                if (kind == null) {
                    OutlinedTextField(own, { own = it }, label = { Text("What it's called") }, singleLine = true, keyboardOptions = Words)
                }
                Swatches(color) { color = it }
            }
        },
        confirmButton = {
            TextButton({ onDone(name.trim(), chosen, color) }, enabled = name.isNotBlank() && chosen.isNotEmpty()) {
                Text(if (editing == null) "Create" else "Save")
            }
        },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } }
    )
}

private val Words = KeyboardOptions(capitalization = KeyboardCapitalization.Words)

/** Asks for one line of text, starting with [start]. */
@Composable
private fun TextDialog(title: String, label: String, start: String, canClear: Boolean, onDismiss: () -> Unit, onDone: (String) -> Unit) {
    var text by remember { mutableStateOf(start) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { OutlinedTextField(text, { text = it }, label = { Text(label) }, singleLine = true, keyboardOptions = Words) },
        confirmButton = {
            TextButton({
                onDone(text.trim())
                onDismiss()
            }, enabled = canClear || text.isNotBlank()) { Text("Save") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } }
    )
}

/** One thing to pick in a [ChoiceSheet]. */
internal class Choice<T>(val value: T, val label: String, val detail: String? = null)

/** A sheet of any number of radio choices; a tap picks and closes it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun <T> ChoiceSheet(title: String, choices: List<Choice<T>>, current: T?, onDismiss: () -> Unit, onPick: (T) -> Unit) =
    ModalBottomSheet(onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 16.dp)) {
            SheetTitle(title)
            LazyColumn(Modifier.heightIn(max = 480.dp)) {
                items(choices) { c ->
                    Row(
                        Modifier.fillMaxWidth().selectable(c.value == current, role = Role.RadioButton) {
                            onPick(c.value)
                            onDismiss()
                        }.padding(horizontal = 24.dp, vertical = 10.dp),
                        Arrangement.spacedBy(16.dp),
                        Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(c.label, style = MaterialTheme.typography.bodyLarge)
                            c.detail?.let { Muted(it) }
                        }
                        RadioButton(c.value == current, null)
                    }
                }
            }
        }
    }

@Composable
private fun SheetTitle(text: String) = Text(
    text,
    Modifier.padding(start = 24.dp, end = 24.dp, bottom = 12.dp),
    style = MaterialTheme.typography.titleLarge,
    fontWeight = FontWeight.SemiBold
)

@Composable
internal fun Muted(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

/** Someone's place in the open unit: their role, job title and who they report to, each saved as it's picked. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MemberSheet(
    page: OrgPage,
    row: MemberRow,
    onSave: (OrgMember) -> Unit,
    onRoles: () -> Unit,
    onProfile: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    var roles by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf(false) }
    var boss by remember { mutableStateOf(false) }
    val m = row.member
    val error = MaterialTheme.colorScheme.error
    ModalBottomSheet(
        onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(Modifier.navigationBarsPadding().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
            SheetTitle(row.person.displayName)
            SheetCard("In ${page.unit.name}") {
                CardRow({ Tile(RoleIcon) }, "Role", Modifier.clickable { roles = true }) { Value(row.role ?: "None") }
                CardDivider()
                CardRow({ Tile(TitleIcon) }, "Job title", Modifier.clickable { title = true }) { Value(m.title ?: "Not set") }
                CardDivider()
                CardRow(
                    { Tile(ChartIcon) },
                    "Reports to",
                    Modifier.clickable { boss = true },
                    sub = if (m.reportsTo == null) "Worked out from roles" else "Picked by you"
                ) { Value(bossNames(row) ?: "Nobody") }
            }
            SheetCard(null) {
                CardRow({ Tile(ContactIcon) }, "Open profile", Modifier.clickable(onClick = onProfile))
                CardDivider()
                CardRow(
                    { Tile(Icons.Default.Delete, error, MaterialTheme.colorScheme.errorContainer) },
                    "Remove from ${page.unit.name}",
                    Modifier.clickable(onClick = onRemove),
                    error
                )
            }
        }
    }
    if (roles) {
        val choices = listOf(Choice<String?>(null, "None")) + page.roles.map { Choice<String?>(it.id, it.name) } +
            Choice<String?>(CHANGE_ROLES, "Change the roles…", "Add, rename or reorder them")
        ChoiceSheet<String?>("Role", choices, m.roleId, { roles = false }) {
            if (it == CHANGE_ROLES) onRoles() else onSave(m.copy(roleId = it))
        }
    }
    if (title) {
        TextDialog("Job title", "Such as Senior engineer", m.title.orEmpty(), canClear = true, { title = false }) {
            onSave(m.copy(title = it.ifEmpty { null }))
        }
    }
    if (boss) {
        val choices = listOf(Choice<String?>(null, "Work it out from roles", "The closest role above theirs")) +
            page.possibleBosses(row.person.id).map { p ->
                Choice<String?>(
                    p.id,
                    p.displayName,
                    page.orgs.members.firstOrNull {
                        it.personId == p.id &&
                            page.orgs.path(it.unitId).first() == page.org
                    }?.let(page::describe)
                )
            }
        ChoiceSheet<String?>("${row.person.displayName} reports to", choices, m.reportsTo, { boss = false }) {
            onSave(m.copy(reportsTo = it))
        }
    }
}

private const val CHANGE_ROLES = "change"

/** "Ravi" or, between people with the same role, "Ravi or Meera"; null for nobody. */
internal fun bossNames(row: MemberRow) = row.bosses.takeIf { it.isNotEmpty() }?.let { all ->
    if (all.size > 2) "${all.first().displayName} or ${all.size - 1} others" else all.joinToString(" or ") { it.displayName }
}

/** An organisation's [roles], most senior first, to add to, rename, reorder and delete. [used] is how many have each. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RolesSheet(
    org: OrgUnit,
    roles: List<OrgRole>,
    used: Map<String, Int>,
    onDismiss: () -> Unit,
    onChange: (List<OrgRole>) -> Unit
) {
    var naming by remember { mutableStateOf<OrgRole?>(null) }
    var adding by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<OrgRole?>(null) }
    fun swap(i: Int, j: Int) = onChange(roles.toMutableList().apply { add(j, removeAt(i)) })
    ModalBottomSheet(onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.navigationBarsPadding().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
            SheetTitle("Roles at ${org.name}")
            Muted(
                "Most senior first. People report to the closest role above theirs, unless you pick someone.",
                Modifier.padding(horizontal = 24.dp).padding(bottom = 8.dp)
            )
            roles.forEachIndexed { i, r ->
                Row(
                    Modifier.fillMaxWidth().clickable(onClickLabel = "Rename") { naming = r }.padding(start = 24.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
                        Text(r.name, style = MaterialTheme.typography.bodyLarge)
                        used[r.id]?.let { Muted(if (it == 1) "1 person" else "$it people") }
                    }
                    IconButton({ swap(i, i - 1) }, enabled = i > 0) { Icon(UpIcon, "Move ${r.name} up") }
                    IconButton({ swap(i, i + 1) }, enabled = i < roles.lastIndex) { Icon(DownIcon, "Move ${r.name} down") }
                    IconButton({
                        if (r.id in
                            used
                        ) {
                            deleting = r
                        } else {
                            onChange(roles - r)
                        }
                    }) { Icon(Icons.Default.Delete, "Delete ${r.name}") }
                }
            }
            TextButton({ adding = true }, Modifier.padding(start = 12.dp)) {
                Icon(Icons.Default.Add, null)
                Text("Add a role", Modifier.padding(start = 8.dp))
            }
        }
    }
    naming?.let { r ->
        TextDialog("Rename role", "Name", r.name, canClear = false, { naming = null }) { n ->
            onChange(roles.map { if (it.id == r.id) it.copy(name = n) else it })
        }
    }
    deleting?.let { r ->
        Confirm("Delete ${r.name}?", "Whoever has this role is left without one.", "Delete", { deleting = null }) { onChange(roles - r) }
    }
    if (adding) {
        TextDialog("New role", "Name", "", canClear = false, { adding = false }) {
            onChange(roles + OrgRole(orgId = org.id, name = it, position = roles.size))
        }
    }
}
