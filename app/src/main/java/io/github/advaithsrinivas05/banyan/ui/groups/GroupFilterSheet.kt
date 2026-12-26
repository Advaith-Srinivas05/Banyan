package io.github.advaithsrinivas05.banyan.ui.groups

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.advaithsrinivas05.banyan.data.db.Tag
import io.github.advaithsrinivas05.banyan.ui.common.peopleCount
import io.github.advaithsrinivas05.banyan.ui.people.Pick
import io.github.advaithsrinivas05.banyan.ui.theme.accentButtonColors

/**
 * The picked groups after a tap on [id]. A picked group takes its sub-groups with it: unticking one of them leaves the
 * others picked on their own.
 */
internal fun togglePicked(picked: Set<String>, id: String, tags: List<Tag>): Set<String> {
    val parent = tags.firstOrNull { it.id == id }?.parentTagId
    fun subs(of: String?) = tags.filter { it.parentTagId == of }.map { it.id }.toSet()
    return when {
        id in picked -> picked - id
        parent != null && parent in picked -> picked - parent + (subs(parent) - id)
        else -> picked - subs(id) + id
    }
}

/**
 * Picks which groups a page shows. [groups] are in [groupOrder], each with its [sizes]; sub-groups stay folded away
 * under their group's arrow. [act] runs [action] beside the title, and is null when there's nothing for it to do.
 * [done] closes the sheet, as every pick shows on the page straight away.
 */
@Composable
internal fun GroupFilterSheet(
    title: String,
    groups: List<Tag>,
    sizes: Map<String, Int>,
    picked: Set<String>,
    onToggle: (String) -> Unit,
    action: String,
    act: (() -> Unit)?,
    done: String,
    onDismiss: () -> Unit,
    extra: @Composable ColumnScope.() -> Unit = {}
) = PickedSheet(title, action, act, done, onDismiss, extra) {
    groups.filter { it.parentTagId == null }.forEach { g ->
        key(g.id) { GroupBlock(g, groups.filter { it.parentTagId == g.id }, sizes, picked, onToggle) }
    }
}

/** A sheet of rows to tick, with [action] beside its [title] and [done] to close it. [extra] stays under the rows. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PickedSheet(
    title: String,
    action: String,
    act: (() -> Unit)?,
    done: String,
    onDismiss: () -> Unit,
    extra: @Composable ColumnScope.() -> Unit = {},
    rows: @Composable ColumnScope.() -> Unit
) {
    ModalBottomSheet(onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 16.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                TextButton({ act?.invoke() }, enabled = act != null) { Text(action) }
            }
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                content = rows
            )
            extra()
            Button(
                onDismiss,
                Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 12.dp).heightIn(min = 52.dp),
                colors = accentButtonColors()
            ) { Text(done) }
        }
    }
}

/** A group and, once its arrow is tapped, its sub-groups hanging off it on a line. */
@Composable
private fun GroupBlock(group: Tag, subs: List<Tag>, sizes: Map<String, Int>, picked: Set<String>, onToggle: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val some = subs.filter { it.id in picked }
    val state = when {
        group.id in picked -> ToggleableState.On
        some.isNotEmpty() -> ToggleableState.Indeterminate
        else -> ToggleableState.Off
    }
    val fill by animateColorAsState(
        if (state == ToggleableState.Off) Color.Transparent else MaterialTheme.colorScheme.secondaryContainer,
        label = "picked group"
    )
    // What's unpicked inside a filled block still has to show on the fill.
    val ink = if (state == ToggleableState.Off) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSecondaryContainer
    Column(Modifier.clip(RoundedCornerShape(16.dp)).background(fill)) {
        val line = if (state == ToggleableState.Indeterminate) {
            "Only ${some.joinToString { it.name }}"
        } else {
            listOfNotNull(
                peopleCount(sizes[group.id] ?: 0),
                if (subs.size > 1) "${subs.size} sub-groups" else "1 sub-group".takeIf { subs.isNotEmpty() }
            ).joinToString(", ")
        }
        PickRow(group, 40.dp, state, line, ink, { onToggle(group.id) }) {
            if (subs.isNotEmpty()) {
                val turn by animateFloatAsState(if (open) 180f else 0f, label = "arrow")
                IconButton({ open = !open }) {
                    Icon(
                        Icons.Default.KeyboardArrowDown,
                        if (open) "Hide ${group.name}'s sub-groups" else "Show ${group.name}'s sub-groups",
                        Modifier.graphicsLayer { rotationZ = turn },
                        tint = ink
                    )
                }
            }
        }
        AnimatedVisibility(open) {
            val branch = ink.copy(alpha = 0.55f)
            Column(Modifier.padding(bottom = 6.dp)) {
                subs.forEachIndexed { i, sub ->
                    val on = group.id in picked || sub.id in picked
                    PickRow(
                        sub,
                        30.dp,
                        if (on) ToggleableState.On else ToggleableState.Off,
                        peopleCount(sizes[sub.id] ?: 0),
                        ink,
                        { onToggle(sub.id) },
                        Modifier.drawBehind {
                            // From under the group's tile, curving in to this one, and on down to the next.
                            val x = 32.dp.toPx()
                            val r = 10.dp.toPx()
                            val mid = size.height / 2
                            val path = Path().apply {
                                moveTo(x, 0f)
                                lineTo(x, mid - r)
                                arcTo(Rect(x, mid - 2 * r, x + 2 * r, mid), 180f, -90f, false)
                                lineTo(x + 18.dp.toPx(), mid)
                                if (i < subs.lastIndex) {
                                    moveTo(x, mid - r)
                                    lineTo(x, size.height)
                                }
                            }
                            drawPath(path, branch, style = Stroke(2.dp.toPx()))
                        }.padding(start = 44.dp)
                    )
                }
            }
        }
    }
}

/** A group's coloured tile, name and tick; [end] sits just before the tick. */
@Composable
private fun PickRow(
    group: Tag,
    tile: Dp,
    state: ToggleableState,
    line: String,
    ink: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    end: @Composable () -> Unit = {}
) {
    Row(
        Modifier
            .fillMaxWidth()
            .triStateToggleable(state, role = Role.Checkbox, onClick = onClick)
            .then(modifier)
            .heightIn(min = if (tile < 40.dp) 52.dp else 56.dp)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        Arrangement.spacedBy(14.dp),
        Alignment.CenterVertically
    ) {
        val tint = Color(group.color)
        // The tile doesn't grow with the text size, so neither does its letter.
        val letter = with(LocalDensity.current) { (tile * 0.42f).toSp() }
        Box(Modifier.size(tile).clip(RoundedCornerShape(tile * 0.3f)).background(tint), contentAlignment = Alignment.Center) {
            Text(
                group.name.take(1).uppercase(),
                color = if (tint.luminance() > 0.5f) Color.Black else Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = letter,
                lineHeight = letter
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                group.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                line,
                style = MaterialTheme.typography.bodySmall,
                color = ink.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        end()
        Pick(
            state != ToggleableState.Off,
            if (tile < 40.dp) 22.dp else 26.dp,
            partly = state == ToggleableState.Indeterminate,
            ring = ink.copy(alpha = 0.55f)
        )
    }
}
