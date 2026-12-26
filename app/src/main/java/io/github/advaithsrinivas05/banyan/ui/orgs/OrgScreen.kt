package io.github.advaithsrinivas05.banyan.ui.orgs

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.advaithsrinivas05.banyan.data.db.OrgUnit
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.ui.common.Avatar
import io.github.advaithsrinivas05.banyan.ui.common.Confirm
import io.github.advaithsrinivas05.banyan.ui.common.displayName
import io.github.advaithsrinivas05.banyan.ui.common.peopleCount
import io.github.advaithsrinivas05.banyan.ui.people.PeoplePick
import io.github.advaithsrinivas05.banyan.ui.people.PeoplePicker
import io.github.advaithsrinivas05.banyan.ui.theme.BarEdge
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import io.github.advaithsrinivas05.banyan.ui.theme.accentButtonColors
import io.github.advaithsrinivas05.banyan.ui.theme.pageTopAppBarColors

/** What can be open over an [OrgScreen]. */
private enum class Over { NEW_UNIT, EDIT, ROLES, MOVE, DELETE, PICK_PEOPLE }

/** What a tap on [OrgContent] asks for. */
internal class OrgActions(
    val onBack: () -> Unit = {},
    val onOpenUnit: (String) -> Unit = {},
    val onMember: (String) -> Unit = {},
    val onOpenPerson: (String) -> Unit = {},
    val onNewUnit: () -> Unit = {},
    val onPickPeople: () -> Unit = {},
    val onNewPerson: () -> Unit = {},
    val onEdit: () -> Unit = {},
    val onRoles: () -> Unit = {},
    val onMove: () -> Unit = {},
    val onDelete: () -> Unit = {}
)

/** An organisation, or a department, team or anything else in one: they all work the same way. */
@Composable
fun OrgScreen(
    viewModel: OrgViewModel,
    onBack: () -> Unit,
    onOpenUnit: (String) -> Unit,
    onOpenPerson: (String) -> Unit,
    onNewPerson: (unit: String) -> Unit
) {
    val loaded = viewModel.state.collectAsStateWithLifecycle().value ?: return
    // Deleted here, or from a page over this one that something it was in was deleted on.
    LaunchedEffect(loaded.page == null) { if (loaded.page == null) onBack() }
    val page = loaded.page ?: return
    var over by remember { mutableStateOf<Over?>(null) }
    var member by rememberSaveable { mutableStateOf<String?>(null) }
    val close = { over = null }
    OrgContent(
        page,
        OrgActions(
            onBack,
            onOpenUnit,
            { member = it },
            onOpenPerson,
            { over = Over.NEW_UNIT },
            { over = Over.PICK_PEOPLE },
            { onNewPerson(page.unit.id) },
            { over = Over.EDIT },
            { over = Over.ROLES },
            { over = Over.MOVE },
            { over = Over.DELETE }
        )
    )
    page.members.firstOrNull { it.person.id == member }?.let { row ->
        MemberSheet(
            page,
            row,
            viewModel::save,
            onRoles = {
                member = null
                over = Over.ROLES
            },
            onProfile = {
                member = null
                onOpenPerson(row.person.id)
            },
            onRemove = {
                member = null
                viewModel.remove(row.person.id)
            }
        ) { member = null }
    }
    when (over) {
        Over.NEW_UNIT -> UnitDialog(inside = true, close) { name, kind, color ->
            close()
            viewModel.addUnit(name, kind, color)
        }
        Over.EDIT -> UnitDialog(inside = page.path.size > 1, close, page.unit) { name, kind, color ->
            close()
            viewModel.edit(name, kind, color)
        }
        Over.ROLES -> RolesSheet(page.org, page.roles, page.orgs.members.mapNotNull { it.roleId }.groupingBy { it }.eachCount(), close) {
            viewModel.setRoles(page.org.id, it)
        }
        Over.MOVE -> ChoiceSheet(
            "Move ${page.unit.name} into",
            page.places.map { u ->
                Choice(u.id, u.name, page.orgs.path(u.id).dropLast(1).joinToString(" › ") { it.name }.ifEmpty { u.kind })
            },
            null,
            close,
            viewModel::move
        )
        Over.DELETE -> Confirm(
            "Delete ${page.unit.name}?",
            (if (page.units.isEmpty()) "" else "Everything inside it goes too. ") + "The people stay in Banyan.",
            "Delete",
            close,
            viewModel::delete
        )
        Over.PICK_PEOPLE -> PeoplePicker(
            PeoplePick.Many("Add to ${page.unit.name}", { "Add ${peopleCount(it)}" }),
            "org ${page.unit.id}",
            close,
            onPickMany = {
                viewModel.addPeople(it)
                close()
            }
        )
        null -> Unit
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OrgContent(page: OrgPage, actions: OrgActions) {
    // 0 the units and people in it, 1 who reports to whom.
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var adding by remember { mutableStateOf(false) }
    val nested = page.path.size > 1
    Scaffold(
        topBar = {
            Column(Modifier.background(LocalContrast.current.bar ?: MaterialTheme.colorScheme.surface)) {
                TopAppBar(
                    title = {
                        Column {
                            Text(page.unit.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Muted("${page.unit.kind}, ${peopleCount(page.total)}")
                        }
                    },
                    navigationIcon = { IconButton(actions.onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                    actions = { UnitMenu(page, nested, actions) },
                    colors = pageTopAppBarColors()
                )
                if (nested) Crumbs(page.path.dropLast(1), actions.onOpenUnit)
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
                    Tab(tab == 0, { tab = 0 }, text = { Text("Structure") })
                    Tab(tab == 1, { tab = 1 }, text = { Text("Who reports to whom", maxLines = 1) })
                }
                BarEdge()
            }
        },
        floatingActionButton = {
            Box {
                FloatingActionButton(
                    { adding = true },
                    containerColor = accentButtonColors().containerColor,
                    contentColor = accentButtonColors().contentColor
                ) { Icon(Icons.Default.Add, "Add") }
                DropdownMenu(adding, { adding = false }) {
                    listOf(
                        "People in Banyan" to actions.onPickPeople,
                        "Someone new" to actions.onNewPerson,
                        "Department or team" to actions.onNewUnit
                    ).forEach { (text, act) ->
                        DropdownMenuItem({ Text(text) }, {
                            adding = false
                            act()
                        })
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp)
        ) {
            if (tab == 0) {
                item { Heading("Departments and teams") }
                items(page.units, key = { "unit " + it.unit.id }) { UnitItem(it) { actions.onOpenUnit(it.unit.id) } }
                item {
                    TextButton(actions.onNewUnit) {
                        Icon(Icons.Default.Add, null)
                        Text("Add a department or team", Modifier.padding(start = 8.dp))
                    }
                }
                item { Heading("People in ${page.unit.name}") }
                items(page.members, key = { "person " + it.person.id }) { m ->
                    PersonItem(m.person, page.describe(m.member) ?: "No role yet", bossNames(m)?.let { "Reports to $it" }) {
                        actions.onMember(m.person.id)
                    }
                }
                if (page.members.isEmpty()) {
                    item { Muted("Nobody is directly in ${page.unit.name} yet. Tap + to add people.", Modifier.padding(8.dp)) }
                }
            } else {
                if (page.chart.isEmpty()) {
                    item {
                        Muted("Add people and give them roles, and who reports to whom shows here.", Modifier.padding(8.dp))
                    }
                }
                items(page.chart, key = { it.seat.person }) { row ->
                    val person = page.people[row.seat.person] ?: return@items
                    val unit = page.allUnits[row.seat.unit]?.name
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Past a few steps the lines stop moving in, so names keep their room.
                        repeat(row.depth.coerceAtMost(6)) {
                            Box(
                                Modifier.padding(
                                    start = 9.dp,
                                    end = 8.dp
                                ).size(1.dp, 60.dp).background(MaterialTheme.colorScheme.outlineVariant)
                            )
                        }
                        // Between several people of the same role, it says so rather than picking one.
                        val between = page.reporting.bosses(row.seat).takeIf { it.size > 1 }?.mapNotNull(page.people::get)
                        PersonItem(
                            person,
                            listOfNotNull(page.roleOn(row), unit).joinToString(" · "),
                            between?.let { all ->
                                "Reports to " + all.take(2).joinToString(" or ") { it.displayName } +
                                    if (all.size > 2) " or others" else ""
                            }
                        ) { actions.onOpenPerson(person.id) }
                    }
                }
            }
        }
    }
}

@Composable
private fun UnitMenu(page: OrgPage, nested: Boolean, actions: OrgActions) = Box {
    var open by remember { mutableStateOf(false) }
    IconButton({ open = true }) { Icon(Icons.Default.MoreVert, "Options for ${page.unit.name}") }
    DropdownMenu(open, { open = false }) {
        listOfNotNull(
            "Edit" to actions.onEdit,
            "Roles" to actions.onRoles,
            ("Move" to actions.onMove).takeIf { nested && page.places.isNotEmpty() },
            "Delete" to actions.onDelete
        ).forEach { (text, act) ->
            DropdownMenuItem({ Text(text) }, {
                open = false
                act()
            })
        }
    }
}

/** What the open unit is inside, each a way back up. */
@Composable
private fun Crumbs(above: List<OrgUnit>, onOpen: (String) -> Unit) = Row(
    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp),
    verticalAlignment = Alignment.CenterVertically
) {
    above.forEach {
        TextButton({ onOpen(it.id) }) { Text(it.name, maxLines = 1) }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Heading(text: String) = Text(
    text,
    Modifier.padding(start = 4.dp, top = 8.dp, bottom = 4.dp),
    style = MaterialTheme.typography.titleSmall,
    fontWeight = FontWeight.SemiBold
)

private fun unitCount(units: Int) = when (units) {
    0 -> null
    1 -> "1 unit inside"
    else -> "$units units inside"
}

@Composable
private fun UnitItem(row: UnitRow, onClick: () -> Unit) = Item(
    { Box(Modifier.size(40.dp).padding(4.dp).clip(RoundedCornerShape(10.dp)).background(Color(row.unit.color))) },
    row.unit.name,
    listOfNotNull(row.unit.kind, peopleCount(row.people), unitCount(row.units)).joinToString(", "),
    onClick = onClick
)

@Composable
private fun PersonItem(person: Person, line: String, second: String?, onClick: () -> Unit) =
    Item({ Avatar(person, 40.dp) }, person.displayName, line, second, onClick)

@Composable
private fun Item(lead: @Composable () -> Unit, title: String, line: String, second: String? = null, onClick: () -> Unit) = Row(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(horizontal = 4.dp, vertical = 8.dp),
    Arrangement.spacedBy(14.dp),
    Alignment.CenterVertically
) {
    lead()
    Column(Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Muted(line)
        second?.let { Muted(it) }
    }
}
