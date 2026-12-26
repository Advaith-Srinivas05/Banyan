package io.github.advaithsrinivas05.banyan.ui.groups

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.advaithsrinivas05.banyan.ui.common.BannerButton
import io.github.advaithsrinivas05.banyan.ui.common.BannerSearch
import io.github.advaithsrinivas05.banyan.ui.common.PeopleSearchField
import io.github.advaithsrinivas05.banyan.ui.common.TabBanner
import io.github.advaithsrinivas05.banyan.ui.common.peopleCount
import io.github.advaithsrinivas05.banyan.ui.people.PersonListItem

/**
 * The Groups page's header. With [onMap] at 0 it's the banner over the cards, which scroll under it. At 1 the banner
 * has slid off the top and its search pill and + float over the map, like the tree's.
 */
@Composable
internal fun GroupsHeader(onMap: () -> Float, line: String, onSearch: () -> Unit, onNew: () -> Unit) {
    val add = rememberVectorPainter(Icons.Default.Add)
    TabBanner(
        "Groups",
        line,
        away = onMap,
        buttons = { BannerButton(add, "New group", onNew) }
    ) { BannerSearch("Find in groups", "Search groups and people", onSearch) }
}

/** Finds groups, organisations and the people in groups by name; with nothing typed it lists them all. */
@Composable
internal fun GroupsSearch(
    index: GroupsIndex,
    onClose: () -> Unit,
    onOpenGroup: (String) -> Unit,
    onOpenOrg: (String) -> Unit = {},
    onPickPerson: (String) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    val q = query.trim()
    val groups = index.groups.filter { it.tag.name.contains(q, ignoreCase = true) }
    val orgs = index.orgs.filter { it.unit.name.contains(q, ignoreCase = true) }
    val people = index.people.filter { matches(it.person, q) }
    BackHandler(onBack = onClose)
    Column(Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
        Row(Modifier.padding(start = 4.dp, end = 16.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClose) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            PeopleSearchField(query, { query = it }, Modifier.weight(1f), "Find in groups", focus = true)
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            if (groups.isNotEmpty()) item { Label("Groups") }
            items(groups, key = { it.tag.id }) { g ->
                HitRow(g.tag.color, g.tag.name, g.parent?.let { "In $it" }, g.count) { onOpenGroup(g.tag.id) }
            }
            if (orgs.isNotEmpty()) item { Label("Organisations") }
            items(orgs, key = { "org " + it.unit.id }) { h ->
                HitRow(h.unit.color, h.unit.name, h.within?.let { "In $it" }, h.count) { onOpenOrg(h.unit.id) }
            }
            if (people.isNotEmpty()) item { Label("People") }
            items(people, key = { "person " + it.person.id }) { PersonListItem(it, false, null, { onPickPerson(it.person.id) }) }
            if (groups.isEmpty() && orgs.isEmpty() && people.isEmpty()) {
                item { Text("No matches.", Modifier.padding(20.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
    }
}

@Composable
private fun Label(text: String) = Text(
    text,
    Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp),
    style = MaterialTheme.typography.labelLarge,
    color = MaterialTheme.colorScheme.onSurfaceVariant
)

@Composable
private fun HitRow(color: Int, name: String, within: String?, count: Int, onClick: () -> Unit) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(Modifier.size(44.dp).padding(4.dp).clip(RoundedCornerShape(10.dp)).background(Color(color)))
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                listOfNotNull(within, peopleCount(count)).joinToString(", "),
                style = MaterialTheme.typography.bodySmall,
                color = muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = muted)
    }
}
