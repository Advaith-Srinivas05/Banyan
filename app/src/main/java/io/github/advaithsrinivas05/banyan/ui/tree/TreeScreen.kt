package io.github.advaithsrinivas05.banyan.ui.tree

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.advaithsrinivas05.banyan.data.TreeLines
import io.github.advaithsrinivas05.banyan.domain.Fold
import io.github.advaithsrinivas05.banyan.ui.common.Avatar
import io.github.advaithsrinivas05.banyan.ui.common.Camera
import io.github.advaithsrinivas05.banyan.ui.common.CanvasPeople
import io.github.advaithsrinivas05.banyan.ui.common.PeopleSearchField
import io.github.advaithsrinivas05.banyan.ui.common.Tile
import io.github.advaithsrinivas05.banyan.ui.common.TileButton
import io.github.advaithsrinivas05.banyan.ui.common.ToolItem
import io.github.advaithsrinivas05.banyan.ui.common.displayName
import io.github.advaithsrinivas05.banyan.ui.common.strokeIcon
import io.github.advaithsrinivas05.banyan.ui.nav.NewLink
import io.github.advaithsrinivas05.banyan.ui.people.PhoneContactsViewModel
import io.github.advaithsrinivas05.banyan.ui.person.AddConnection
import io.github.advaithsrinivas05.banyan.ui.person.ConnectionSheet
import io.github.advaithsrinivas05.banyan.ui.person.PeekAction
import io.github.advaithsrinivas05.banyan.ui.person.PersonPeek
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import io.github.advaithsrinivas05.banyan.ui.theme.accentButtonColors
import kotlin.math.min
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

private const val MIN_SCALE = 0.08f
private const val MAX_SCALE = 2.5f

val FitIcon = strokeIcon("Fit all", "M4 9V4h5M15 4h5v5M20 15v5h-5M9 20H4v-5")
private val MeIcon = strokeIcon("Me", "M21 12a9 9 0 1 1-18 0a9 9 0 1 1 18 0M15 10a3 3 0 1 1-6 0a3 3 0 1 1 6 0M6.5 18.5c2-3.5 9-3.5 11 0")
private val OldestIcon = strokeIcon("Oldest", "M4 4h16M12 20V8M7 13l5-5 5 5")
private val DescendantsIcon = strokeIcon(
    "Descendants",
    "M14.5 5a2.5 2.5 0 1 1-5 0a2.5 2.5 0 1 1 5 0M8.5 19a2.5 2.5 0 1 1-5 0a2.5 2.5 0 1 1 5 0M20.5 19a2.5 2.5 0 1 1-5 0a2.5 2.5 0 1 1 5 0M12 7.5V12M6 16.5V12h12v4.5"
)

private val EveryoneIcon = strokeIcon(
    "Everyone",
    "M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2M13 7a4 4 0 1 1-8 0a4 4 0 1 1 8 0M22 21v-2a4 4 0 0 0-3-3.9M16 3.1a4 4 0 0 1 0 7.8"
)
private val CurvedIcon = strokeIcon("Curved", "M12 3v5c0 5-7 3-7 10v3M12 8c0 5 7 3 7 10v3")
private val SquareIcon = strokeIcon("Square", "M12 3v9M5 21v-9h14v9")

private val UpIcon = strokeIcon("Above", "M12 19V5M6 11l6-6 6 6")
private val DownIcon = strokeIcon("Below", "M12 5v14M6 13l6 6 6-6")

// Room the floating toolbar takes at the bottom, kept clear when fitting the tree.
private val ToolbarSpace = 88.dp

/** Moves the camera but keeps the [tree] on at least the middle half of the [view], so it can't be lost off screen. */
private fun Camera.setWithin(tree: Rect, view: IntSize, s: Float, x: Float, y: Float) {
    val w = view.width.toFloat()
    val h = view.height.toFloat()
    val nx = x.coerceIn(w * 0.25f - tree.right * s, w * 0.75f - tree.left * s)
    set(s, nx, y.coerceIn(h * 0.25f - tree.bottom * s, h * 0.75f - tree.top * s))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TreeScreen(
    onOpenPerson: (String) -> Unit,
    onNewPerson: (NewLink) -> Unit,
    onOpenActivity: (String) -> Unit,
    onFind: (onTree: Set<String>) -> Unit = {},
    jumpTo: String? = null,
    onJumpHandled: () -> Unit = {},
    added: String? = null,
    onAddedHandled: () -> Unit = {},
    viewModel: TreeViewModel = hiltViewModel(),
    phone: PhoneContactsViewModel = hiltViewModel()
) {
    val state = viewModel.state.collectAsStateWithLifecycle().value ?: return
    val lines by viewModel.lines.collectAsStateWithLifecycle()
    val density = LocalDensity.current
    val metrics = remember(density) { TreeMetrics(density) }
    // Both saved, so a page opened over the tree doesn't lose your place on it.
    val camera = rememberSaveable(saver = Camera.Saver) { Camera() }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val morph = rememberSaveable(saver = Morph.Saver) { Morph() }
    val scene = morph.follow(state, metrics.pitch, metrics.row, camera, size)
    LaunchedEffect(morph.runs) {
        if (morph.runs > 0) animate(0f, 1f, animationSpec = tween(350)) { v, _ -> morph.t = v }
    }
    // People whose names stay visible when zoomed out: the user plus anyone tapped or searched for.
    var named by rememberSaveable { mutableStateOf(listOf<String>()) }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    var session by remember { mutableStateOf<DragSession?>(null) }
    // Who was dropped on whom, for the relation sheet: the first is linked to the second.
    var linking by remember { mutableStateOf<Pair<String, String>?>(null) }
    var drawerOpen by rememberSaveable { mutableStateOf(false) }
    // Whose "Add relative" sheet is open, and someone just added, to glide to and name.
    var adding by rememberSaveable { mutableStateOf<String?>(null) }
    var announce by rememberSaveable { mutableStateOf<String?>(null) }
    var ring by remember { mutableStateOf<String?>(null) }
    val snackbar = remember { SnackbarHostState() }
    var drawerBounds by remember { mutableStateOf(Rect.Zero) }
    var box by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val haptics = LocalHapticFeedback.current
    // Touch handlers outlive the composition that made them, so they read the tree through this.
    val live by rememberUpdatedState(scene)

    fun open(id: String) {
        if (id !in named) named = named + id
        selected = id
    }

    fun aim(s: DragSession) {
        if (s.aim(live, camera, metrics.radius, metrics.reach) && s.target != null) {
            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        }
        s.overDrawer = drawerBounds.contains(s.finger)
    }

    fun pickUp(id: String, pointer: PointerId, pressed: Offset, now: Offset, fromDrawer: Boolean) {
        val sc = live
        val tree = sc.state.smallTrees[id]
        val placed = tree?.at != null && !fromDrawer
        val pressedAt = camera.world(pressed)
        val start = when {
            fromDrawer -> mapOf(id to pressedAt)
            placed -> tree.members.associateWith { morph.at(sc, it) }
            else -> mapOf(id to morph.at(sc, id))
        }
        // The bubble keeps the spot that was pressed under the finger; from the drawer it starts centred there.
        session = DragSession(id, pointer, start, pressedAt - start.getValue(id), fromDrawer, placed, tree != null, now).also(::aim)
        haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
    }

    /** People let go glide from where they were dropped back to [scene]'s spot for them. */
    fun glideBack(s: DragSession, spot: Pair<Float, Float>? = null) {
        val shift = s.shift(camera)
        val sc = live
        val nodes = s.members.mapNotNull { m ->
            (sc.state.nodes[m] ?: sc.state.drawer.firstOrNull { it.person.id == m })?.let { m to it }
        }.toMap()
        morph.landing = Landing(s.id, spot, s.start.mapValues { it.value + shift }, nodes)
        if (spot == null || sc.state.positions[s.id] == spot) morph.landInPlace(sc)
    }

    fun drop() {
        val s = session ?: return
        session = null
        when (val d = s.drop(camera)) {
            is Drop.Link -> {
                linking = d.from to d.to
                if (!s.fromDrawer) glideBack(s)
            }
            is Drop.PutBack -> viewModel.unplace(d.id)
            is Drop.Place -> {
                val sc = live
                val spot = viewModel.place(d.id, (d.at.x - sc.origin.x) / sc.pitch, (d.at.y - sc.origin.y) / sc.row)
                glideBack(s, spot)
            }
            Drop.Return -> glideBack(s)
        }
    }
    // A drop whose spot never arrives (it failed to save) stops waiting and glides where things are.
    LaunchedEffect(morph.landing) {
        if (morph.landing != null) {
            delay(1_000)
            morph.landInPlace(live)
        }
    }

    // Holding at an edge during a drag scrolls the tree that way. Not while over someone, so people near an edge can
    // still be reached, and only after the finger has been away from the edges, so a drag that starts there doesn't.
    LaunchedEffect(session) {
        val s = session ?: return@LaunchedEffect
        val edge = with(density) { 48.dp.toPx() }
        val speed = with(density) { 0.6.dp.toPx() }
        var armed = false
        var last = 0L
        while (true) {
            val now = withFrameMillis { it }
            val dt = if (last == 0L) 0L else now - last
            last = now
            val push = edgePush(s.finger, size, edge, speed)
            if (push == Offset.Zero) {
                armed = true
                continue
            }
            if (!armed || s.target != null) continue
            camera.setWithin(live.bounds, size, camera.scale, camera.ox + push.x * dt, camera.oy + push.y * dt)
            aim(s)
        }
    }

    fun look(id: String, at: Float, s: Float = 1f) = with(scene.centre(id)) { Triple(s, size.width / 2f - x * s, size.height * at - y * s) }
    fun start(): Triple<Float, Float, Float> = when (state.view.mode) {
        TreeMode.ME -> look(state.meId, 0.4f)
        TreeMode.OLDEST -> look(state.layout.generation.filterValues { it == 0 }.keys.minBy { state.layout.x.getValue(it) }, 0.2f)
        TreeMode.DESCENDANTS -> look(state.root, 0.2f)
    }
    fun fitAll(): Triple<Float, Float, Float> {
        val pad = with(density) { 56.dp.toPx() }
        val box = scene.bounds.inflate(pad - metrics.pitch)
        val h = size.height - with(density) { ToolbarSpace.toPx() }
        val s = min(size.width / box.width, h / box.height).coerceIn(MIN_SCALE, 1.5f)
        return Triple(s, size.width / 2f - box.center.x * s, h / 2f - box.center.y * s)
    }

    fun showKeeping(id: String, mode: TreeMode, focus: String? = null) {
        morph.pin = id
        viewModel.show(mode, focus)
    }

    // A new view (mode or focus) starts from its own camera spot; returning to the tab keeps where you were.
    var cameraFor by rememberSaveable { mutableStateOf<String?>(null) }
    val viewKey = "${state.view.mode}:${state.root}"
    LaunchedEffect(viewKey, size) {
        if (size == IntSize.Zero || (cameraFor == viewKey && !camera.ox.isNaN())) return@LaunchedEffect
        val fresh = camera.ox.isNaN()
        if (!fresh && morph.keepCamera) {
            morph.keepCamera = false
        } else {
            val (s, x, y) = start()
            if (fresh) camera.set(s, x, y) else camera.glide(s, x, y)
        }
        cameraFor = viewKey
    }
    LaunchedEffect(jumpTo, state, size) {
        val id = jumpTo ?: return@LaunchedEffect
        if (size == IntSize.Zero) return@LaunchedEffect
        when {
            id in state.nodes -> {
                if (id !in named) named = named + id
                val (s, x, y) = look(id, 0.4f, camera.scale.coerceAtLeast(LABEL_MIN_SCALE))
                // Clearing the jump restarts this effect, so the glide runs in the screen's scope to survive that.
                scope.launch { camera.glide(s, x, y) }
                onJumpHandled()
            }
            id in state.family && (state.view.folds.isNotEmpty() || state.view.mode == TreeMode.DESCENDANTS) -> viewModel.reveal()
            else -> {
                onJumpHandled()
                onOpenPerson(id)
            }
        }
    }

    LaunchedEffect(added) {
        if (added != null) {
            announce = added
            onAddedHandled()
        }
    }
    LaunchedEffect(announce, state, size) {
        val id = announce ?: return@LaunchedEffect
        val person = state.people.firstOrNull { it.id == id }
        if (size == IntSize.Zero || person == null) return@LaunchedEffect
        announce = null
        // Clearing announce restarts this effect, so the work runs in the screen's scope.
        scope.launch {
            if (id in state.nodes) {
                if (id !in named) named = named + id
                ring = id
                launch {
                    // Let the tree finish making room for them before checking where they ended up.
                    delay(400)
                    val at = camera.screen(live.centre(id))
                    val edge = with(density) { 72.dp.toPx() }
                    if (at.x !in edge..size.width - edge || at.y !in edge..size.height - edge) {
                        val (sc, x, y) = look(id, 0.4f, camera.scale.coerceAtLeast(LABEL_MIN_SCALE))
                        camera.glide(sc, x, y)
                    }
                    delay(1_500)
                    if (ring == id) ring = null
                }
            }
            val shown = snackbar.showSnackbar("Added ${person.displayName}", "Open profile", withDismissAction = true)
            if (shown == SnackbarResult.ActionPerformed) onOpenPerson(id)
        }
    }

    // TalkBack's stand-ins follow the camera once it stops, rather than being laid out again on every frame of a pan.
    val settled = remember { Camera() }
    LaunchedEffect(camera) {
        snapshotFlow { Triple(camera.scale, camera.ox, camera.oy) }.collectLatest { (s, x, y) ->
            if (!settled.ox.isNaN()) delay(200)
            settled.set(s, x, y)
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .onSizeChanged { size = it }
            .onGloballyPositioned { box = it }
            .followDrag({ session }, { at ->
                session?.let { s ->
                    s.finger = at
                    aim(s)
                }
            }, ::drop)
    ) {
        TreeCanvas(
            scene,
            camera,
            morph,
            metrics,
            named,
            session,
            ring,
            lines == TreeLines.SQUARE,
            Modifier.fillMaxSize().treeGestures(
                person = { p ->
                    val reach = maxOf(metrics.radius * 1.2f, with(density) { 16.dp.toPx() } / camera.scale)
                    live.nearest(camera.world(p), reach)
                },
                onTap = { p ->
                    val sc = live
                    val w = camera.world(p)
                    val badge = sc.state.hidden.keys.firstOrNull { id ->
                        metrics.badgeAt(sc, id)?.let { (it - w).getDistance() <= metrics.badgeGap * 1.5f } == true
                    }
                    if (badge != null) {
                        morph.pin = badge
                        viewModel.fold(badge, null)
                    } else {
                        sc.nearest(w, metrics.radius * 1.2f)?.let(::open)
                    }
                },
                onPickUp = { id, pointer, pressed, now -> pickUp(id, pointer, pressed, now, fromDrawer = false) },
                onMove = { centroid, pan, zoom ->
                    val next = (camera.scale * zoom).coerceIn(MIN_SCALE, MAX_SCALE)
                    camera.setWithin(
                        live.bounds,
                        size,
                        next,
                        (camera.ox - centroid.x) * (next / camera.scale) + centroid.x + pan.x,
                        (camera.oy - centroid.y) * (next / camera.scale) + centroid.y + pan.y
                    )
                }
            )
        )
        CanvasPeople(
            settled,
            metrics.radius,
            remember(scene) {
                state.nodes.mapValues { (id, n) ->
                    val p = n.person
                    val about = listOfNotNull(
                        p.displayName,
                        if (id == state.meId) "you" else state.relation[id],
                        "not in your tree yet".takeIf { id in state.smallTrees },
                        "passed away".takeIf { p.isDeceased }
                    )
                    about.joinToString(", ") to scene.centre(id)
                }
            },
            ::open
        )
        if (state.nodes.size == 1 && state.view.folds.isEmpty()) {
            Card(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = LocalContrast.current.cardBorder
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Your tree is just you so far. Add parents, siblings or a partner under Connections on your profile.")
                    Button({ onOpenPerson(state.meId) }, colors = accentButtonColors()) { Text("Open my profile") }
                }
            }
        } else {
            Toolbar(
                state,
                viewModel,
                // Picking the view you're already in takes the camera back to its starting spot.
                recenter = { scope.launch { start().let { (s, x, y) -> camera.glide(s, x, y) } } },
                fitAll = { scope.launch { fitAll().let { (s, x, y) -> camera.glide(s, x, y) } } },
                leaveLine = { showKeeping(state.root, TreeMode.ME) },
                modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
            )
        }
        // The canvas runs under the status bar; keep the clock readable over it.
        Box(
            Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars)
                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.9f))
        )
        FindPill({ onFind(state.nodes.keys) }, Modifier.align(Alignment.TopStart).statusBarsPadding().padding(12.dp))
        val puttingBack = session?.let { s -> !s.fromDrawer && state.smallTrees[s.id]?.at != null } == true
        if (state.drawer.isNotEmpty() || puttingBack) {
            Drawer(
                state.drawer,
                open = drawerOpen && !puttingBack,
                onOpen = { drawerOpen = it },
                dragging = session?.fromDrawer == true,
                dropHere = puttingBack,
                dropActive = puttingBack && session?.overDrawer == true,
                toBox = { c, at -> box?.localPositionOf(c, at) ?: at },
                onBounds = { drawerBounds = it },
                onTap = ::open,
                onPickUp = { id, pointer, at -> pickUp(id, pointer, at, at, fromDrawer = true) },
                modifier = Modifier.fillMaxSize()
            )
        }
        // Above the toolbar.
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = 88.dp))
    }

    linking?.let { (a, b) ->
        val byId = state.people.associateBy { it.id }
        val other = byId[a]
        val profile = byId[b]
        if (other != null && profile != null) {
            ConnectionSheet(
                profile,
                state.people,
                state.links,
                editing = null,
                onSave = { _, choice, sex, also, _ ->
                    // The tree reflows around who they were linked to, which stays put on screen.
                    morph.pin = b
                    viewModel.link(other, b, choice, sex, also)
                },
                onDismiss = { linking = null },
                start = other
            )
        }
    }

    adding?.let { id -> state.people.firstOrNull { it.id == id } }?.let { profile ->
        AddConnection(
            profile,
            state.people,
            state.links,
            onSave = { other, choice, sex, also, contact ->
                if (other != null) {
                    viewModel.link(other, profile.id, choice, sex, also).also { if (it == null) announce = other.id }
                } else if (contact != null) {
                    val id = phone.addAsRelative(contact.key, profile.id, choice, sex, also)
                    if (id != null) announce = id
                    if (id == null) "That contact is no longer on your phone." else null
                } else {
                    onNewPerson(NewLink(profile.id, choice.type, choice.status, sex, also))
                    null
                }
            },
            onDismiss = { adding = null }
        )
    }

    val node = selected?.let { id -> state.nodes[id] ?: state.drawer.firstOrNull { it.person.id == id } }
    if (node != null) {
        ModalBottomSheet({ selected = null }) {
            PeekSheet(
                node,
                state,
                viewModel,
                // Closed before leaving, or the saved selection reopens the sheet on coming back.
                onOpenProfile = {
                    selected = null
                    onOpenPerson(node.person.id)
                },
                onOpenActivity = {
                    selected = null
                    onOpenActivity(node.person.id)
                },
                onAddRelative = {
                    selected = null
                    adding = node.person.id
                },
                pin = { morph.pin = node.person.id },
                onToggleLine = {
                    val id = node.person.id
                    if (state.view.mode == TreeMode.DESCENDANTS &&
                        state.root == id
                    ) {
                        showKeeping(id, TreeMode.ME)
                    } else {
                        showKeeping(id, TreeMode.DESCENDANTS, id)
                    }
                },
                close = { selected = null }
            )
        }
    }
}

@Composable
private fun Toolbar(
    state: TreeState,
    viewModel: TreeViewModel,
    recenter: () -> Unit,
    fitAll: () -> Unit,
    leaveLine: () -> Unit,
    modifier: Modifier
) {
    var menu by remember { mutableStateOf(false) }
    val lines by viewModel.lines.collectAsStateWithLifecycle()
    val mode = state.view.mode
    fun pick(m: TreeMode) = if (mode == m) recenter() else viewModel.show(m)
    var width by remember { mutableIntStateOf(0) }
    Box(modifier) {
        Surface(
            Modifier.onSizeChanged { width = it.width },
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shadowElevation = 6.dp
        ) {
            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                // While one person's line is shown, their name takes Me's place; tapping it goes back to everyone.
                val focus = state.nodes[state.root]?.label?.takeIf { mode == TreeMode.DESCENDANTS }
                if (focus != null) {
                    ToolItem(true, DescendantsIcon, focus, closable = true, clickLabel = "Show everyone", onClick = leaveLine)
                } else {
                    ToolItem(mode == TreeMode.ME, MeIcon, "Me", clickLabel = "Recenter") { pick(TreeMode.ME) }
                }
                ToolItem(mode == TreeMode.OLDEST, OldestIcon, "Oldest", clickLabel = "Recenter") { pick(TreeMode.OLDEST) }
                VerticalDivider(Modifier.height(28.dp).padding(horizontal = 4.dp))
                IconButton(fitAll) { Icon(FitIcon, "Fit all") }
                IconButton({ menu = true }) { Icon(Icons.Default.MoreVert, "More options") }
            }
        }
        TreeMenu(
            menu,
            { menu = false },
            with(LocalDensity.current) { width.toDp() },
            lines,
            viewModel::setLines,
            onShowEveryone = viewModel::unfoldAll.takeIf { state.view.folds.isNotEmpty() }
        )
    }
}

/** The toolbar's menu: as wide as the toolbar and just above it. Picking lines keeps it open, so both can be tried. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TreeMenu(
    open: Boolean,
    onClose: () -> Unit,
    width: Dp,
    lines: TreeLines,
    onLines: (TreeLines) -> Unit,
    onShowEveryone: (() -> Unit)?
) = DropdownMenu(open, onClose, Modifier.width(width), offset = DpOffset(0.dp, (-8).dp), shape = RoundedCornerShape(18.dp)) {
    DropdownMenuItem(
        { Text("Show everyone") },
        {
            onClose()
            onShowEveryone?.invoke()
        },
        leadingIcon = { Icon(EveryoneIcon, null) },
        enabled = onShowEveryone != null
    )
    HorizontalDivider()
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 4.dp)) {
        TreeLines.entries.forEachIndexed { i, l ->
            SegmentedButton(
                selected = l == lines,
                onClick = { onLines(l) },
                shape = SegmentedButtonDefaults.itemShape(i, TreeLines.entries.size),
                contentPadding = PaddingValues(horizontal = 6.dp),
                icon = { Icon(if (l == TreeLines.CURVED) CurvedIcon else SquareIcon, null, Modifier.size(20.dp)) },
                label = {
                    Text(
                        l.label,
                        Modifier.semantics { contentDescription = "${l.label} lines" },
                        maxLines = 1,
                        autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = 14.sp)
                    )
                }
            )
        }
    }
}

@Composable
private fun PeekSheet(
    node: TreeNode,
    state: TreeState,
    viewModel: TreeViewModel,
    onOpenProfile: () -> Unit,
    onOpenActivity: () -> Unit,
    onAddRelative: () -> Unit,
    pin: () -> Unit,
    onToggleLine: () -> Unit,
    close: () -> Unit
) {
    val p = node.person
    val phone = viewModel.details(p.id).collectAsStateWithLifecycle(null).value?.phones?.firstOrNull()?.number
    PersonPeek(
        p,
        if (p.id == state.meId) "You" else state.relation[p.id],
        phone,
        onOpenProfile,
        onOpenActivity,
        PeekAction(Icons.Default.Add, "Add relative", onAddRelative),
        node.color?.let { Color(it) } ?: MaterialTheme.colorScheme.secondary
    ) {
        val inLine = state.view.mode == TreeMode.DESCENDANTS && state.root == p.id
        val tiles = buildList {
            if (inLine || p.id in state.withChildren) {
                add(Tile(DescendantsIcon, if (inLine) "Show\neveryone" else "Only their\ndescendants", inLine, onToggleLine))
            }
            listOf(Triple(Fold.UP, "above", UpIcon), Triple(Fold.DOWN, "below", DownIcon)).forEach { (f, what, icon) ->
                if (state.view.folds[p.id] == f) {
                    add(Tile(icon, "Show ${state.hidden[p.id] ?: "family"}\n$what", true) { viewModel.fold(p.id, null) })
                } else if ((p.id to f) in state.canFold) {
                    add(Tile(icon, "Hide family\n$what", false) { viewModel.fold(p.id, f) })
                }
            }
        }
        if (tiles.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tiles.forEach { t ->
                    TileButton(t) {
                        pin()
                        t.run()
                        close()
                    }
                }
            }
        }
    }
}

/**
 * Family not in your tree yet: a chip that opens into a panel. Hold someone to drag them out. While a placed small
 * tree is dragged the chip becomes a place to drop it back ([dropHere], lit when [dropActive]). While a drag from the
 * panel is under way ([dragging]) the panel turns invisible but stays composed, so the gesture carries on. While the
 * keyboard is up the panel sits above it and grows to the status bar, so search results stay in view.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Drawer(
    people: List<TreeNode>,
    open: Boolean,
    onOpen: (Boolean) -> Unit,
    dragging: Boolean,
    dropHere: Boolean,
    dropActive: Boolean,
    toBox: (LayoutCoordinates, Offset) -> Offset,
    onBounds: (Rect) -> Unit,
    onTap: (String) -> Unit,
    onPickUp: (String, PointerId, Offset) -> Unit,
    modifier: Modifier
) {
    val contrast = LocalContrast.current
    Box(modifier) {
        if (!open) {
            TrayButton(
                people.size,
                dropHere,
                dropActive,
                { onOpen(true) },
                Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(12.dp).onGloballyPositioned { onBounds(it.boundsInParent()) }
            )
            return@Box
        }
        var query by rememberSaveable { mutableStateOf("") }
        val focus = LocalFocusManager.current
        Surface(
            Modifier
                .align(Alignment.BottomCenter)
                .statusBarsPadding()
                .imePadding()
                .fillMaxWidth()
                .fillMaxHeight(if (WindowInsets.isImeVisible) 1f else 0.5f)
                .graphicsLayer { alpha = if (dragging) 0f else 1f }
                .onGloballyPositioned { onBounds(it.boundsInParent()) },
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shadowElevation = 8.dp,
            border = contrast.cardBorder
        ) {
            Column(Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Not in your tree · ${people.size}",
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    IconButton({ onOpen(false) }) { Icon(Icons.Default.KeyboardArrowDown, "Close") }
                }
                Text(
                    "Hold someone, then drop them on a person to link them, or anywhere to place them.",
                    Modifier.padding(end = 12.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (people.size > 8) {
                    PeopleSearchField(
                        query,
                        { query = it },
                        Modifier.fillMaxWidth().padding(top = 8.dp, end = 12.dp),
                        "Search ${people.size} people"
                    )
                }
                val q = query.trim()
                val shown = people.filter { q.isEmpty() || it.person.displayName.contains(q, true) || it.label.contains(q, true) }
                LazyVerticalGrid(GridCells.Adaptive(76.dp), contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp, end = 12.dp)) {
                    items(shown, key = { it.person.id }) { n ->
                        DrawerPerson(n, toBox, onTap) { id, pointer, at ->
                            focus.clearFocus()
                            onPickUp(id, pointer, at)
                        }
                    }
                }
            }
        }
    }
}

private val TrayIcon = strokeIcon(
    "Not in your tree",
    "M22 12h-6l-2 3h-4l-2-3H2M5.45 5.11L2 12v6a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2v-6l-3.45-6.89A2 2 0 0 0 16.76 4H7.24a2 2 0 0 0-1.79 1.11z"
)

/** Opens the tree's search, which glides to the person picked. */
@Composable
private fun FindPill(onClick: () -> Unit, modifier: Modifier) {
    Surface(
        onClick,
        modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(Modifier.height(44.dp).padding(start = 14.dp, end = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Search, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                "Find in tree",
                Modifier.padding(start = 8.dp),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * The closed drawer: a round tray button with how many are waiting. While a placed small tree is dragged it becomes
 * the place to drop it back ([dropHere]), filled when the drag is over it ([dropActive]).
 */
@Composable
private fun TrayButton(count: Int, dropHere: Boolean, dropActive: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val contrast = LocalContrast.current
    val card = MaterialTheme.colorScheme.surfaceContainerLow
    Box(modifier) {
        Surface(
            onClick,
            Modifier.size(44.dp).semantics {
                contentDescription = if (dropHere) "Drop here to put back" else "$count not in your tree"
            },
            enabled = !dropHere,
            shape = CircleShape,
            color = if (dropActive) contrast.accentFill else card,
            contentColor = if (dropActive) contrast.onAccentFill else MaterialTheme.colorScheme.onSurface,
            shadowElevation = 4.dp,
            border = if (dropHere) BorderStroke(2.dp, contrast.accentFill) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Box(contentAlignment = Alignment.Center) { Icon(TrayIcon, null, Modifier.size(22.dp)) }
        }
        if (!dropHere && count > 0) {
            Text(
                if (count > 99) "99+" else "$count",
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 6.dp, y = (-4).dp)
                    .border(2.dp, card, CircleShape)
                    .padding(2.dp)
                    .background(MaterialTheme.colorScheme.error, CircleShape)
                    .defaultMinSize(minWidth = 18.dp)
                    .padding(horizontal = 5.dp, vertical = 1.dp),
                color = MaterialTheme.colorScheme.onError,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun DrawerPerson(
    n: TreeNode,
    toBox: (LayoutCoordinates, Offset) -> Offset,
    onTap: (String) -> Unit,
    onPickUp: (String, PointerId, Offset) -> Unit
) {
    val id = n.person.id
    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val pickUp by rememberUpdatedState(onPickUp)
    Column(
        Modifier
            .onGloballyPositioned { coords = it }
            .holdToPickUp { pointer, at -> coords?.let { pickUp(id, pointer, toBox(it, at)) } }
            .clickable { onTap(id) }
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Avatar(n.person, 52.dp, color = n.color?.let { Color(it) } ?: MaterialTheme.colorScheme.secondary)
        Text(n.label, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
