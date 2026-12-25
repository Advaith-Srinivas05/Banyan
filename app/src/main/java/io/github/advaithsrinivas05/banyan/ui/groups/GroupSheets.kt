package io.github.advaithsrinivas05.banyan.ui.groups

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.advaithsrinivas05.banyan.data.db.Tag
import io.github.advaithsrinivas05.banyan.domain.everyLabel
import io.github.advaithsrinivas05.banyan.ui.common.AccentSwitch
import io.github.advaithsrinivas05.banyan.ui.common.BellIcon
import io.github.advaithsrinivas05.banyan.ui.common.strokeIcon
import io.github.advaithsrinivas05.banyan.ui.edit.tagPalette
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import io.github.advaithsrinivas05.banyan.ui.theme.accentButtonColors
import kotlinx.coroutines.launch

fun peopleLabel(n: Int) = if (n == 1) "1 person" else "$n people"

/** "Every 2 weeks", or "Off" when [days] is null. */
fun keepLabel(days: Int?) = days?.let { everyLabel(it).replaceFirstChar(Char::uppercase) } ?: "Off"

/** The palette as a grid of circles, [selected] ringed. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Swatches(selected: Int, modifier: Modifier = Modifier, onPick: (Int) -> Unit) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        tagPalette.forEachIndexed { i, c ->
            val picked = c == selected
            Box(
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(c))
                    .border(if (picked) 3.dp else 0.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                    .selectable(picked) { onPick(c) }
                    .semantics { contentDescription = "Colour ${i + 1}" }
            )
        }
    }
}

val PaletteIcon = strokeIcon(
    "Colour",
    "M12 21a9 9 0 1 1 9-9c0 2-1.5 3-3 3h-2a2 2 0 0 0-1.5 3.3A1.6 1.6 0 0 1 12 21zM7.5 11h.01M10 7h.01M15 7h.01"
)
private val PencilIcon = strokeIcon("Edit", "M12 20h9M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4z")

/**
 * A group's colour as a rounded square with a small palette badge that says it can be tapped; tapping drops the
 * palette under it.
 */
@Composable
fun ColourSquare(color: Int, size: Dp, name: String, onPick: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val badge = size * 0.45f
    Box {
        Box(
            Modifier
                .size(size)
                .clip(RoundedCornerShape(size / 4))
                .background(Color(color))
                .clickable(role = Role.Button) { open = true }
                .semantics { contentDescription = "Colour of $name" }
        )
        Surface(
            Modifier.align(Alignment.BottomEnd).offset(badge / 3, badge / 3).size(badge),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            shadowElevation = 1.dp
        ) { Icon(PaletteIcon, null, Modifier.padding(badge * 0.18f)) }
        DropdownMenu(open, { open = false }) {
            Swatches(color, Modifier.padding(horizontal = 12.dp, vertical = 4.dp).width(266.dp)) {
                onPick(it)
                open = false
            }
        }
    }
}

/** An icon on a rounded tile in the page colour, as the sheet's rows lead with. */
@Composable
internal fun Tile(icon: ImageVector, tint: Color = MaterialTheme.colorScheme.primary, fill: Color = MaterialTheme.colorScheme.surface) =
    Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(fill), contentAlignment = Alignment.Center) {
        Icon(icon, null, Modifier.size(20.dp), tint = tint)
    }

/** One of the sheet's sections: a lifted card of rows, under its [title] when there is one. */
@Composable
internal fun SheetCard(title: String?, content: @Composable ColumnScope.() -> Unit) {
    title?.let {
        Text(
            it,
            Modifier.padding(start = 32.dp, top = 4.dp, bottom = 6.dp),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    Card(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = LocalContrast.current.cardBorder,
        content = content
    )
}

/** A row of a [SheetCard]; [sub] is a smaller line under [text]. */
@Composable
internal fun CardRow(
    lead: @Composable () -> Unit,
    text: String,
    modifier: Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
    sub: String? = null,
    trail: @Composable () -> Unit = {}
) = Row(
    modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = if (sub == null) 0.dp else 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(14.dp)
) {
    lead()
    Column(Modifier.weight(1f)) {
        Text(text, color = color, style = MaterialTheme.typography.bodyLarge)
        sub?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
    trail()
}

@Composable
internal fun CardDivider() = HorizontalDivider(Modifier.padding(start = 66.dp), color = MaterialTheme.colorScheme.outlineVariant)

@Composable
internal fun Value(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** The group's name as a title with a pencil; tapping either turns it into a field, which Done or the tick closes. */
@Composable
private fun RowScope.NameField(
    value: TextFieldValue,
    editing: Boolean,
    onValue: (TextFieldValue) -> Unit,
    onEdit: () -> Unit,
    onDone: () -> Unit
) {
    val style = MaterialTheme.typography.titleLarge.copy(color = MaterialTheme.colorScheme.onSurface)
    if (!editing) {
        Text(
            value.text.ifBlank { "Name" },
            Modifier.weight(1f).clickable(onClick = onEdit),
            style = style,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        IconButton(onEdit) { Icon(PencilIcon, "Rename", Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant) }
        return
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Column(Modifier.weight(1f)) {
        BasicTextField(
            value,
            onValue,
            Modifier.fillMaxWidth().focusRequester(focus),
            textStyle = style,
            singleLine = true,
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onDone() })
        )
        Box(Modifier.padding(top = 4.dp).fillMaxWidth().height(2.dp).background(MaterialTheme.colorScheme.primary))
    }
    IconButton(onDone) { Icon(Icons.Default.Check, "Done", tint = MaterialTheme.colorScheme.primary) }
}

/**
 * Settings for a group, or for a sub-group of [parent], as cards on a sheet in the page colour. The colour square next
 * to the name drops the palette. A group's sheet lists its [subs]; picking one hides the sheet and calls [onOpenSub].
 * The name is saved by its tick or when the sheet closes.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupSheet(
    tag: Tag,
    parent: Tag?,
    subs: List<Tag>,
    counts: Map<String, Int>,
    keepDays: Int?,
    onRename: (String) -> Unit,
    onRecolour: (Int) -> Unit,
    onKeep: () -> Unit,
    onEveryoneKnows: (Boolean) -> Unit,
    onOpenSub: (Tag) -> Unit,
    onNewSub: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    fun close(then: () -> Unit) {
        scope.launch { sheet.hide() }.invokeOnCompletion { then() }
    }
    var name by remember { mutableStateOf(TextFieldValue(tag.name, TextRange(tag.name.length))) }
    var editing by remember { mutableStateOf(false) }
    val typed by rememberUpdatedState(name.text.trim())
    val saved by rememberUpdatedState(tag.name)
    DisposableEffect(Unit) { onDispose { if (typed.isNotBlank() && typed != saved) onRename(typed) } }
    val accent = MaterialTheme.colorScheme.primary
    ModalBottomSheet(
        onDismiss,
        sheetState = sheet,
        containerColor = MaterialTheme.colorScheme.surface,
        // The default handle pads 22dp above and below; this sheet starts straight into its header.
        dragHandle = {
            Surface(
                Modifier.padding(top = 12.dp, bottom = 12.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                shape = CircleShape
            ) {
                Box(Modifier.size(32.dp, 4.dp))
            }
        }
    ) {
        Column(Modifier.navigationBarsPadding().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
            if (parent != null) {
                Text(
                    "Sub-group of ${parent.name}",
                    Modifier.padding(start = 24.dp, bottom = 4.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                Modifier.padding(start = 24.dp, end = 16.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ColourSquare(tag.color, 44.dp, tag.name, onRecolour)
                NameField(name, editing, { name = it }, { editing = true }) {
                    editing = false
                    if (typed.isNotBlank() && typed != tag.name) onRename(typed)
                }
            }
            SheetCard("People") {
                CardRow({ Tile(BellIcon) }, "Keep in touch", Modifier.clickable(onClick = onKeep)) { Value(keepLabel(keepDays)) }
                if (!tag.isSystem) {
                    val on = tag.everyoneKnows
                    CardDivider()
                    CardRow(
                        { Tile(LinkIcon) },
                        "Everyone knows each other",
                        Modifier.toggleable(on, role = Role.Switch, onValueChange = onEveryoneKnows)
                    ) { AccentSwitch(on) }
                }
            }
            if (parent == null) {
                SheetCard("Sub-groups") {
                    subs.forEach { s ->
                        CardRow(
                            { Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(Color(s.color))) },
                            s.name,
                            Modifier.clickable { close { onOpenSub(s) } }
                        ) { Value("${counts[s.id] ?: 0}") }
                        CardDivider()
                    }
                    CardRow({ Tile(Icons.Default.Add) }, "New sub-group", Modifier.clickable { close(onNewSub) }, accent)
                }
            }
            if (!tag.isSystem) {
                val error = MaterialTheme.colorScheme.error
                SheetCard(null) {
                    CardRow(
                        { Tile(Icons.Default.Delete, error, MaterialTheme.colorScheme.errorContainer) },
                        "Delete ${tag.name}",
                        Modifier.clickable { close(onDelete) },
                        error
                    )
                }
                if (parent != null) {
                    Text(
                        "People in it stay in ${parent.name}.",
                        Modifier.padding(start = 32.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/** The strip under the tabs while sub-group [sub] is open, tinted with its colour. */
@Composable
fun SubStrip(sub: Tag, count: Int, keepDays: Int?, onRecolour: (Int) -> Unit, onSettings: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(
            Color(sub.color).copy(alpha = 0.14f)
        ).padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ColourSquare(sub.color, 32.dp, sub.name, onRecolour)
        Column(Modifier.weight(1f)) {
            Text(sub.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(
                peopleLabel(count) + " · " + if (keepDays == null) "Keep in touch off" else keepLabel(keepDays),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onSettings) { Icon(Icons.Default.Settings, "${sub.name} settings") }
    }
}

/**
 * Ticks the sub-groups [count] picked people should be in. [inCount] is how many of them each sub-group already has: a
 * box is ticked when it has them all and part-ticked when it has some. [onDone] gets the boxes changed, true to add.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickSubGroupsSheet(
    count: Int,
    subs: List<Tag>,
    inCount: Map<String, Int>,
    onNew: () -> Unit,
    onDismiss: () -> Unit,
    onDone: (Map<String, Boolean>) -> Unit
) {
    fun start(id: String) = when (inCount[id] ?: 0) {
        0 -> ToggleableState.Off
        count -> ToggleableState.On
        else -> ToggleableState.Indeterminate
    }
    var boxes by remember { mutableStateOf(subs.associate { it.id to start(it.id) }) }
    val changes = boxes.filter { (id, b) -> b != start(id) && b != ToggleableState.Indeterminate }.mapValues {
        it.value ==
            ToggleableState.On
    }
    ModalBottomSheet(onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.navigationBarsPadding().padding(horizontal = 24.dp).padding(bottom = 16.dp)) {
            Text(
                "Sub-groups for ${peopleLabel(count)}",
                Modifier.padding(bottom = 4.dp),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                Row(
                    Modifier.fillMaxWidth().clickable(onClick = onNew).padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(Icons.Default.Add, null, tint = MaterialTheme.colorScheme.primary)
                    Text("New sub-group", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                }
                subs.forEach { s ->
                    val b = boxes[s.id] ?: ToggleableState.Off
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .triStateToggleable(b, role = Role.Checkbox) {
                                boxes = boxes + (s.id to if (b == ToggleableState.On) ToggleableState.Off else ToggleableState.On)
                            }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(Modifier.size(24.dp).padding(6.dp).clip(CircleShape).background(Color(s.color)))
                        Text(s.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                        TriStateCheckbox(b, null)
                    }
                }
            }
            Button({
                onDone(changes)
            }, Modifier.fillMaxWidth().padding(top = 12.dp), enabled = changes.isNotEmpty(), colors = accentButtonColors()) {
                Text("Done")
            }
        }
    }
}
