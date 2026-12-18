package io.github.advaithsrinivas05.banyan.ui.groups

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp
import io.github.advaithsrinivas05.banyan.ui.common.PeopleSearchField
import io.github.advaithsrinivas05.banyan.ui.people.PersonListItem
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast

private val ButtonSize = 44.dp

/**
 * The Groups page's header. With [onMap] at 0 it's a title bar over the cards. At 1 the bar has slid off the top and
 * its buttons float over the map, the search icon opened into a pill like the tree's.
 */
@Composable
internal fun GroupsHeader(onMap: () -> Float, counts: String, onSearch: () -> Unit, onNew: () -> Unit, modifier: Modifier = Modifier) {
    val contrast = LocalContrast.current
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Box(modifier.fillMaxWidth()) {
        // A Surface, so cards scrolled under the bar can't be tapped through it.
        Surface(
            Modifier.matchParentSize().graphicsLayer { translationY = -size.height * onMap() },
            color = contrast.bar ?: MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Box(contentAlignment = Alignment.BottomCenter) {
                HorizontalDivider(color = contrast.barEdge ?: MaterialTheme.colorScheme.outlineVariant)
            }
        }
        Box(Modifier.fillMaxWidth().statusBarsPadding().heightIn(min = 64.dp), contentAlignment = Alignment.CenterStart) {
            Column(
                Modifier.padding(start = 20.dp, end = 104.dp, top = 6.dp, bottom = 6.dp).graphicsLayer {
                    alpha = (1 - onMap() * 2.6f).coerceAtLeast(0f)
                    translationX = -14.dp.toPx() * onMap()
                }
            ) {
                Text(
                    "Groups",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(counts, style = MaterialTheme.typography.bodySmall, color = muted)
            }
            HeaderButton(
                onMap,
                onSearch,
                Modifier.layout { pill, limits ->
                    val t = onMap()
                    val closed = ButtonSize.roundToPx()
                    val open = pill.maxIntrinsicWidth(Constraints.Infinity).coerceIn(closed, limits.maxWidth - 72.dp.roundToPx())
                    val width = lerp(closed, open, t)
                    val placed = pill.measure(Constraints.fixedWidth(width))
                    layout(limits.maxWidth, placed.height) {
                        placed.placeRelative(lerp(limits.maxWidth - 98.dp.roundToPx(), 12.dp.roundToPx(), t), (2.dp.toPx() * t).toInt())
                    }
                }
            ) {
                Icon(Icons.Default.Search, "Search groups and people", Modifier.padding(start = 12.dp).size(20.dp), tint = muted)
                Text(
                    "Find in groups",
                    Modifier.padding(start = 8.dp, end = 18.dp).clearAndSetSemantics {}
                        .graphicsLayer { alpha = ((onMap() - 0.45f) / 0.55f).coerceAtLeast(0f) },
                    style = MaterialTheme.typography.bodyLarge,
                    color = muted,
                    maxLines = 1,
                    softWrap = false
                )
            }
            HeaderButton(
                onMap,
                onNew,
                Modifier.align(Alignment.CenterEnd).width(ButtonSize).offset {
                    IntOffset(-lerp(6.dp, 12.dp, onMap()).roundToPx(), (2.dp.toPx() * onMap()).toInt())
                }
            ) { Icon(Icons.Default.Add, "New group", Modifier.padding(start = 11.dp).size(22.dp), tint = muted) }
        }
    }
}

/** A header icon whose round card and shadow fade in as it leaves the title bar. */
@Composable
private fun HeaderButton(onMap: () -> Float, onClick: () -> Unit, modifier: Modifier, content: @Composable RowScope.() -> Unit) {
    Box(modifier.height(ButtonSize)) {
        Box(
            Modifier
                .matchParentSize()
                .graphicsLayer {
                    alpha = (onMap() * 3).coerceAtMost(1f)
                    shadowElevation = 4.dp.toPx() * alpha
                    shape = CircleShape
                    clip = true
                }
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
        )
        Row(
            Modifier.fillMaxSize().clip(CircleShape).clickable(role = Role.Button, onClick = onClick),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

/** Finds groups and the people in them by name; with nothing typed it lists them all. */
@Composable
internal fun GroupsSearch(index: GroupsIndex, onClose: () -> Unit, onOpenGroup: (String) -> Unit, onPickPerson: (String) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val q = query.trim()
    val groups = index.groups.filter { it.tag.name.contains(q, ignoreCase = true) }
    val people = index.people.filter { matches(it.person, q) }
    BackHandler(onBack = onClose)
    Column(Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
        Row(Modifier.padding(start = 4.dp, end = 16.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClose) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            PeopleSearchField(query, { query = it }, Modifier.weight(1f), "Find in groups", focus = true)
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            if (groups.isNotEmpty()) item { Label("Groups") }
            items(groups, key = { it.tag.id }) { GroupHitRow(it) { onOpenGroup(it.tag.id) } }
            if (people.isNotEmpty()) item { Label("People") }
            items(people, key = { "person " + it.person.id }) { PersonListItem(it, false, null, { onPickPerson(it.person.id) }) }
            if (groups.isEmpty() && people.isEmpty()) {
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
private fun GroupHitRow(hit: GroupHit, onClick: () -> Unit) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(Modifier.size(44.dp).padding(4.dp).clip(RoundedCornerShape(10.dp)).background(Color(hit.tag.color)))
        Column(Modifier.weight(1f)) {
            Text(hit.tag.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                listOfNotNull(hit.parent?.let { "In $it" }, peopleCount(hit.count)).joinToString(", "),
                style = MaterialTheme.typography.bodySmall,
                color = muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = muted)
    }
}

internal fun peopleCount(n: Int) = if (n == 1) "1 person" else "$n people"
