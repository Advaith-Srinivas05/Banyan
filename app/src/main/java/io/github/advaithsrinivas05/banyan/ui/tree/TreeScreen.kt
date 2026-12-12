package io.github.advaithsrinivas05.banyan.ui.tree

import androidx.compose.animation.core.animate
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.advaithsrinivas05.banyan.data.TreeLines
import io.github.advaithsrinivas05.banyan.domain.FamilyLayout
import io.github.advaithsrinivas05.banyan.domain.Fold
import io.github.advaithsrinivas05.banyan.domain.LineKind
import io.github.advaithsrinivas05.banyan.domain.RelationType
import io.github.advaithsrinivas05.banyan.domain.Sex
import io.github.advaithsrinivas05.banyan.ui.common.Avatar
import io.github.advaithsrinivas05.banyan.ui.common.Camera
import io.github.advaithsrinivas05.banyan.ui.common.CanvasPeople
import io.github.advaithsrinivas05.banyan.ui.common.FemaleIcon
import io.github.advaithsrinivas05.banyan.ui.common.MaleIcon
import io.github.advaithsrinivas05.banyan.ui.common.Tile
import io.github.advaithsrinivas05.banyan.ui.common.TileButton
import io.github.advaithsrinivas05.banyan.ui.common.ToolItem
import io.github.advaithsrinivas05.banyan.ui.common.centred
import io.github.advaithsrinivas05.banyan.ui.common.displayName
import io.github.advaithsrinivas05.banyan.ui.common.initials
import io.github.advaithsrinivas05.banyan.ui.common.pill
import io.github.advaithsrinivas05.banyan.ui.common.rememberCirclePhotos
import io.github.advaithsrinivas05.banyan.ui.common.strokeIcon
import io.github.advaithsrinivas05.banyan.ui.nav.NewLink
import io.github.advaithsrinivas05.banyan.ui.people.PhoneContactsViewModel
import io.github.advaithsrinivas05.banyan.ui.person.ConnectionSheet
import io.github.advaithsrinivas05.banyan.ui.person.PeekAction
import io.github.advaithsrinivas05.banyan.ui.person.PersonPeek
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import io.github.advaithsrinivas05.banyan.ui.theme.accentButtonColors
import kotlin.math.abs
import kotlin.math.min
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val Pitch = 88.dp
private val RowHeight = 150.dp
private val Radius = 26.dp

// How far a held bubble floats above the finger, and how near on screen it must come to someone to link to them.
private val Lift = 56.dp
private val Reach = 40.dp

// Names are drawn at this size at 100% and scale with the tree; below this zoom they'd be too small to read.
private const val LABEL_MIN_SCALE = 0.75f
private const val INITIALS_MIN_SCALE = 0.45f
private const val MIN_SCALE = 0.08f
private const val MAX_SCALE = 2.5f

val FitIcon = strokeIcon("Fit all", "M4 9V4h5M15 4h5v5M20 15v5h-5M9 20H4v-5")
private val MeIcon = strokeIcon("Me", "M21 12a9 9 0 1 1-18 0a9 9 0 1 1 18 0M15 10a3 3 0 1 1-6 0a3 3 0 1 1 6 0M6.5 18.5c2-3.5 9-3.5 11 0")
private val OldestIcon = strokeIcon("Oldest", "M4 4h16M12 20V8M7 13l5-5 5 5")
private val DescendantsIcon = strokeIcon(
    "Descendants",
    "M14.5 5a2.5 2.5 0 1 1-5 0a2.5 2.5 0 1 1 5 0M8.5 19a2.5 2.5 0 1 1-5 0a2.5 2.5 0 1 1 5 0M20.5 19a2.5 2.5 0 1 1-5 0a2.5 2.5 0 1 1 5 0M12 7.5V12M6 16.5V12h12v4.5"
)

private val UpIcon = strokeIcon("Above", "M12 19V5M6 11l6-6 6 6")
private val DownIcon = strokeIcon("Below", "M12 5v14M6 13l6 6 6-6")

// Room the floating toolbar takes at the bottom, kept clear when fitting the tree.
private val ToolbarSpace = 88.dp

/**
 * A person held and dragged. [start] has the world centre of each person moving with them (their whole small tree when
 * it's placed) as the drag began, and [from] the world point grabbed. [screen] is where the finger is now; the held
 * bubble floats above it as [rise] goes to 1, so the finger hides neither it nor who it's over. [target] is who they'd
 * be linked to if let go now, so the ring and the drop always agree. [done] holds a dropped small tree in place until
 * its new spot loads.
 */
private class Drag(val id: String, val start: Map<String, Offset>, val from: Offset, val fromDrawer: Boolean) {
    val members get() = start.keys
    var screen by mutableStateOf(Offset.Zero)
    var rise by mutableFloatStateOf(0f)
    var target by mutableStateOf<String?>(null)
    var overDrawer by mutableStateOf(false)
    var done by mutableStateOf(false)

    /** How far the held people have moved in the world, [lift] screen pixels above the finger once risen. */
    fun shift(camera: Camera, lift: Float) = camera.world(screen) - from - Offset(0f, lift * rise / camera.scale)
}

private fun Camera.world(screen: Offset) = Offset((screen.x - ox) / scale, (screen.y - oy) / scale)

/** Moves the camera but keeps the [tree] on at least the middle half of the [view], so it can't be lost off screen. */
private fun Camera.setWithin(tree: Rect, view: IntSize, s: Float, x: Float, y: Float) {
    val w = view.width.toFloat()
    val h = view.height.toFloat()
    val nx = x.coerceIn(w * 0.25f - tree.right * s, w * 0.75f - tree.left * s)
    set(s, nx, y.coerceIn(h * 0.25f - tree.bottom * s, h * 0.75f - tree.top * s))
}

/** Layout positions in pixels, with placed small trees at their own spots, shifted by [origin]. */
private class Geometry(val state: TreeState, val pitch: Float, val row: Float, val origin: Offset) {
    fun centre(id: String): Offset = origin + (
        state.positions[id]?.let { (x, y) -> Offset(x * pitch, y * row) }
            ?: Offset(state.layout.x.getValue(id) * pitch, state.layout.generation.getValue(id) * row)
        )

    /** Everyone shown, with a person's width around them. */
    val bounds by lazy {
        val pts = state.nodes.keys.map(::centre)
        Rect(pts.minOf { it.x }, pts.minOf { it.y }, pts.maxOf { it.x }, pts.maxOf { it.y }).inflate(pitch)
    }
}

/**
 * Smooths the change when people are hidden or shown. One person stays still on screen: [pin] if an action named
 * them, else whoever is nearest the middle. The new layout is shifted so they don't move, so the camera never jumps;
 * everyone else glides from their old spot, people leaving shrink into the pinned person and people arriving grow
 * out of them. [t] runs 0 to 1 over each change.
 *
 * Saved with the person nearest the middle and where they were, so a tree that comes back after another page (where
 * someone may have been added, moving everyone in the layout) puts that person back on the same spot.
 */
private class Morph(private var origin: Offset = Offset.Zero, private var anchor: Pair<String, Offset>? = null) {
    var pin: String? = null
    var t by mutableFloatStateOf(1f)
    var runs by mutableIntStateOf(0)
    var still: String? = null
    var from: Map<String, Offset> = emptyMap()
    var gone: Map<String, TreeNode> = emptyMap()
    var old: Geometry? = null

    // The camera stays where it is for this view change, because an action pinned someone.
    var keepCamera = false
    private var last: Geometry? = null
    private var camera: Camera? = null
    private var size = IntSize.Zero

    fun follow(state: TreeState, pitch: Float, row: Float, camera: Camera, size: IntSize): Geometry {
        this.camera = camera
        this.size = size
        var geo = Geometry(state, pitch, row, origin)
        anchor?.let { (id, at) ->
            if (id in state.nodes) {
                origin += at - geo.centre(id)
                geo = Geometry(state, pitch, row, origin)
            }
            anchor = null
        }
        val prev = last
        if (prev != null && prev.state !== state && prev.state.nodes.keys != state.nodes.keys && !camera.ox.isNaN()) {
            val common = prev.state.nodes.keys.filter { it in state.nodes }
            val mid = Offset((size.width / 2f - camera.ox) / camera.scale, (size.height / 2f - camera.oy) / camera.scale)
            val a = pin?.takeIf { it in common } ?: common.minByOrNull { (prev.centre(it) - mid).getDistance() }
            if (a != null) {
                origin += prev.centre(a) - geo.centre(a)
                geo = Geometry(state, pitch, row, origin)
                still = pin?.takeIf { it == a }
                keepCamera = still != null && (prev.state.view.mode != state.view.mode || prev.state.root != state.root)
                from = prev.state.nodes.keys.associateWith(prev::centre)
                gone = prev.state.nodes.filterKeys { it !in state.nodes }
                old = prev
                t = 0f
                runs++
            }
            pin = null
        }
        last = geo
        return geo
    }

    /** Whoever is nearest the middle of the screen, and where they are. */
    private fun middle(): Pair<String, Offset>? {
        val g = last ?: return null
        val c = camera?.takeIf { !it.ox.isNaN() } ?: return null
        val mid = Offset((size.width / 2f - c.ox) / c.scale, (size.height / 2f - c.oy) / c.scale)
        return g.state.nodes.keys.minByOrNull { (g.centre(it) - mid).getDistance() }?.let { it to g.centre(it) }
    }

    companion object {
        val Saver = listSaver<Morph, Any>(
            save = { m -> listOf(m.origin.x, m.origin.y) + m.middle()?.let { (id, at) -> listOf(id, at.x, at.y) }.orEmpty() },
            restore = { v ->
                val anchor = if (v.size == 5) v[2] as String to Offset(v[3] as Float, v[4] as Float) else null
                Morph(Offset(v[0] as Float, v[1] as Float), anchor)
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TreeScreen(
    onOpenPerson: (String) -> Unit,
    onNewPerson: (NewLink) -> Unit,
    onOpenActivity: (String) -> Unit,
    onFind: () -> Unit = {},
    jumpTo: String? = null,
    onJumpHandled: () -> Unit = {},
    added: String? = null,
    onAddedHandled: () -> Unit = {},
    viewModel: TreeViewModel = hiltViewModel(),
    phone: PhoneContactsViewModel = hiltViewModel()
) {
    val phoneContacts by phone.unlinked.collectAsStateWithLifecycle()
    val state = viewModel.state.collectAsStateWithLifecycle().value ?: return
    val lines by viewModel.lines.collectAsStateWithLifecycle()
    val density = LocalDensity.current
    // Both saved, so a page opened over the tree doesn't lose your place on it.
    val camera = rememberSaveable(saver = Camera.Saver) { Camera() }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val morph = rememberSaveable(saver = Morph.Saver) { Morph() }
    val geo = morph.follow(state, with(density) { Pitch.toPx() }, with(density) { RowHeight.toPx() }, camera, size)
    LaunchedEffect(morph.runs) {
        if (morph.runs > 0) animate(0f, 1f, animationSpec = tween(350)) { v, _ -> morph.t = v }
    }
    // People whose names stay visible when zoomed out: the user plus anyone tapped or searched for.
    var named by rememberSaveable { mutableStateOf(listOf<String>()) }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    var drag by remember { mutableStateOf<Drag?>(null) }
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
    val r = with(density) { Radius.toPx() }
    val lift = with(density) { Lift.toPx() }
    val reach = with(density) { Reach.toPx() }
    val haptics = LocalHapticFeedback.current
    // Drag handlers run long after the composition that made them, so they read the tree through these.
    val live by rememberUpdatedState(state)
    val liveGeo by rememberUpdatedState(geo)
    // A dropped small tree is drawn where it was let go until its saved spot arrives.
    LaunchedEffect(state.positions) { if (drag?.done == true) drag = null }

    fun startDrag(id: String, screen: Offset, fromDrawer: Boolean) {
        val from = camera.world(screen)
        val members = live.smallTrees[id]?.takeIf { it.at != null && !fromDrawer }?.members ?: setOf(id)
        val start = if (fromDrawer) mapOf(id to from) else members.associateWith(liveGeo::centre)
        drag = Drag(id, start, from, fromDrawer).also { it.screen = screen }
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    /**
     * Picks who the held bubble is over: the nearest person within reach on screen, whatever the zoom. Someone picked
     * stays picked until the bubble is clearly away from them, so the ring doesn't flicker between neighbours.
     */
    fun aim(d: Drag) {
        val g = liveGeo
        val at = d.start.getValue(d.id) + d.shift(camera, lift)
        val near = maxOf(reach, r * camera.scale * 1.4f)
        fun away(id: String) = (g.centre(id) - at).getDistance() * camera.scale
        val keep = d.target?.takeIf { it in live.nodes && away(it) <= near * 1.5f }
        val next = keep ?: live.nodes.keys.filter { it !in d.members }.minByOrNull(::away)?.takeIf { away(it) <= near }
        if (next != d.target) {
            d.target = next
            if (next != null) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        }
        d.overDrawer = drawerBounds.contains(d.screen)
    }

    fun drop() {
        val d = drag ?: return
        aim(d)
        val to = d.target
        val tree = live.smallTrees[d.id]
        when {
            to != null -> {
                linking = d.id to to
                drag = null
            }
            !d.fromDrawer && tree?.at != null && d.overDrawer -> {
                viewModel.unplace(d.id)
                drag = null
            }
            tree != null -> {
                val g = liveGeo
                val c = d.start.getValue(d.id) + d.shift(camera, lift)
                viewModel.place(d.id, (c.x - g.origin.x) / g.pitch, (c.y - g.origin.y) / g.row)
                d.done = true
                scope.launch {
                    delay(1_500)
                    if (drag === d) drag = null
                }
            }
            // Someone in your tree goes back to their place.
            else -> drag = null
        }
    }

    // Each frame of a drag: the bubble rises, who it's over is picked again (the camera may have moved), and holding
    // at an edge for a moment scrolls the tree that way. Not while over someone, so people near an edge can still be
    // reached, and only after the finger has been away from the edges.
    LaunchedEffect(drag) {
        val d = drag ?: return@LaunchedEffect
        launch { animate(0f, 1f, animationSpec = tween(120)) { v, _ -> d.rise = v } }
        val edge = with(density) { 32.dp.toPx() }
        // Per millisecond at the very edge.
        val speed = with(density) { 0.5.dp.toPx() }
        fun push(v: Float, max: Int) = when {
            v < edge -> (edge - v) / edge * speed
            v > max - edge -> -(v - (max - edge)) / edge * speed
            else -> 0f
        }
        var armed = false
        var since = 0L
        var last = 0L
        while (!d.done) {
            val now = withFrameMillis { it }
            val dt = if (last == 0L) 0L else now - last
            last = now
            aim(d)
            val dx = push(d.screen.x, size.width)
            val dy = push(d.screen.y, size.height)
            when {
                (dx == 0f && dy == 0f) || d.target != null -> {
                    armed = armed || (dx == 0f && dy == 0f)
                    since = 0L
                }
                !armed -> {}
                since == 0L -> since = now
                now - since >= 400 -> camera.setWithin(liveGeo.bounds, size, camera.scale, camera.ox + dx * dt, camera.oy + dy * dt)
            }
        }
    }

    fun look(id: String, at: Float, s: Float = 1f) = with(geo.centre(id)) { Triple(s, size.width / 2f - x * s, size.height * at - y * s) }
    fun start(): Triple<Float, Float, Float> = when (state.view.mode) {
        TreeMode.ME -> look(state.meId, 0.4f)
        TreeMode.OLDEST -> look(state.layout.generation.filterValues { it == 0 }.keys.minBy { state.layout.x.getValue(it) }, 0.2f)
        TreeMode.DESCENDANTS -> look(state.root, 0.2f)
    }
    fun fitAll(): Triple<Float, Float, Float> {
        val pts = state.nodes.keys.map(geo::centre)
        val pad = with(density) { 56.dp.toPx() }
        val box = Rect(pts.minOf { it.x }, pts.minOf { it.y }, pts.maxOf { it.x }, pts.maxOf { it.y }).inflate(pad)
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
                    val c = liveGeo.centre(id)
                    val at = Offset(c.x * camera.scale + camera.ox, c.y * camera.scale + camera.oy)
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

    Box(Modifier.fillMaxSize().onSizeChanged { size = it }.onGloballyPositioned { box = it }) {
        TreeCanvas(
            state,
            geo,
            camera,
            morph,
            named,
            drag,
            lift,
            lines == TreeLines.SQUARE,
            onTap = { id ->
                if (id !in named) named = named + id
                selected = id
            },
            onUnfold = {
                morph.pin = it
                viewModel.fold(it, null)
            },
            onDragStart = { id, at -> startDrag(id, at, fromDrawer = false) },
            onDrag = { at -> drag?.screen = at },
            onDragEnd = { drop() },
            onDragCancel = { drag = null }
        )
        CanvasPeople(
            camera,
            with(density) { Radius.toPx() },
            state.nodes.mapValues { (id, n) ->
                val p = n.person
                val about = listOfNotNull(
                    p.displayName,
                    if (id == state.meId) "you" else state.relation[id],
                    "not in your tree yet".takeIf { id in state.smallTrees },
                    "passed away".takeIf { p.isDeceased }
                )
                about.joinToString(", ") to geo.centre(id)
            }
        ) { id ->
            if (id !in named) named = named + id
            selected = id
        }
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
        ring?.takeIf { it in state.nodes }?.let { id ->
            val tint = MaterialTheme.colorScheme.tertiary
            Canvas(Modifier.fillMaxSize()) {
                val c = geo.centre(id)
                drawCircle(
                    tint,
                    r * camera.scale + 6.dp.toPx(),
                    Offset(c.x * camera.scale + camera.ox, c.y * camera.scale + camera.oy),
                    style = Stroke(3.dp.toPx())
                )
            }
        }
        // The canvas runs under the status bar; keep the clock readable over it.
        Box(
            Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars)
                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.9f))
        )
        FindPill(onFind, Modifier.align(Alignment.TopStart).statusBarsPadding().padding(12.dp))
        val puttingBack = drag?.let { d -> !d.fromDrawer && state.smallTrees[d.id]?.at != null } == true
        if (state.drawer.isNotEmpty() || puttingBack) {
            Drawer(
                state.drawer,
                open = drawerOpen && !puttingBack,
                onOpen = { drawerOpen = it },
                dragging = drag?.fromDrawer == true,
                dropHere = puttingBack,
                dropActive = puttingBack && drag?.overDrawer == true,
                toBox = { c, at -> box?.localPositionOf(c, at) ?: at },
                onBounds = { drawerBounds = it },
                onTap = { id ->
                    if (id !in named) named = named + id
                    selected = id
                },
                onDragStart = { id, at -> startDrag(id, at, fromDrawer = true) },
                onDrag = { at -> drag?.screen = at },
                onDragEnd = { drop() },
                onDragCancel = { drag = null },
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
                onSave = { _, choice, sex, also, _ -> viewModel.link(other, b, choice, sex, also) },
                onDismiss = { linking = null },
                start = other
            )
        }
    }

    adding?.let { id -> state.people.firstOrNull { it.id == id } }?.let { profile ->
        ConnectionSheet(
            profile,
            state.people,
            state.links,
            editing = null,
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
            onDismiss = { adding = null },
            contacts = phoneContacts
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
    val mode = state.view.mode
    fun pick(m: TreeMode) = if (mode == m) recenter() else viewModel.show(m)
    Surface(modifier, shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerLow, shadowElevation = 6.dp) {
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
            Box {
                IconButton({ menu = true }) { Icon(Icons.Default.MoreVert, "More options") }
                DropdownMenu(menu, { menu = false }) {
                    DropdownMenuItem({ Text("Show everyone") }, {
                        menu = false
                        viewModel.unfoldAll()
                    }, enabled = state.view.folds.isNotEmpty())
                }
            }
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
        PeekAction(Icons.Default.Add, "Add relative", onAddRelative)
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

@Composable
private fun TreeCanvas(
    state: TreeState,
    geo: Geometry,
    camera: Camera,
    morph: Morph,
    named: List<String>,
    drag: Drag?,
    lift: Float,
    square: Boolean,
    onTap: (String) -> Unit,
    onUnfold: (String) -> Unit,
    onDragStart: (String, Offset) -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit
) {
    val density = LocalDensity.current
    val r = with(density) { Radius.toPx() }
    val layout = state.layout
    fun centre(id: String) = geo.centre(id)

    val measurer = rememberTextMeasurer(cacheSize = 0)
    val textColor = MaterialTheme.colorScheme.onBackground
    val labelStyle = TextStyle(fontSize = 13.sp, color = textColor, textAlign = TextAlign.Center)
    // Measured when first drawn and kept by text, so zoomed-out frames and data refreshes don't re-measure everyone.
    val labels = remember(labelStyle) { HashMap<String, TextLayoutResult>() }
    // Narrow enough that a name's pill never covers the line dropping between a couple.
    val labelWidth = Constraints(maxWidth = (geo.pitch - with(density) { 22.dp.toPx() }).toInt())
    val spanStyle = SpanStyle(fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

    // Someone who has died gets their years (or "Passed away") as a second, smaller line, so it isn't colour alone.
    fun label(n: TreeNode) = labels.getOrPut(n.label + "\n" + n.lifeSpan) {
        val text = n.lifeSpan?.let { span ->
            buildAnnotatedString {
                append(n.label)
                append('\n')
                withStyle(spanStyle) { append(span) }
            }
        } ?: AnnotatedString(n.label)
        // A word too wide for the label shrinks a little rather than breaking mid-word.
        val longest = n.label.split(' ').maxOf { measurer.measure(it, labelStyle).size.width }
        val fit = labelWidth.maxWidth * 0.97f / longest
        val style = if (fit < 1f) labelStyle.copy(fontSize = (13f * fit).coerceAtLeast(10f).sp) else labelStyle
        measurer.measure(text, style, TextOverflow.Ellipsis, maxLines = 2, constraints = labelWidth)
    }
    val initialsStyle = TextStyle(fontSize = with(density) { (r * 0.7f).toSp() }, fontWeight = FontWeight.SemiBold, color = Color.White)
    val initials = remember { HashMap<String, TextLayoutResult>() }
    // A dotted line between rows says what it is, so it doesn't read as a parent's line.
    val looseTags = remember(labelStyle) { HashMap<RelationType, TextLayoutResult>() }
    fun looseTag(type: RelationType) = looseTags.getOrPut(type) {
        val word = when (type) {
            RelationType.SIBLING -> "siblings"
            RelationType.HALF_SIBLING -> "half-siblings"
            RelationType.STEP_SIBLING -> "step-siblings"
            RelationType.PARENT_IN_LAW, RelationType.SIBLING_IN_LAW -> "in-laws"
            else -> "parent"
        }
        measurer.measure(word, labelStyle.copy(fontSize = 11.sp))
    }
    val badges = remember(state.hidden, labelStyle) {
        state.hidden.mapValues { (_, n) -> measurer.measure("+$n", labelStyle.copy(fontWeight = FontWeight.SemiBold)) }
    }
    val photos = rememberCirclePhotos(remember(state.nodes, state.drawer) { (state.nodes.values + state.drawer).map { it.person } })

    val line = MaterialTheme.colorScheme.onSurfaceVariant
    val page = MaterialTheme.colorScheme.background
    val bubbleDefault = MaterialTheme.colorScheme.secondary
    val accent = LocalContrast.current.accentFill
    val onAccent = LocalContrast.current.onAccentFill
    val sexMarks = mapOf(Sex.FEMALE to rememberVectorPainter(FemaleIcon), Sex.MALE to rememberVectorPainter(MaleIcon))
    val markTint = remember(textColor) { ColorFilter.tint(textColor) }
    val grey = remember { ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) }
    val pillPad = with(density) { 6.dp.toPx() }
    val pillGap = with(density) { 4.dp.toPx() }
    val labelBand = r + pillGap + with(density) { 22.dp.toPx() }
    val badgeGap = with(density) { 16.dp.toPx() }
    val spanLine = with(density) { 15.dp.toPx() }
    val curve = remember { Path() }

    /** Where a fold's "+N" badge sits: above the bubble for a fold upwards, under the name for one downwards. */
    fun badgeAt(id: String): Offset? = when (state.view.folds[id]) {
        Fold.UP -> centre(id) - Offset(0f, r + badgeGap)
        Fold.DOWN -> centre(id) + Offset(0f, labelBand + badgeGap + if (state.nodes[id]?.lifeSpan != null) spanLine else 0f)
        null -> null
    }?.takeIf { id in state.hidden }

    fun world(screen: Offset) = camera.world(screen)
    // Gestures outlive the composition that set them up, so they read the tree through this.
    val liveGeo by rememberUpdatedState(geo)

    /** The person nearest [world], if it's on their bubble. */
    fun hit(world: Offset): String? {
        val g = liveGeo
        val id = g.state.nodes.keys.minByOrNull { (g.centre(it) - world).getDistance() } ?: return null
        return id.takeIf { (g.centre(it) - world).getDistance() <= r * 1.2f }
    }
    val currentStart by rememberUpdatedState(onDragStart)
    val currentDrag by rememberUpdatedState(onDrag)
    val currentEnd by rememberUpdatedState(onDragEnd)
    val currentCancel by rememberUpdatedState(onDragCancel)
    val outline = remember(labelStyle) { measurer.measure("Not in your tree yet", labelStyle.copy(fontSize = 12.sp)) }
    val hints = remember(labelStyle) { HashMap<String, TextLayoutResult>() }

    // Draws the tree, or with ghost the held people, the ring on who they're over and what letting go would do.
    val paint: DrawScope.(Boolean) -> Unit = paint@{ ghost ->
        if (camera.ox.isNaN()) return@paint
        val s = camera.scale
        val ox = camera.ox
        val oy = camera.oy
        val view = Rect(-ox / s, -oy / s, (size.width - ox) / s, (size.height - oy) / s).inflate(geo.pitch)
        // Lines keep a steady on-screen width when zoomed out instead of thinning to nothing.
        val k = 1f / min(s, 1f)
        val stroke = 2.dp.toPx() * k
        val dashed = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx() * k, 5.dp.toPx() * k))
        val dotted = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx() * k, 4.dp.toPx() * k))
        fun visible(a: Offset, b: Offset) = Rect(min(a.x, b.x), min(a.y, b.y), maxOf(a.x, b.x), maxOf(a.y, b.y)).overlaps(view)
        // One path rebuilt for every curve.
        val path = curve
        val d = drag
        // Only the held layer reads the finger, so the tree under it isn't redrawn as it moves.
        val shift = if (ghost && d != null) d.shift(camera, lift) else Offset.Zero
        val t = morph.t
        val animating = t < 1f
        val pinAt = morph.still?.let { if (it in state.nodes) geo.centre(it) else null }
        fun centre(id: String): Offset {
            if (ghost) d?.start?.get(id)?.let { return it + shift }
            val to = if (id in state.nodes) geo.centre(id) else pinAt ?: morph.from.getValue(id)
            if (!animating) return to
            return lerp(morph.from[id] ?: pinAt ?: to, to, t)
        }

        // Arriving people fade and grow in, leaving ones fade and shrink out.
        fun fade(id: String) = when {
            !animating -> 1f
            id !in morph.from -> t
            id !in state.nodes -> 1f - t
            else -> 1f
        }

        fun DrawScope.lines(l: FamilyLayout, skip: (String, String) -> Boolean) {
            for (c in l.couples) {
                if (skip(c.a, c.b)) continue
                val a = centre(c.a)
                val b = centre(c.b)
                if (!visible(a, b)) continue
                // Measured along the line so a dragged partner still connects edge to edge.
                val dir = (b - a) / (b - a).getDistance().coerceAtLeast(1f)
                val fa = fade(c.a)
                val fb = fade(c.b)
                drawLine(line, a + dir * r * fa, b - dir * r * fb, stroke, pathEffect = if (c.ex) dashed else null, alpha = min(fa, fb))
            }
            for (p in l.parentLines) {
                if (p.parents.all { skip(it, p.child) }) continue
                val tops = p.parents.map(::centre)
                val start = Offset(tops.map { it.x }.average().toFloat(), tops.map { it.y }.average().toFloat())
                val end = centre(p.child) - Offset(0f, r * fade(p.child) + 2.dp.toPx())
                if (!visible(start, end)) continue
                // A couple's stem drops between their name pills; curves start below the name row.
                val stemEnd = start.y + labelBand
                val mid = (stemEnd + end.y) / 2
                path.rewind()
                path.moveTo(start.x, if (tops.size == 2) start.y else start.y + r)
                path.lineTo(start.x, stemEnd)
                if (square) {
                    path.lineTo(start.x, mid)
                    path.lineTo(end.x, mid)
                    path.lineTo(end.x, end.y)
                } else {
                    path.cubicTo(start.x, mid, end.x, mid, end.x, end.y)
                }
                val alpha = min(fade(p.child), p.parents.minOf(::fade))
                drawPath(path, line, alpha, Stroke(stroke, pathEffect = if (p.kind == LineKind.STEP) dashed else null))
            }
            for (ll in l.looseLines) {
                if (skip(ll.a, ll.b)) continue
                val a = centre(ll.a)
                val b = centre(ll.b)
                if (!visible(a, b)) continue
                path.rewind()
                val alpha = min(fade(ll.a), fade(ll.b))
                if (a.y == b.y) {
                    // Same row: arc over the bubbles in between.
                    path.moveTo(a.x, a.y - r)
                    path.quadraticTo((a.x + b.x) / 2, a.y - r - abs(b.x - a.x) * 0.25f, b.x, b.y - r)
                    drawPath(path, line, alpha, Stroke(stroke, pathEffect = dotted))
                } else {
                    // Across rows: up from the lower bubble's top into the side of the upper one, clear of its name.
                    val (hi, lo) = if (a.y < b.y) a to b else b to a
                    val start = Offset(lo.x, lo.y - r)
                    val bend = Offset(lo.x, hi.y)
                    val end = Offset(hi.x + if (lo.x < hi.x) -r else r, hi.y)
                    path.moveTo(start.x, start.y)
                    path.quadraticTo(bend.x, bend.y, end.x, end.y)
                    drawPath(path, line, alpha, Stroke(stroke, pathEffect = dotted))
                    if (s >= LABEL_MIN_SCALE) {
                        val tag = looseTag(ll.type)
                        val mid = start * 0.25f + bend * 0.5f + end * 0.25f
                        pill(tag, mid - Offset(0f, tag.size.height / 2f), page, pillPad, alpha)
                    }
                }
            }
        }

        fun DrawScope.node(id: String, n: TreeNode, see: Float = 1f) {
            val c = centre(id)
            if (!view.contains(c)) return
            val f = fade(id)
            val rr = r * f
            val alpha = (if (n.person.isDeceased) 0.5f else 1f) * f * see
            if (id == state.meId) drawCircle(accent, rr + 5.dp.toPx() * f, c, alpha = f * see, style = Stroke(3.dp.toPx()))
            val photo = photos[id]
            if (photo != null) {
                drawImage(
                    photo,
                    dstOffset = IntOffset((c.x - rr).toInt(), (c.y - rr).toInt()),
                    dstSize = IntSize((2 * rr).toInt(), (2 * rr).toInt()),
                    alpha = alpha,
                    colorFilter = if (n.person.isDeceased) grey else null
                )
            } else {
                drawCircle(n.color?.let { Color(it) } ?: bubbleDefault, rr, c, alpha = alpha)
                // Initials and marks are skipped while a bubble grows or shrinks; text doesn't scale with it.
                if (s >= INITIALS_MIN_SCALE && f == 1f) {
                    centred(initials.getOrPut(n.person.initials) { measurer.measure(n.person.initials, initialsStyle) }, c, alpha)
                }
            }
            if (s >= INITIALS_MIN_SCALE && f == 1f) {
                sexMarks[n.person.sex]?.let { mark ->
                    // Small symbol on a page-coloured dot at the bubble's top right.
                    val m = c + Offset(r * 0.72f, -r * 0.72f)
                    val mr = r * 0.42f
                    drawCircle(page, mr, m, alpha = alpha)
                    translate(m.x - mr * 0.8f, m.y - mr * 0.8f) { with(mark) { draw(Size(mr * 1.6f, mr * 1.6f), alpha, markTint) } }
                }
            }
            // A see-through dragged bubble drops its name, which would cover the name underneath.
            if (s >= LABEL_MIN_SCALE && see == 1f) pill(label(n), Offset(c.x, c.y + rr + pillGap), page, pillPad, alpha)
            if (!animating) {
                badgeAt(id)?.let { b ->
                    val tl = badges.getValue(id)
                    val w = tl.size.width + pillPad * 2
                    val h = tl.size.height + pillPad
                    drawRoundRect(accent, Offset(b.x - w / 2, b.y - h / 2), Size(w, h), CornerRadius(h / 2))
                    drawText(tl, onAccent, topLeft = b - Offset(tl.size.width / 2f, tl.size.height / 2f))
                }
            }
        }

        withTransform({
            translate(ox, oy)
            scale(s, s, Offset.Zero)
        }) {
            if (ghost && d != null) {
                // A held small tree keeps its lines.
                state.smallTrees[d.id]?.takeIf { d.members.size > 1 }?.let { t -> lines(t.layout) { _, _ -> false } }
                val to = d.target
                to?.let { drawCircle(accent, r + 8.dp.toPx(), centre(it), style = Stroke(3.dp.toPx() * k)) }
                // See-through over someone, so who they'd be linked to stays visible.
                val see = if (to != null) 0.45f else 1f
                for (id in d.members) (state.nodes[id] ?: state.drawer.firstOrNull { it.person.id == id })?.let { node(id, it, see) }
                return@withTransform
            }
            lines(layout) { _, _ -> false }
            val placed = state.smallTrees.values.filter { it.at != null }.distinct()
            for (t in placed) {
                lines(t.layout) { _, _ -> false }
                val pts = t.members.map(::centre)
                val bounds = Rect(pts.minOf { it.x }, pts.minOf { it.y }, pts.maxOf { it.x }, pts.maxOf { it.y })
                    .inflate(r + pillPad * 2)
                    .let { it.copy(bottom = it.bottom + labelBand - r) }
                drawRoundRect(line, bounds.topLeft, bounds.size, CornerRadius(r), alpha = 0.6f, style = Stroke(stroke, pathEffect = dashed))
                drawText(outline, line, bounds.topLeft - Offset(0f, outline.size.height + pillGap))
            }
            // Lines to people on their way out, from the layout they're leaving.
            if (animating) morph.old?.let { o -> lines(o.state.layout) { a, b -> a in state.nodes && b in state.nodes } }
            // Held people leave a faint copy where they were.
            for ((id, n) in state.nodes) node(id, n, if (d != null && id in d.members) 0.3f else 1f)
            if (animating) for ((id, n) in morph.gone) node(id, n)
        }
        if (ghost && d != null && !d.done) {
            // What letting go now would do, just above the held bubble.
            val to = d.target
            val text = when {
                to != null -> "Link to ${state.nodes[to]?.label.orEmpty()}"
                d.overDrawer && !d.fromDrawer && state.smallTrees[d.id]?.at != null -> "Put back"
                d.id in state.smallTrees -> "Place here"
                else -> "Drop on someone to link"
            }
            val tl = hints.getOrPut(text) { measurer.measure(text, labelStyle.copy(fontWeight = FontWeight.SemiBold), maxLines = 1) }
            val at = centre(d.id) * s + Offset(ox, oy)
            val top = Offset(at.x, at.y - r * s - 10.dp.toPx() - tl.size.height)
            if (to != null) {
                val w = tl.size.width + pillPad * 2
                val h = tl.size.height.toFloat()
                drawRoundRect(accent, Offset(top.x - w / 2, top.y), Size(w, h), CornerRadius(h / 2))
                drawText(tl, onAccent, topLeft = Offset(top.x - tl.size.width / 2f, top.y))
            } else {
                pill(tl, top, page, pillPad, 1f)
            }
        }
        if (!ghost && s < LABEL_MIN_SCALE) {
            // Zoomed out: only the user's name and tapped or searched people's names, at a readable fixed size.
            for (id in listOf(state.meId) + named) {
                val n = state.nodes[id] ?: continue
                val c = centre(id) * s + Offset(ox, oy)
                if (c.x < 0 || c.y < 0 || c.x > size.width || c.y > size.height) continue
                val text = measurer.measure(n.label, labelStyle.copy(fontSize = 12.sp), maxLines = 1)
                pill(text, Offset(c.x, c.y + r * s + pillGap), page, pillPad, 1f)
            }
        }
    }

    // Each canvas gets its own layer, so redrawing the held people doesn't redraw the tree too.
    Canvas(
        Modifier
            .fillMaxSize()
            .graphicsLayer()
            .pointerInput(Unit) {
                detectTransformGestures { centroid, pan, zoom, _ ->
                    val next = (camera.scale * zoom).coerceIn(MIN_SCALE, MAX_SCALE)
                    camera.setWithin(
                        liveGeo.bounds,
                        size,
                        next,
                        (camera.ox - centroid.x) * (next / camera.scale) + centroid.x + pan.x,
                        (camera.oy - centroid.y) * (next / camera.scale) + centroid.y + pan.y
                    )
                }
            }
            .pointerInput(Unit) {
                // Keyed on nothing so a data refresh mid-drag doesn't cancel it; the latest callbacks are read each time.
                var dragging = false
                detectDragGesturesAfterLongPress(
                    onDragStart = { at ->
                        hit(world(at))?.let {
                            dragging = true
                            currentStart(it, at)
                        }
                    },
                    onDragEnd = {
                        if (dragging) currentEnd()
                        dragging = false
                    },
                    onDragCancel = {
                        if (dragging) currentCancel()
                        dragging = false
                    },
                    onDrag = { change, _ -> if (dragging) currentDrag(change.position) }
                )
            }
            .pointerInput(state) {
                detectTapGestures { tap ->
                    val w = world(tap)
                    val badge = state.hidden.keys.firstOrNull { id ->
                        badgeAt(id)?.let { (it - w).getDistance() <= badgeGap * 1.5f } == true
                    }
                    if (badge != null) onUnfold(badge) else hit(w)?.let(onTap)
                }
            }
    ) { paint(false) }
    // The held people on their own layer, so moving them doesn't redraw the whole tree.
    if (drag != null) Canvas(Modifier.fillMaxSize().graphicsLayer()) { paint(true) }
}

/**
 * Family not in your tree yet: a chip that opens into a panel. Hold someone to drag them out. While a placed small
 * tree is dragged the chip becomes a place to drop it back ([dropHere], lit when [dropActive]). While a drag from the
 * panel is under way ([dragging]) the panel turns invisible but stays composed, so the gesture carries on.
 */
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
    onDragStart: (String, Offset) -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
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
        Surface(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.5f)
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
                    OutlinedTextField(
                        query,
                        { query = it },
                        Modifier.fillMaxWidth().padding(top = 8.dp, end = 12.dp),
                        placeholder = { Text("Search ${people.size} people") },
                        leadingIcon = { Icon(Icons.Default.Search, null) },
                        singleLine = true,
                        shape = RoundedCornerShape(28.dp)
                    )
                }
                val q = query.trim()
                val shown = people.filter { q.isEmpty() || it.person.displayName.contains(q, true) || it.label.contains(q, true) }
                LazyVerticalGrid(GridCells.Adaptive(76.dp), contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp, end = 12.dp)) {
                    items(shown, key = { it.person.id }) { n ->
                        DrawerPerson(n, toBox, onTap, onDragStart, onDrag, onDragEnd, onDragCancel)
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
    onDragStart: (String, Offset) -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit
) {
    val id = n.person.id
    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val start by rememberUpdatedState(onDragStart)
    val move by rememberUpdatedState(onDrag)
    val end by rememberUpdatedState(onDragEnd)
    val cancel by rememberUpdatedState(onDragCancel)
    Column(
        Modifier
            .onGloballyPositioned { coords = it }
            .pointerInput(id) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { at -> coords?.let { start(id, toBox(it, at)) } },
                    onDrag = { change, _ -> coords?.let { move(toBox(it, change.position)) } },
                    onDragEnd = { end() },
                    onDragCancel = { cancel() }
                )
            }
            .clickable { onTap(id) }
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Avatar(n.person, 52.dp, color = n.color?.let { Color(it) } ?: MaterialTheme.colorScheme.secondary)
        Text(n.label, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
