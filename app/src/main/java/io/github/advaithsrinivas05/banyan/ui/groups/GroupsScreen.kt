package io.github.advaithsrinivas05.banyan.ui.groups

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.domain.Point
import io.github.advaithsrinivas05.banyan.ui.common.Avatar
import io.github.advaithsrinivas05.banyan.ui.common.Camera
import io.github.advaithsrinivas05.banyan.ui.common.ToolItem
import io.github.advaithsrinivas05.banyan.ui.common.centred
import io.github.advaithsrinivas05.banyan.ui.common.initials
import io.github.advaithsrinivas05.banyan.ui.common.pill
import io.github.advaithsrinivas05.banyan.ui.common.rememberCirclePhotos
import io.github.advaithsrinivas05.banyan.ui.common.strokeIcon
import io.github.advaithsrinivas05.banyan.ui.edit.NewTagDialog
import io.github.advaithsrinivas05.banyan.ui.person.PersonPeek
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import io.github.advaithsrinivas05.banyan.ui.tree.FitIcon
import io.github.advaithsrinivas05.banyan.ui.tree.treeLabel
import kotlin.math.min
import kotlinx.coroutines.launch

private val CardsIcon = strokeIcon("Cards", "M4 4h7v7H4zM13 4h7v7h-7zM4 13h7v7H4zM13 13h7v7h-7z")
internal val LinkIcon =
    strokeIcon("Link people", "M10 14a4 4 0 0 0 5.7 0l3-3a4 4 0 0 0-5.7-5.7l-1 1M14 10a4 4 0 0 0-5.7 0l-3 3a4 4 0 0 0 5.7 5.7l1-1")
private val MapIcon =
    strokeIcon("Map", "M14 10a5 5 0 1 1-10 0a5 5 0 1 1 10 0M20 10a5 5 0 1 1-10 0a5 5 0 1 1 10 0M17 15a5 5 0 1 1-10 0a5 5 0 1 1 10 0")

// One layout unit (the closest two people sit) on screen at 100%.
private val Spacing = 72.dp
private val Radius = 20.dp
private const val BLOB = 0.68f
private const val SUB_BLOB = 0.52f
private const val LABEL_MIN_SCALE = 0.75f
private const val INITIALS_MIN_SCALE = 0.45f
private const val MIN_SCALE = 0.08f
private const val MAX_SCALE = 2.5f

@Composable
fun GroupsScreen(
    onOpenGroup: (String) -> Unit,
    onOpenPerson: (String) -> Unit,
    onOpenActivity: (String) -> Unit,
    viewModel: GroupsViewModel = hiltViewModel()
) {
    val showMap by viewModel.showMap.collectAsStateWithLifecycle()
    val camera = remember { Camera() }
    val scope = rememberCoroutineScope()
    // Set by the map so the toolbar's Fit all can reach it.
    var fit by remember { mutableStateOf<(suspend () -> Unit)?>(null) }
    var creating by remember { mutableStateOf(false) }
    var filtering by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize()) {
        if (showMap) {
            GroupsMapView(viewModel, camera, onOpenPerson, onOpenActivity) { fit = it }
        } else {
            val cards = viewModel.cards.collectAsStateWithLifecycle().value
            if (cards != null) GroupCards(cards, onOpenGroup) { creating = true }
        }
        Surface(
            Modifier.align(Alignment.BottomCenter).padding(16.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shadowElevation = 6.dp
        ) {
            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                ToolItem(!showMap, CardsIcon, "Cards") { viewModel.setMap(false) }
                ToolItem(showMap, MapIcon, "Map", clickLabel = "Fit all") {
                    if (showMap) scope.launch { fit?.invoke() } else viewModel.setMap(true)
                }
                if (showMap) {
                    VerticalDivider(Modifier.height(28.dp).padding(horizontal = 4.dp))
                    val hidden = viewModel.map.collectAsStateWithLifecycle().value?.hidden.orEmpty().size
                    IconButton({ filtering = true }) {
                        BadgedBox({ if (hidden > 0) Badge { Text("$hidden") } }) {
                            Icon(FilterIcon, if (hidden > 0) "Filter groups, $hidden hidden" else "Filter groups")
                        }
                    }
                    IconButton({ scope.launch { fit?.invoke() } }) { Icon(FitIcon, "Fit all") }
                    var menu by remember { mutableStateOf(false) }
                    Box {
                        IconButton({ menu = true }) { Icon(Icons.Default.MoreVert, "More options") }
                        DropdownMenu(menu, { menu = false }) {
                            DropdownMenuItem({ Text("Reset positions") }, {
                                menu = false
                                viewModel.resetPositions()
                            })
                        }
                    }
                }
            }
        }
    }
    if (filtering) GroupFilterSheet(viewModel) { filtering = false }
    if (creating) {
        val tags = viewModel.cards.collectAsStateWithLifecycle().value.orEmpty().map { it.tag }
        NewTagDialog(tags, onDismiss = { creating = false }, noun = "group") { name, color, parent ->
            viewModel.create(name, color, parent)
            creating = false
        }
    }
}

@Composable
private fun GroupCards(cards: List<GroupCard>, onOpen: (String) -> Unit, onNew: () -> Unit) {
    LazyVerticalGrid(
        GridCells.Fixed(2),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(cards, key = { it.tag.id }) { GroupCardView(it) { onOpen(it.tag.id) } }
        item(key = "new") {
            Box(
                Modifier
                    .heightIn(min = 156.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                    .clickable(onClick = onNew),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Add, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("New group", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GroupCardView(card: GroupCard, onClick: () -> Unit) {
    val color = Color(card.tag.color)
    Card(
        onClick,
        Modifier.heightIn(min = 156.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = LocalContrast.current.cardBorder
    ) {
        Box(Modifier.fillMaxWidth().height(6.dp).background(color))
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(12.dp).clip(CircleShape).background(color))
                Text(card.tag.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(
                if (card.members.size == 1) "1 person" else "${card.members.size} people",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp, bottom = 12.dp)
            )
            AvatarStack(card.members, color)
            if (card.subs.isNotEmpty()) {
                FlowRow(
                    Modifier.padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    card.subs.forEach { SubPill(it.name) }
                }
            }
        }
    }
}

@Composable
internal fun SubPill(name: String) = Text(
    name,
    Modifier.clip(
        RoundedCornerShape(10.dp)
    ).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(horizontal = 8.dp, vertical = 2.dp),
    style = MaterialTheme.typography.labelSmall,
    maxLines = 1
)

/** Up to four overlapping avatars, with a "+N" for the rest. */
@Composable
private fun AvatarStack(people: List<Person>, color: Color) {
    if (people.isEmpty()) {
        Text("No one yet", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    val ring = MaterialTheme.colorScheme.surfaceContainerLow
    Row(horizontalArrangement = Arrangement.spacedBy((-8).dp)) {
        people.take(4).forEach { p -> Avatar(p, 30.dp, Modifier.border(2.dp, ring, CircleShape), color = color) }
        if (people.size > 4) {
            Box(
                Modifier.height(30.dp).widthIn(min = 30.dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh).border(2.dp, ring, CircleShape).padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("+${people.size - 4}", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
            }
        }
    }
}

private val FilterIcon = strokeIcon("Filter groups", "M4 6h16M7 12h10M10 18h4")

/** Shows or hides top-level groups (and everyone only in them) on the map. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GroupFilterSheet(viewModel: GroupsViewModel, onDismiss: () -> Unit) {
    val state = viewModel.map.collectAsStateWithLifecycle().value ?: return
    ModalBottomSheet(onDismiss) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 16.dp)) {
            Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Show groups", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                TextButton(viewModel::showAll, enabled = state.hidden.isNotEmpty()) { Text("Show all") }
            }
            state.groups.forEach { t ->
                val on = t.id !in state.hidden
                ListItem(
                    headlineContent = { Text(t.name) },
                    leadingContent = { Box(Modifier.size(14.dp).clip(CircleShape).background(Color(t.color))) },
                    trailingContent = { Checkbox(on, null) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.toggleable(on, role = Role.Checkbox) { viewModel.toggle(t.id) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GroupsMapView(
    viewModel: GroupsViewModel,
    camera: Camera,
    onOpenPerson: (String) -> Unit,
    onOpenActivity: (String) -> Unit,
    setFit: ((suspend () -> Unit)?) -> Unit
) {
    val state = viewModel.map.collectAsStateWithLifecycle().value ?: return
    val density = LocalDensity.current
    val unit = with(density) { Spacing.toPx() }
    var size by remember { mutableStateOf(IntSize.Zero) }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    val topSpace = with(density) { 16.dp.toPx() }
    val toolbarSpace = with(density) { 88.dp.toPx() }

    fun fitAll(): Triple<Float, Float, Float> {
        val pts = state.positions.keys.map { state.at(it) }
        val pad = BLOB + 0.6f
        val box = Rect(pts.minOf { it.x } - pad, pts.minOf { it.y } - pad, pts.maxOf { it.x } + pad, pts.maxOf { it.y } + pad)
        val h = size.height - topSpace - toolbarSpace
        val s = min(size.width / (box.width * unit), h / (box.height * unit)).coerceIn(MIN_SCALE, 1.5f)
        return Triple(s, size.width / 2f - box.center.x * unit * s, topSpace + h / 2f - box.center.y * unit * s)
    }
    LaunchedEffect(state, size) {
        setFit { fitAll().let { (s, x, y) -> camera.glide(s, x, y) } }
        if (camera.ox.isNaN() && size != IntSize.Zero) fitAll().let { (s, x, y) -> camera.set(s, x, y) }
    }
    // Showing or hiding a group moves everyone, so look at the whole map again.
    var shownFor by remember { mutableStateOf(state.hidden) }
    LaunchedEffect(state.hidden) {
        if (state.hidden != shownFor && size != IntSize.Zero) fitAll().let { (s, x, y) -> camera.glide(s, x, y) }
        shownFor = state.hidden
    }

    Box(Modifier.fillMaxSize().onSizeChanged { size = it }) {
        MapCanvas(state, camera, unit, onTap = { selected = it }, onMove = viewModel::move)
        if (state.positions.size == 1) {
            Text(
                "Add people to groups to see them here.",
                Modifier.align(Alignment.Center).padding(top = 140.dp, start = 32.dp, end = 32.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    val p = selected?.let { state.people[it] }
    if (p != null) {
        ModalBottomSheet({ selected = null }) {
            val phone = viewModel.details(p.id).collectAsStateWithLifecycle(null).value?.phones?.firstOrNull()?.number
            val names = state.blobs.filter { p.id in it.members }.joinToString { it.tag.name }
            PersonPeek(
                p,
                if (p.id == state.meId) "You" else names.ifEmpty { null },
                phone,
                onProfile = {
                    selected = null
                    onOpenPerson(p.id)
                },
                onActivity = {
                    selected = null
                    onOpenActivity(p.id)
                },
                color = state.colors[p.id]?.let { Color(it) } ?: MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@Composable
private fun MapCanvas(state: GroupsMap, camera: Camera, unit: Float, onTap: (String) -> Unit, onMove: (String, Point) -> Unit) {
    val density = LocalDensity.current
    val r = with(density) { Radius.toPx() }
    val moving = remember { mutableStateMapOf<String, Offset>() }
    LaunchedEffect(state.saved) { moving.keys.retainAll { id -> state.saved[id] == null } }
    fun centre(id: String) = moving[id] ?: state.at(id).let { Offset(it.x * unit, it.y * unit) }

    val measurer = rememberTextMeasurer(cacheSize = 0)
    val textColor = MaterialTheme.colorScheme.onBackground
    val labelStyle = TextStyle(fontSize = 13.sp, color = textColor)
    val labels = remember(labelStyle) { HashMap<String, TextLayoutResult>() }
    val labelWidth = Constraints(maxWidth = (unit - with(density) { 8.dp.toPx() }).toInt())
    fun label(text: String) =
        labels.getOrPut(text) { measurer.measure(text, labelStyle, TextOverflow.Ellipsis, maxLines = 1, constraints = labelWidth) }
    val initialsStyle = TextStyle(fontSize = with(density) { (r * 0.7f).toSp() }, fontWeight = FontWeight.SemiBold, color = Color.White)
    val initials = remember { HashMap<String, TextLayoutResult>() }
    val groupNames = remember(state.blobs) {
        state.blobs.associate { b ->
            b.tag.id to
                measurer.measure(b.tag.name, TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color(b.tag.color)))
        }
    }
    val photos = rememberCirclePhotos(state.people.values)
    val page = MaterialTheme.colorScheme.background
    val bubbleDefault = MaterialTheme.colorScheme.secondary
    val accent = LocalContrast.current.accentFill
    val grey = remember { ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) }
    val pillPad = with(density) { 6.dp.toPx() }
    val pillGap = with(density) { 4.dp.toPx() }
    val edge = with(density) { 1.5.dp.toPx() }
    val layer = remember { Paint() }

    fun world(screen: Offset) = Offset((screen.x - camera.ox) / camera.scale, (screen.y - camera.oy) / camera.scale)
    fun hit(world: Offset) = state.positions.keys.firstOrNull { id -> (centre(id) - world).getDistance() <= r * 1.3f }

    Canvas(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTransformGestures { centroid, pan, zoom, _ ->
                    val next = (camera.scale * zoom).coerceIn(MIN_SCALE, MAX_SCALE)
                    camera.set(
                        next,
                        (camera.ox - centroid.x) * (next / camera.scale) + centroid.x + pan.x,
                        (camera.oy - centroid.y) * (next / camera.scale) + centroid.y + pan.y
                    )
                }
            }
            .pointerInput(state) {
                var dragged: String? = null
                detectDragGesturesAfterLongPress(
                    onDragStart = { at -> dragged = hit(world(at))?.also { moving[it] = centre(it) } },
                    onDragEnd = {
                        dragged?.let { id -> moving[id]?.let { onMove(id, Point(it.x / unit, it.y / unit)) } }
                        dragged = null
                    },
                    onDragCancel = {
                        dragged?.let(moving::remove)
                        dragged = null
                    },
                    onDrag = { _, amount -> dragged?.let { id -> moving[id] = centre(id) + amount / camera.scale } }
                )
            }
            .pointerInput(state) { detectTapGestures { tap -> hit(world(tap))?.let(onTap) } }
    ) {
        if (camera.ox.isNaN()) return@Canvas
        val s = camera.scale
        val ox = camera.ox
        val oy = camera.oy
        val view = Rect(-ox / s, -oy / s, (size.width - ox) / s, (size.height - oy) / s).inflate(unit)
        val moved = moving.toMap()
        fun at(id: String) = moved[id] ?: state.at(id).let { Offset(it.x * unit, it.y * unit) }
        val k = 1f / min(s, 1f)

        withTransform({
            translate(ox, oy)
            scale(s, s, Offset.Zero)
        }) {
            // Each blob is the union of a circle around every member. Drawn into its own layer with Src, so where
            // circles overlap the colour is replaced, not stacked: an even edge band around an even light fill.
            for (b in state.blobs) {
                val color = Color(b.tag.color)
                val br = (if (b.sub) SUB_BLOB else BLOB) * unit
                val centres = b.members.map(::at).filter { view.inflate(br).contains(it) }
                if (centres.isEmpty()) continue
                drawIntoCanvas { it.saveLayer(view, layer) }
                centres.forEach { drawCircle(color.copy(alpha = 0.6f), br + edge * k, it, blendMode = BlendMode.Src) }
                centres.forEach { drawCircle(color.copy(alpha = if (b.sub) 0.2f else 0.14f), br, it, blendMode = BlendMode.Src) }
                drawIntoCanvas { it.restore() }
            }
            for ((id, p) in state.people) {
                val c = at(id)
                if (!view.contains(c)) continue
                val alpha = if (p.isDeceased) 0.5f else 1f
                if (id == state.meId) drawCircle(accent, r + 5.dp.toPx(), c, style = Stroke(3.dp.toPx()))
                val photo = photos[id]
                if (photo != null) {
                    drawImage(
                        photo,
                        dstOffset = IntOffset((c.x - r).toInt(), (c.y - r).toInt()),
                        dstSize = IntSize((2 * r).toInt(), (2 * r).toInt()),
                        alpha = alpha,
                        colorFilter = if (p.isDeceased) grey else null
                    )
                } else {
                    drawCircle(state.colors[id]?.let { Color(it) } ?: bubbleDefault, r, c, alpha = alpha)
                    if (s >=
                        INITIALS_MIN_SCALE
                    ) {
                        centred(initials.getOrPut(p.initials) { measurer.measure(p.initials, initialsStyle) }, c, alpha)
                    }
                }
                if (s >= LABEL_MIN_SCALE) pill(label(treeLabel(p)), Offset(c.x, c.y + r + pillGap), page, pillPad, alpha)
            }
            // Group names go on top, on a pill, so bubbles never cover them.
            if (s >= LABEL_MIN_SCALE * 0.6f) {
                for (b in state.blobs) {
                    val top = b.members.map(::at).minByOrNull { it.y } ?: continue
                    val br = (if (b.sub) SUB_BLOB else BLOB) * unit
                    val text = groupNames.getValue(b.tag.id)
                    pill(text, Offset(top.x, top.y - br - text.size.height / 2f), page, pillPad, 1f)
                }
            }
        }
    }
}
