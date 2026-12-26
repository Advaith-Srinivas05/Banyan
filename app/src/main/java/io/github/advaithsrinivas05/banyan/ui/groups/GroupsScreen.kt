package io.github.advaithsrinivas05.banyan.ui.groups

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.domain.BUBBLE
import io.github.advaithsrinivas05.banyan.domain.Point
import io.github.advaithsrinivas05.banyan.domain.SEAT_GAP
import io.github.advaithsrinivas05.banyan.domain.VennLayout
import io.github.advaithsrinivas05.banyan.ui.common.Avatar
import io.github.advaithsrinivas05.banyan.ui.common.Camera
import io.github.advaithsrinivas05.banyan.ui.common.CanvasPeople
import io.github.advaithsrinivas05.banyan.ui.common.StatusBarStrip
import io.github.advaithsrinivas05.banyan.ui.common.Tile
import io.github.advaithsrinivas05.banyan.ui.common.TileButton
import io.github.advaithsrinivas05.banyan.ui.common.TipCard
import io.github.advaithsrinivas05.banyan.ui.common.ToolItem
import io.github.advaithsrinivas05.banyan.ui.common.centred
import io.github.advaithsrinivas05.banyan.ui.common.displayName
import io.github.advaithsrinivas05.banyan.ui.common.initials
import io.github.advaithsrinivas05.banyan.ui.common.peopleCount
import io.github.advaithsrinivas05.banyan.ui.common.pill
import io.github.advaithsrinivas05.banyan.ui.common.rememberCirclePhotos
import io.github.advaithsrinivas05.banyan.ui.common.strokeIcon
import io.github.advaithsrinivas05.banyan.ui.common.union
import io.github.advaithsrinivas05.banyan.ui.edit.NewTagDialog
import io.github.advaithsrinivas05.banyan.ui.orgs.OrgIcon
import io.github.advaithsrinivas05.banyan.ui.orgs.UnitDialog
import io.github.advaithsrinivas05.banyan.ui.people.FilterButton
import io.github.advaithsrinivas05.banyan.ui.person.PeekAction
import io.github.advaithsrinivas05.banyan.ui.person.PersonPeek
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import io.github.advaithsrinivas05.banyan.ui.theme.readableOn
import io.github.advaithsrinivas05.banyan.ui.tree.FitIcon
import io.github.advaithsrinivas05.banyan.ui.tree.treeLabel
import kotlin.math.min
import kotlinx.coroutines.launch

private val CardsIcon = strokeIcon("Cards", "M4 4h7v7H4zM13 4h7v7h-7zM4 13h7v7H4zM13 13h7v7h-7z")
private val MapIcon =
    strokeIcon("Map", "M14 10a5 5 0 1 1-10 0a5 5 0 1 1 10 0M20 10a5 5 0 1 1-10 0a5 5 0 1 1 10 0M17 15a5 5 0 1 1-10 0a5 5 0 1 1 10 0")

// One layout unit on screen at 100%; a bubble is BUBBLE units across its radius.
private val MapUnit = 1.5.dp
private const val LABEL_MIN_SCALE = 0.45f
private const val INITIALS_MIN_SCALE = 0.3f
private const val MIN_SCALE = 0.08f
private const val MAX_SCALE = 2.5f

@Composable
fun GroupsScreen(
    onOpenGroup: (String) -> Unit,
    onOpenPerson: (String) -> Unit,
    onOpenActivity: (String) -> Unit,
    onAddPeople: (String) -> Unit,
    onOpenOrg: (String) -> Unit,
    onBanner: (Boolean) -> Unit = {},
    viewModel: GroupsViewModel = hiltViewModel()
) {
    val showMap by viewModel.showMap.collectAsStateWithLifecycle()
    // Saved, so a page opened over the map doesn't lose your place on it.
    val camera = rememberSaveable(saver = Camera.Saver) { Camera() }
    val scope = rememberCoroutineScope()
    // Set by the map so the toolbar's Fit all can reach it.
    var fit by remember { mutableStateOf<(suspend () -> Unit)?>(null) }
    // The + asks which of the two to make.
    var choosing by remember { mutableStateOf(false) }
    var creating by remember { mutableStateOf(false) }
    var creatingOrg by remember { mutableStateOf(false) }
    var filtering by remember { mutableStateOf(false) }
    val grid = rememberLazyGridState()
    var searching by rememberSaveable { mutableStateOf(false) }
    // Someone picked in the search, for the map to glide to.
    var jumpTo by remember { mutableStateOf<String?>(null) }
    // 0 shows the cards and 1 the map; switching moves the header and crossfades the two.
    val move = animateFloatAsState(if (showMap) 1f else 0f, tween(450, easing = LinearOutSlowInEasing), label = "cards to map")
    val mapVisible by remember { derivedStateOf { move.value > 0.2f } }
    val cardsVisible by remember { derivedStateOf { move.value < 0.625f } }
    LaunchedEffect(showMap, searching) { onBanner(!showMap && !searching) }
    if (searching) {
        GroupsSearch(viewModel.index.collectAsStateWithLifecycle().value, { searching = false }, onOpenGroup, onOpenOrg) { id ->
            val map = viewModel.map.value?.takeIf { showMap && id in it.groupsOf }
            if (map == null) {
                onOpenPerson(id)
            } else {
                if (id !in map.layout.seats) viewModel.focus(null)
                jumpTo = id
                searching = false
            }
        }
    } else {
        val cards = viewModel.cards.collectAsStateWithLifecycle().value
        val line = cards?.let { all ->
            val groups = if (all.size == 1) "1 group" else "${all.size} groups"
            "$groups, ${peopleCount(all.flatMap { it.members }.distinctBy { it.id }.size)}"
        }.orEmpty()
        Scaffold(
            contentWindowInsets = WindowInsets(0),
            topBar = { GroupsHeader({ move.value }, line, { searching = true }, { choosing = true }) }
        ) { padding ->
            Box(Modifier.fillMaxSize()) {
                if (showMap || mapVisible) {
                    Box(
                        Modifier.fillMaxSize().graphicsLayer {
                            alpha = ((move.value - 0.2f) / 0.8f).coerceIn(0f, 1f)
                            scaleX = 0.96f + 0.04f * move.value
                            scaleY = scaleX
                        }
                    ) {
                        // Room for the floating pill, which is all that's left of the header on the map.
                        val top = with(LocalDensity.current) { WindowInsets.statusBars.getTop(this) + 64.dp.roundToPx() }
                        GroupsMapView(viewModel, camera, top, jumpTo, { jumpTo = null }, onOpenPerson, onOpenActivity) { fit = it }
                        // The map runs under the status bar; keep the clock readable over it.
                        StatusBarStrip()
                    }
                }
                if (cards != null && (!showMap || cardsVisible)) {
                    Box(Modifier.graphicsLayer { alpha = (1 - move.value * 1.6f).coerceIn(0f, 1f) }) {
                        val orgs by viewModel.orgs.collectAsStateWithLifecycle()
                        GroupCards(cards, orgs, grid, padding.calculateTopPadding(), onOpenGroup, onOpenOrg)
                    }
                }
                Surface(
                    Modifier.align(Alignment.BottomCenter).padding(16.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shadowElevation = 6.dp
                ) {
                    Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        val map = viewModel.map.collectAsStateWithLifecycle().value
                        val focus = map?.focus?.takeIf { showMap }?.let { map.people[it] }
                        // While one person's groups are shown, their name takes the place of Cards and Map, as in the tree.
                        if (focus != null) {
                            ToolItem(true, MapIcon, treeLabel(focus), closable = true, clickLabel = "Show all groups") {
                                viewModel.focus(null)
                            }
                        } else {
                            ToolItem(!showMap, CardsIcon, "Cards") { viewModel.setMap(false) }
                            ToolItem(showMap, MapIcon, "Map", clickLabel = "Fit all") {
                                if (showMap) scope.launch { fit?.invoke() } else viewModel.setMap(true)
                            }
                        }
                        if (showMap) {
                            VerticalDivider(Modifier.height(28.dp).padding(horizontal = 4.dp))
                            val hidden = map?.hidden.orEmpty().size
                            FilterButton(hidden, { filtering = true }, if (hidden > 0) "Filter groups, $hidden hidden" else "Filter groups")
                            IconButton({ scope.launch { fit?.invoke() } }) { Icon(FitIcon, "Fit all") }
                        }
                    }
                }
            }
        }
    }
    if (filtering) MapFilterSheet(viewModel) { filtering = false }
    if (choosing) {
        NewSheet({ choosing = false }, { creating = true }) { creatingOrg = true }
    }
    if (creatingOrg) {
        UnitDialog(inside = false, { creatingOrg = false }) { name, kind, color ->
            creatingOrg = false
            viewModel.createOrg(name, kind, color, onOpenOrg)
        }
    }
    if (creating) {
        val tags = viewModel.cards.collectAsStateWithLifecycle().value.orEmpty().map { it.tag }
        NewTagDialog(tags, onDismiss = { creating = false }, noun = "group") { name, color, parent ->
            creating = false
            onAddPeople(viewModel.create(name, color, parent))
        }
    }
}

/** Asks whether the + makes a group or an organisation. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewSheet(onDismiss: () -> Unit, onGroup: () -> Unit, onOrg: () -> Unit) = ModalBottomSheet(
    onDismiss,
    containerColor = MaterialTheme.colorScheme.surface
) {
    Column(Modifier.navigationBarsPadding().padding(bottom = 16.dp)) {
        SheetCard("Make a new") {
            CardRow(
                { Tile(MapIcon) },
                "Group",
                Modifier.clickable {
                    onDismiss()
                    onGroup()
                },
                sub = "Friends, a club, anyone you like"
            )
            CardDivider()
            CardRow(
                { Tile(OrgIcon) },
                "Organisation",
                Modifier.clickable {
                    onDismiss()
                    onOrg()
                },
                sub = "A company with departments, teams and managers"
            )
        }
    }
}

@Composable
private fun GroupCards(
    cards: List<GroupCard>,
    orgs: List<OrgCard>,
    state: LazyGridState,
    top: Dp,
    onOpen: (String) -> Unit,
    onOpenOrg: (String) -> Unit
) {
    LazyVerticalGrid(
        GridCells.Fixed(2),
        state = state,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top + 12.dp, bottom = 104.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(cards, key = { it.tag.id }) { c -> CardView(c.tag.name, c.tag.color, c.members, c.subs.map { it.name }) { onOpen(c.tag.id) } }
        if (orgs.isNotEmpty()) {
            item(key = "organisations", span = { GridItemSpan(maxLineSpan) }) {
                Text("Organisations", Modifier.padding(start = 4.dp, top = 8.dp), style = MaterialTheme.typography.titleMedium)
            }
            items(orgs, key = { "org " + it.org.id }) { o ->
                CardView(o.org.name, o.org.color, o.members, o.units.map { it.name }) { onOpenOrg(o.org.id) }
            }
        }
    }
}

@Composable
private fun CardView(name: String, tint: Int, members: List<Person>, inside: List<String>, onClick: () -> Unit) {
    val color = Color(tint)
    Card(
        onClick,
        Modifier.heightIn(min = 156.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = LocalContrast.current.cardBorder
    ) {
        Box(Modifier.fillMaxWidth().height(6.dp).background(color))
        Column(Modifier.padding(14.dp)) {
            Text(name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                peopleCount(members.size),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp, bottom = 12.dp)
            )
            AvatarStack(members, color)
            if (inside.isNotEmpty()) {
                FlowRow(
                    Modifier.padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    inside.forEach { SubPill(it) }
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

/** Shows or hides top-level groups (and everyone only in them) on the map. */
@Composable
private fun MapFilterSheet(viewModel: GroupsViewModel, onDismiss: () -> Unit) {
    val state = viewModel.map.collectAsStateWithLifecycle().value ?: return
    val hits = viewModel.index.collectAsStateWithLifecycle().value.groups.filter { it.parent == null }
    val shown = hits.map { it.tag.id }.filter { it !in state.hidden }.toSet()
    GroupFilterSheet(
        "Show on the map",
        hits.map { it.tag },
        hits.associate { it.tag.id to it.count },
        shown,
        viewModel::toggle,
        "Show all",
        (viewModel::showAll).takeIf { state.hidden.isNotEmpty() },
        when (shown.size) {
            0 -> "Done"
            1 -> "Show 1 group"
            else -> "Show ${shown.size} groups"
        },
        onDismiss
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GroupsMapView(
    viewModel: GroupsViewModel,
    camera: Camera,
    topSpace: Int,
    jumpTo: String?,
    onJumped: () -> Unit,
    onOpenPerson: (String) -> Unit,
    onOpenActivity: (String) -> Unit,
    setFit: ((suspend () -> Unit)?) -> Unit
) {
    val state = viewModel.map.collectAsStateWithLifecycle().value ?: return
    val density = LocalDensity.current
    val unit = with(density) { MapUnit.toPx() }
    var size by remember { mutableStateOf(IntSize.Zero) }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    val toolbarSpace = with(density) { 88.dp.toPx() }

    // A new layout blends in from wherever the map is drawn now.
    val glide = remember { Animatable(1f) }
    var from by remember { mutableStateOf(state.layout) }
    var to by remember { mutableStateOf(state.layout) }
    LaunchedEffect(state.layout) {
        if (state.layout == to) return@LaunchedEffect
        // shortcut: a change mid-animation restarts from the last target, a small jump; blend a snapshot if it shows.
        from = to
        to = state.layout
        glide.snapTo(0f)
        glide.animateTo(1f, tween(600, easing = FastOutSlowInEasing))
    }

    fun fitAll(): Triple<Float, Float, Float> {
        val view = bounds(state.layout, unit) ?: Rect(-unit, -unit, unit, unit)
        val h = size.height - topSpace - toolbarSpace
        val s = min(size.width / view.width, h / view.height).coerceIn(MIN_SCALE, 1.5f)
        return Triple(s, size.width / 2f - view.center.x * s, topSpace + h / 2f - view.center.y * s)
    }
    LaunchedEffect(state, size, topSpace) {
        setFit { fitAll().let { (s, x, y) -> camera.glide(s, x, y) } }
        if (camera.ox.isNaN() && size != IntSize.Zero) fitAll().let { (s, x, y) -> camera.set(s, x, y) }
    }
    // Showing or hiding a group, or focusing on someone, moves everyone, so look at the whole map again.
    var shownFor by remember { mutableStateOf(state.hidden to state.focus) }
    LaunchedEffect(state.hidden, state.focus) {
        val moved = (state.hidden to state.focus) != shownFor
        shownFor = state.hidden to state.focus
        if (moved && size != IntSize.Zero && jumpTo == null) fitAll().let { (s, x, y) -> camera.glide(s, x, y) }
    }
    BackHandler(state.focus != null) { viewModel.focus(null) }

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    LaunchedEffect(jumpTo, state.layout, size) {
        val at = state.layout.seats[jumpTo ?: return@LaunchedEffect] ?: return@LaunchedEffect
        if (size == IntSize.Zero) return@LaunchedEffect
        val s = camera.scale.coerceAtLeast(1f)
        val middle = topSpace + (size.height - topSpace - toolbarSpace) / 2
        // Clearing the jump restarts this effect, so the glide runs in the view's scope to survive that.
        scope.launch { camera.glide(s, size.width / 2f - at.x * unit * s, middle - at.y * unit * s) }
        onJumped()
    }
    var linkingFrom by rememberSaveable { mutableStateOf<String?>(null) }
    var removing by remember { mutableStateOf<Pair<String, Target>?>(null) }
    val hintSeen by viewModel.linkHintSeen.collectAsStateWithLifecycle()
    fun first(id: String) = state.people[id]?.let(::treeLabel).orEmpty()
    fun groupName(id: String) = state.tags[id]?.name.orEmpty()
    fun linked(from: String, t: Target) =
        if (t.group) from to t.id in state.groupLinks else (from to t.id) in state.knows || (t.id to from) in state.knows
    fun set(from: String, t: Target, on: Boolean) =
        if (t.group) viewModel.setGroupLink(from, t.id, on) else viewModel.setKnows(from, t.id, on)
    fun describe(from: String, t: Target) =
        if (t.group) "${first(from)} knows everyone in ${groupName(t.id)}" else "${first(from)} and ${first(t.id)} linked"

    /** Adds a link, offering Undo; a link that's already there is removed instead, with Undo too. */
    fun toggle(from: String, t: Target) {
        val on = !linked(from, t)
        set(from, t, on)
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val msg = if (on) describe(from, t) else "Link removed"
            if (snackbar.showSnackbar(msg, "Undo", duration = SnackbarDuration.Long) == SnackbarResult.ActionPerformed) set(from, t, !on)
        }
    }

    /** Marks [a] and [b] as not knowing each other, with Undo. That replaces a link between them, so Undo restores it. */
    fun apart(a: String, b: String) {
        val wasLinked = linked(a, Target(b, false))
        viewModel.setApart(a, b, true)
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val msg = "${first(a)} and ${first(b)} don't know each other"
            if (snackbar.showSnackbar(msg, "Undo", duration = SnackbarDuration.Long) == SnackbarResult.ActionPerformed) {
                if (wasLinked) viewModel.setKnows(a, b, true) else viewModel.setApart(a, b, false)
            }
        }
    }

    Box(Modifier.fillMaxSize().onSizeChanged { size = it }) {
        MapCanvas(
            state,
            camera,
            unit,
            { from },
            { to },
            { glide.value },
            linkingFrom,
            onTap = { selected = it },
            onLinkTap = { t -> linkingFrom?.let { toggle(it, t) } },
            onDrop = { from, t -> if (linked(from, t)) removing = from to t else toggle(from, t) },
            label = { from, t ->
                if (linked(from, t)) {
                    "Already linked"
                } else if (t.group) {
                    "Knows all of ${groupName(t.id)}"
                } else {
                    "Link to ${first(t.id)}"
                }
            }
        )
        if (linkingFrom == null) {
            CanvasPeople(
                camera,
                BUBBLE * unit,
                to.seats.mapNotNull { (id, at) ->
                    val p = state.people[id] ?: return@mapNotNull null
                    val groups = state.groupsOf[id].orEmpty().mapNotNull { state.tags[it]?.name }
                    val about = listOfNotNull(
                        p.displayName,
                        groups.takeIf { it.isNotEmpty() }?.let { "in " + it.joinToString(", ") },
                        "passed away".takeIf { p.isDeceased }
                    )
                    id to (about.joinToString(", ") to Offset(at.x * unit, at.y * unit))
                }.toMap()
            ) { selected = it }
        }
        if (state.layout.seats.isEmpty()) {
            Text(
                "Add people to groups to see them here.",
                Modifier.align(Alignment.Center).padding(horizontal = 32.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Column(
            Modifier.align(Alignment.TopCenter).padding(top = with(density) { topSpace.toDp() } + 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            linkingFrom?.let { id ->
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.inverseSurface, shadowElevation = 4.dp) {
                    Row(Modifier.padding(start = 18.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Tap people ${first(id)} knows", color = MaterialTheme.colorScheme.inverseOnSurface)
                        TextButton({ linkingFrom = null }) { Text("Done", color = MaterialTheme.colorScheme.inversePrimary) }
                    }
                }
            }
        }
        if (!hintSeen && state.layout.seats.size > 2 && linkingFrom == null) {
            TipCard(
                "Show who knows who",
                "Tap someone to see only their groups. Hold someone and drag them onto another person to link them, " +
                    "or onto a group's name if they know everyone in it.",
                viewModel::dismissLinkHint,
                Modifier.align(Alignment.Center)
            )
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = 88.dp))
    }

    removing?.let { (from, t) ->
        AlertDialog(
            { removing = null },
            confirmButton = {
                TextButton({
                    set(from, t, false)
                    removing = null
                }) { Text("Remove") }
            },
            dismissButton = { TextButton({ removing = null }) { Text("Cancel") } },
            title = { Text("Remove link?") },
            text = {
                Text(
                    if (t.group) {
                        "${first(from)} will no longer count as knowing everyone in ${groupName(t.id)}."
                    } else {
                        "${first(from)} and ${first(t.id)} will no longer be linked."
                    }
                )
            }
        )
    }

    val p = selected?.let { state.people[it] }?.takeIf { it.id in state.layout.seats }
    if (p != null) {
        val f = state.focus
        ModalBottomSheet({ selected = null }) {
            val phone = viewModel.details(p.id).collectAsStateWithLifecycle(null).value?.phones?.firstOrNull()?.number
            val mine = state.groupsOf[p.id].orEmpty()
            val subtitle = if (f == null || f == p.id) {
                mine.mapNotNull { state.tags[it]?.name }.joinToString().ifEmpty { null }
            } else {
                val tops = { id: String -> state.groupsOf[id].orEmpty().map { state.tags[it]?.parentTagId ?: it }.toSet() }
                val through = (tops(p.id) intersect tops(f)).mapNotNull { state.tags[it]?.name }
                if (through.isEmpty()) "Knows ${first(f)}" else "Knows ${first(f)} through ${through.joinToString(" and ")}"
            }
            PersonPeek(
                p,
                subtitle,
                phone,
                onProfile = {
                    selected = null
                    onOpenPerson(p.id)
                },
                onActivity = {
                    selected = null
                    onOpenActivity(p.id)
                },
                action = PeekAction(LinkIcon, "Link people") {
                    selected = null
                    linkingFrom = p.id
                },
                color = state.colors[p.id]?.let { Color(it) } ?: MaterialTheme.colorScheme.secondary
            ) {
                val shown = f == p.id
                if (shown || mine.isNotEmpty()) {
                    val t = Tile(MapIcon, if (shown) "Show all\ngroups" else "Only their\ngroups", shown) {
                        viewModel.focus(if (shown) null else p.id)
                    }
                    Row {
                        TileButton(t) {
                            selected = null
                            t.run()
                        }
                    }
                }
                if (f != null && f != p.id) {
                    OutlinedButton(
                        {
                            selected = null
                            apart(f, p.id)
                        },
                        Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                    ) { Text("${first(f)} and ${first(p.id)} don't know each other") }
                }
            }
        }
    }
}

/** What a link is dropped on: a person, or a group's name when [group]. */
private data class Target(val id: String, val group: Boolean)

internal val LinkIcon =
    strokeIcon("Link people", "M10 14a4 4 0 0 0 5.7 0l3-3a4 4 0 0 0-5.7-5.7l-1 1M14 10a4 4 0 0 0-5.7 0l-3 3a4 4 0 0 0 5.7 5.7l1-1")

private fun lerp(a: Point, b: Point, t: Float) = Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)

/** Everything drawn for [l], in pixels at [unit] per layout unit: circles, name pills and seats with their names. */
private fun bounds(l: VennLayout, unit: Float): Rect? {
    if (l.circles.isEmpty() && l.seats.isEmpty()) return null
    val rects = l.circles.values.map { c ->
        Rect(Offset(c.centre.x, c.centre.y), c.radius).union(Rect(Offset(c.label.x, c.label.y), 60f))
    } + l.seats.values.map { Rect(it.x - SEAT_GAP / 2, it.y - BUBBLE, it.x + SEAT_GAP / 2, it.y + BUBBLE + 16) }
    val r = rects.reduce(Rect::union)
    return Rect(r.left * unit, r.top * unit, r.right * unit, r.bottom * unit).inflate(12 * unit)
}

private val House = Path().apply {
    moveTo(-0.6f, 0.05f)
    lineTo(0f, -0.55f)
    lineTo(0.6f, 0.05f)
    moveTo(-0.42f, -0.1f)
    lineTo(-0.42f, 0.5f)
    lineTo(0.42f, 0.5f)
    lineTo(0.42f, -0.1f)
}

/**
 * Draws the map [glide] of the way from layout [from] to [to]: group circles, tethers, people (a ring split into their
 * groups' colours when they're in more than one), then group names on top. Things only in one layout fade.
 */
@Composable
private fun MapCanvas(
    state: GroupsMap,
    camera: Camera,
    unit: Float,
    from: () -> VennLayout,
    to: () -> VennLayout,
    glide: () -> Float,
    linkingFrom: String?,
    onTap: (String) -> Unit,
    onLinkTap: (Target) -> Unit,
    onDrop: (String, Target) -> Unit,
    label: (String, Target) -> String
) {
    val density = LocalDensity.current
    val r = BUBBLE * unit

    /** Where [a] and [b] blend to at [t], and how visible: fading in, fading out or fully there. */
    fun <T> blend(a: T?, b: T?, t: Float, at: (T) -> Point): Pair<Offset, Float>? = when {
        a != null && b != null -> lerp(at(a), at(b), t) to 1f
        b != null -> at(b).let { Offset(it.x, it.y) } to t
        a != null -> at(a).let { Offset(it.x, it.y) } to 1 - t
        else -> null
    }
    fun seat(id: String) = blend(from().seats[id], to().seats[id], glide()) { it }?.let { (o, a) -> o * unit to a }
    fun circle(id: String): Triple<Offset, Float, Float>? {
        val a = from().circles[id]
        val b = to().circles[id]
        val (c, alpha) = blend(a, b, glide()) { it.centre } ?: return null
        val radius = if (a != null && b != null) a.radius + (b.radius - a.radius) * glide() else (b ?: a)!!.radius
        return Triple(c * unit, radius * unit, alpha)
    }
    fun pillAt(id: String) = blend(from().circles[id], to().circles[id], glide()) { it.label }?.let { (o, a) -> o * unit to a }

    val measurer = rememberTextMeasurer(cacheSize = 0)
    val textColor = MaterialTheme.colorScheme.onBackground
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val nameStyle = TextStyle(fontSize = with(density) { (12 * unit).toSp() }, color = textColor)
    val names = remember(nameStyle) { HashMap<String, TextLayoutResult>() }
    val nameWidth = Constraints(maxWidth = (SEAT_GAP * unit * 1.2f).toInt())
    fun name(text: String) =
        names.getOrPut(text) { measurer.measure(text, nameStyle, TextOverflow.Ellipsis, maxLines = 1, constraints = nameWidth) }
    val initialsStyle = TextStyle(fontSize = with(density) { (r * 0.75f).toSp() }, fontWeight = FontWeight.SemiBold, color = Color.White)
    val initials = remember { HashMap<String, TextLayoutResult>() }
    val card = MaterialTheme.colorScheme.surfaceContainerLow
    val pillTexts = remember(card) { HashMap<String, TextLayoutResult>() }
    val alsoText = remember(muted) {
        measurer.measure(
            "Also knows",
            TextStyle(
                fontSize = with(density) {
                    (12 * unit).toSp()
                },
                fontStyle = FontStyle.Italic,
                color = muted
            )
        )
    }
    val photos = rememberCirclePhotos(state.people.values)
    val page = MaterialTheme.colorScheme.background
    val bubbleDefault = MaterialTheme.colorScheme.secondary
    val accent = LocalContrast.current.accentFill
    val familyColor = state.family?.let { Color(it.color) } ?: accent
    val grey = remember { ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) }
    val pillPad = with(density) { 4.dp.toPx() }
    val pillGap = 2 * unit

    fun world(screen: Offset) = Offset((screen.x - camera.ox) / camera.scale, (screen.y - camera.oy) / camera.scale)
    fun hit(world: Offset) = to().seats.keys.firstOrNull { id -> seat(id)?.let { (it.first - world).getDistance() <= r * 1.3f } == true }

    /** The person or group name nearest [world] within snapping distance, other than [from] itself or [from]'s groups. */
    fun targetAt(world: Offset, from: String): Target? {
        val mine = state.groupsOf[from].orEmpty().flatMap { listOfNotNull(it, state.tags[it]?.parentTagId) }.toSet()
        val people = to().seats.keys.filter { it != from }.mapNotNull { id -> seat(id)?.let { Target(id, false) to it.first } }
        val groups = to().circles.keys.filter { it !in mine }.mapNotNull { id -> pillAt(id)?.let { Target(id, true) to it.first } }
        return (people + groups).map { (t, at) -> t to (at - world).getDistance() }
            .filter { it.second <= SEAT_GAP * unit * 0.8f }.minByOrNull { it.second }?.first
    }

    // The person being dragged from and the finger, in screen pixels; the map scrolls while the finger is near an edge.
    var drag by remember { mutableStateOf<Pair<String, Offset>?>(null) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val dragging = drag != null
    LaunchedEffect(dragging) {
        val edge = with(density) { 56.dp.toPx() }
        val speed = with(density) { 12.dp.toPx() }
        while (true) {
            withFrameNanos { }
            val finger = drag?.second ?: break
            fun push(at: Float, end: Float) = when {
                at < edge -> speed * (1 - at / edge)
                at > end - edge -> -speed * (1 - (end - at) / edge)
                else -> 0f
            }
            camera.set(
                camera.scale,
                camera.ox + push(finger.x, canvasSize.width.toFloat()),
                camera.oy + push(finger.y, canvasSize.height.toFloat())
            )
        }
    }
    val latestDrop by rememberUpdatedState(onDrop)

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
            .onSizeChanged { canvasSize = it }
            .pointerInput(state) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { at -> drag = hit(world(at))?.let { it to at } },
                    onDrag = { change, _ -> drag = drag?.copy(second = change.position) },
                    onDragEnd = {
                        drag?.let { (from, finger) -> targetAt(world(finger), from)?.let { latestDrop(from, it) } }
                        drag = null
                    },
                    onDragCancel = { drag = null }
                )
            }
            .pointerInput(state, linkingFrom) {
                detectTapGestures { tap ->
                    val from = linkingFrom
                    if (from == null) hit(world(tap))?.let(onTap) else targetAt(world(tap), from)?.let(onLinkTap)
                }
            }
    ) {
        if (camera.ox.isNaN()) return@Canvas
        val s = camera.scale
        val ox = camera.ox
        val oy = camera.oy
        val view = Rect(-ox / s, -oy / s, (size.width - ox) / s, (size.height - oy) / s).inflate(SEAT_GAP * unit)
        val t = glide()
        val ids = (from().circles.keys + to().circles.keys).toList()
        val seats = (from().seats.keys + to().seats.keys).toList()
        fun tagColor(id: String) = state.tags[id]?.let { Color(it.color) } ?: accent

        withTransform({
            translate(ox, oy)
            scale(s, s, Offset.Zero)
        }) {
            for (pass in 0..1) {
                for (id in ids) {
                    val (c, radius, alpha) = circle(id) ?: continue
                    val sub = state.tags[id]?.parentTagId != null
                    val color = tagColor(id)
                    if (pass == 0) {
                        drawCircle(color, radius, c, alpha = alpha * if (sub) 0.2f else 0.17f)
                    } else {
                        drawCircle(
                            color,
                            radius,
                            c,
                            alpha = alpha * if (sub) 0.8f else 0.45f,
                            style = Stroke(
                                (if (sub) 1.6f else 1.2f) * unit
                            )
                        )
                    }
                }
            }
            // Tethers: a dashed line in the group's colour from someone outside it to its edge.
            for ((id, gs) in to().tethers) {
                val (at, alpha) = seat(id) ?: continue
                for (g in gs) {
                    val (c, radius) = circle(g) ?: continue
                    val d = at - c
                    if (d.getDistance() < 1f) continue
                    val end = c + d / d.getDistance() * (radius - 6 * unit)
                    val w = 1.8f * unit
                    drawLine(
                        tagColor(g),
                        at,
                        end,
                        w,
                        StrokeCap.Round,
                        PathEffect.dashPathEffect(floatArrayOf(4 * unit, 3 * unit)),
                        alpha = alpha * t
                    )
                    drawCircle(tagColor(g), 3 * unit, end, alpha = alpha * t)
                }
            }
            to().alsoRow?.let { y ->
                val left = state.also.mapNotNull { to().seats[it]?.x }.minOrNull() ?: return@let
                drawText(
                    alsoText,
                    topLeft = Offset((left - BUBBLE - 8) * unit - alsoText.size.width, y * unit - alsoText.size.height / 2f),
                    alpha = t
                )
            }
            for (id in seats) {
                val p = state.people[id] ?: continue
                val (c, a) = seat(id) ?: continue
                if (!view.contains(c) || a <= 0f) continue
                val alpha = a * if (p.isDeceased) 0.5f else 1f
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
                    if (s >= INITIALS_MIN_SCALE) {
                        centred(initials.getOrPut(p.initials) { measurer.measure(p.initials, initialsStyle) }, c, alpha)
                    }
                }
                if (id == state.focus) {
                    drawCircle(textColor, r + 1.5f * unit, c, alpha = alpha, style = Stroke(3 * unit))
                } else {
                    val drawn = state.groupsOf[id].orEmpty()
                        .map { g -> if (g in to().circles) g else state.tags[g]?.parentTagId ?: g }.filter { it in to().circles }.distinct()
                    // A group and its sub-group are one segment, in the sub-group's colour, as with the bubble.
                    val ring = drawn.filter { g -> drawn.none { state.tags[it]?.parentTagId == g } }
                    if (ring.size > 1) {
                        val seg = 360f / ring.size
                        val rr = r + 4 * unit
                        ring.forEachIndexed { k, g ->
                            drawArc(
                                tagColor(g),
                                -90f + k * seg + 10f,
                                seg - 20f,
                                false,
                                c - Offset(rr, rr),
                                Size(2 * rr, 2 * rr),
                                alpha = alpha,
                                style = Stroke(3 * unit, cap = StrokeCap.Round)
                            )
                        }
                    }
                }
                if (id in state.familyIds) {
                    val at = c + Offset(r * 0.8f, -r * 0.8f)
                    val br = r * 0.45f
                    drawCircle(card, br, at, alpha = alpha)
                    drawCircle(familyColor, br, at, alpha = alpha, style = Stroke(1.5.dp.toPx()))
                    withTransform({
                        translate(at.x, at.y)
                        scale(br * 0.9f, br * 0.9f, Offset.Zero)
                    }) { drawPath(House, familyColor, alpha = alpha, style = Stroke(2.6f / br, join = StrokeJoin.Round)) }
                }
            }
            // After every bubble, so a neighbour's badge never covers part of a name.
            if (s >= LABEL_MIN_SCALE) {
                for (id in seats) {
                    val p = state.people[id] ?: continue
                    val (c, a) = seat(id) ?: continue
                    if (!view.contains(c) || a <= 0f) continue
                    pill(name(treeLabel(p)), Offset(c.x, c.y + r + pillGap), page, pillPad, a * if (p.isDeceased) 0.5f else 1f)
                }
            }
            (linkingFrom ?: drag?.first)?.let(::seat)?.let {
                drawCircle(accent, r + 9 * unit * 0.6f, it.first, style = Stroke(2.5f * unit))
            }
            // Group names go on top, so bubbles never cover them; in a focus view they carry the count.
            for (id in ids) {
                val tag = state.tags[id] ?: continue
                val (at, alpha) = pillAt(id) ?: continue
                if (!view.contains(at)) continue
                val sub = tag.parentTagId != null
                val color = tagColor(id)
                val count = to().counts[id]?.takeIf { state.focus != null && !sub }
                val text = if (count == null) tag.name else "${tag.name} · $count"
                val layout = pillTexts.getOrPut("$text|$sub|${color.value}") {
                    measurer.measure(
                        text,
                        TextStyle(
                            fontSize = with(density) {
                                ((if (sub) 12 else 14) * unit).toSp()
                            },
                            fontWeight = FontWeight.Bold,
                            color = color.readableOn(card)
                        )
                    )
                }
                val box = Size(layout.size.width + (if (sub) 16 else 20) * unit, (if (sub) 22 else 26) * unit)
                val tl = at - Offset(box.width / 2, box.height / 2)
                drawRoundRect(card, tl, box, CornerRadius(box.height / 2), alpha = alpha)
                drawRoundRect(color, tl, box, CornerRadius(box.height / 2), alpha = alpha, style = Stroke((if (sub) 1.5f else 2f) * unit))
                centred(layout, at, alpha)
            }
            drag?.let { (from, finger) ->
                val start = seat(from)?.first ?: return@let
                val w = world(finger)
                val target = targetAt(w, from)
                val end = target?.let { if (it.group) pillAt(it.id) else seat(it.id) }?.first ?: w
                drawLine(
                    accent,
                    start,
                    end,
                    2.5f * unit,
                    StrokeCap.Round,
                    PathEffect.dashPathEffect(floatArrayOf(8 * unit, 6 * unit))
                )
                if (target != null) {
                    drawCircle(accent, r + 6 * unit, end, style = Stroke(3 * unit))
                    val text = measurer.measure(
                        label(from, target),
                        TextStyle(fontSize = with(density) { (13 * unit).toSp() }, fontWeight = FontWeight.SemiBold, color = Color.White)
                    )
                    val box = Size(text.size.width + 16 * unit, text.size.height + 6 * unit)
                    val at = end - Offset(box.width / 2, r * 2.4f + box.height)
                    drawRoundRect(textColor, at, box, CornerRadius(box.height / 2))
                    centred(text, at + Offset(box.width / 2, box.height / 2), 1f)
                }
            }
        }
    }
}
