package io.github.advaithsrinivas05.banyan.ui.tree

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.createBitmap
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import io.github.advaithsrinivas05.banyan.domain.FamilyLayout
import io.github.advaithsrinivas05.banyan.domain.Fold
import io.github.advaithsrinivas05.banyan.domain.LineKind
import io.github.advaithsrinivas05.banyan.domain.Sex
import io.github.advaithsrinivas05.banyan.domain.whatsAppUrl
import io.github.advaithsrinivas05.banyan.ui.common.Avatar
import io.github.advaithsrinivas05.banyan.ui.common.FemaleIcon
import io.github.advaithsrinivas05.banyan.ui.common.MaleIcon
import io.github.advaithsrinivas05.banyan.ui.common.displayName
import io.github.advaithsrinivas05.banyan.ui.common.initials
import io.github.advaithsrinivas05.banyan.ui.common.strokeIcon
import io.github.advaithsrinivas05.banyan.ui.person.open
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import io.github.advaithsrinivas05.banyan.ui.theme.accentButtonColors
import java.io.File
import kotlin.math.abs
import kotlin.math.min
import kotlinx.coroutines.launch

private val Pitch = 88.dp
private val RowHeight = 150.dp
private val Radius = 26.dp

// Names are drawn at this size at 100% and scale with the tree; below this zoom they'd be too small to read.
private const val LABEL_MIN_SCALE = 0.75f
private const val INITIALS_MIN_SCALE = 0.45f
private const val MIN_SCALE = 0.08f
private const val MAX_SCALE = 2.5f

private val FitIcon = strokeIcon("Fit all", "M4 9V4h5M15 4h5v5M20 15v5h-5M9 20H4v-5")
private val MeIcon = strokeIcon("Me", "M21 12a9 9 0 1 1-18 0a9 9 0 1 1 18 0M15 10a3 3 0 1 1-6 0a3 3 0 1 1 6 0M6.5 18.5c2-3.5 9-3.5 11 0")
private val OldestIcon = strokeIcon("Oldest", "M4 4h16M12 20V8M7 13l5-5 5 5")
private val DescendantsIcon = strokeIcon(
    "Descendants",
    "M14.5 5a2.5 2.5 0 1 1-5 0a2.5 2.5 0 1 1 5 0M8.5 19a2.5 2.5 0 1 1-5 0a2.5 2.5 0 1 1 5 0M20.5 19a2.5 2.5 0 1 1-5 0a2.5 2.5 0 1 1 5 0M12 7.5V12M6 16.5V12h12v4.5"
)

private val UpIcon = strokeIcon("Above", "M12 19V5M6 11l6-6 6 6")
private val DownIcon = strokeIcon("Below", "M12 5v14M6 13l6 6 6-6")
private val ChatIcon = strokeIcon("WhatsApp", "M20 12a8 8 0 0 1-11.5 7.2L4 20l1-4.2A8 8 0 1 1 20 12z")

// Room the floating toolbar takes at the bottom, kept clear when fitting the tree.
private val ToolbarSpace = 88.dp

/** Where the tree is looked at from: [ox], [oy] is the screen position of the layout's origin. */
private class Camera {
    var scale by mutableFloatStateOf(1f)
    var ox by mutableFloatStateOf(Float.NaN)
    var oy by mutableFloatStateOf(0f)

    fun set(s: Float, x: Float, y: Float) {
        scale = s
        ox = x
        oy = y
    }

    suspend fun glide(s: Float, x: Float, y: Float) {
        val (s0, x0, y0) = Triple(scale, ox, oy)
        animate(0f, 1f, animationSpec = tween(450)) { t, _ -> set(s0 + (s - s0) * t, x0 + (x - x0) * t, y0 + (y - y0) * t) }
    }
}

/** Layout positions in pixels, with dragged spots taking over from the computed ones, shifted by [origin]. */
private class Geometry(val state: TreeState, val pitch: Float, val row: Float, val origin: Offset) {
    fun centre(id: String): Offset = origin + (
        state.positions[id]?.let { (x, y) -> Offset(x * pitch, y * row) }
            ?: Offset(state.layout.x.getValue(id) * pitch, state.layout.generation.getValue(id) * row)
        )
}

/**
 * Smooths the change when people are hidden or shown. One person stays still on screen: [pin] if an action named
 * them, else whoever is nearest the middle. The new layout is shifted so they don't move, so the camera never jumps;
 * everyone else glides from their old spot, people leaving shrink into the pinned person and people arriving grow
 * out of them. [t] runs 0 to 1 over each change.
 */
private class Morph {
    var pin: String? = null
    var t by mutableFloatStateOf(1f)
    var runs by mutableIntStateOf(0)
    var still: String? = null
    var from: Map<String, Offset> = emptyMap()
    var gone: Map<String, TreeNode> = emptyMap()
    var old: Geometry? = null

    // The camera stays where it is for this view change, because an action pinned someone.
    var keepCamera = false
    private var origin = Offset.Zero
    private var last: Geometry? = null

    fun follow(state: TreeState, pitch: Float, row: Float, camera: Camera, size: IntSize): Geometry {
        var geo = Geometry(state, pitch, row, origin)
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TreeScreen(
    onOpenPerson: (String) -> Unit,
    onAddRelative: (String) -> Unit,
    jumpTo: String? = null,
    onJumpHandled: () -> Unit = {},
    viewModel: TreeViewModel = hiltViewModel()
) {
    val state = viewModel.state.collectAsStateWithLifecycle().value ?: return
    val density = LocalDensity.current
    val camera = remember { Camera() }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val morph = remember { Morph() }
    val geo = morph.follow(state, with(density) { Pitch.toPx() }, with(density) { RowHeight.toPx() }, camera, size)
    LaunchedEffect(morph.runs) {
        if (morph.runs > 0) animate(0f, 1f, animationSpec = tween(350)) { v, _ -> morph.t = v }
    }
    // People whose names stay visible when zoomed out: the user plus anyone tapped or searched for.
    var named by rememberSaveable { mutableStateOf(listOf<String>()) }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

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
                onJumpHandled()
                val (s, x, y) = look(id, 0.4f, camera.scale.coerceAtLeast(LABEL_MIN_SCALE))
                camera.glide(s, x, y)
            }
            id in state.family && (state.view.folds.isNotEmpty() || state.view.mode == TreeMode.DESCENDANTS) -> viewModel.reveal()
            else -> {
                onJumpHandled()
                onOpenPerson(id)
            }
        }
    }

    Box(Modifier.fillMaxSize().onSizeChanged { size = it }) {
        TreeCanvas(
            state,
            geo,
            camera,
            morph,
            named,
            onTap = { id ->
                if (id !in named) named = named + id
                selected = id
            },
            onUnfold = {
                morph.pin = it
                viewModel.fold(it, null)
            },
            onMove = viewModel::move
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
    }

    val node = selected?.let { state.nodes[it] }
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
                onAddRelative = {
                    selected = null
                    onAddRelative(node.person.id)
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
                ToolItem(true, DescendantsIcon, focus, closable = true, onClick = leaveLine)
            } else {
                ToolItem(mode == TreeMode.ME, MeIcon, "Me") { pick(TreeMode.ME) }
            }
            ToolItem(mode == TreeMode.OLDEST, OldestIcon, "Oldest") { pick(TreeMode.OLDEST) }
            VerticalDivider(Modifier.height(28.dp).padding(horizontal = 4.dp))
            IconButton(fitAll) { Icon(FitIcon, "Fit all") }
            Box {
                IconButton({ menu = true }) { Icon(Icons.Default.MoreVert, "More options") }
                DropdownMenu(menu, { menu = false }) {
                    DropdownMenuItem({ Text("Show everyone") }, {
                        menu = false
                        viewModel.unfoldAll()
                    }, enabled = state.view.folds.isNotEmpty())
                    DropdownMenuItem({ Text("Reset positions") }, {
                        menu = false
                        viewModel.resetPositions()
                    }, enabled = state.positions.isNotEmpty())
                }
            }
        }
    }
}

/** The selected view shows its name beside the icon; the others are icon only. */
@Composable
private fun ToolItem(selected: Boolean, icon: ImageVector, label: String, closable: Boolean = false, onClick: () -> Unit) {
    if (!selected) return IconButton(onClick) { Icon(icon, label) }
    Row(
        Modifier.height(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer)
            .clickable(onClickLabel = if (closable) "Show everyone" else "Recenter", role = Role.Button, onClick = onClick)
            .semantics { this.selected = true }
            .padding(start = 12.dp, end = if (closable) 12.dp else 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
        Text(
            label,
            Modifier.widthIn(max = 120.dp),
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (closable) Icon(Icons.Default.Close, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
    }
}

@Composable
private fun PeekSheet(
    node: TreeNode,
    state: TreeState,
    viewModel: TreeViewModel,
    onOpenProfile: () -> Unit,
    onAddRelative: () -> Unit,
    pin: () -> Unit,
    onToggleLine: () -> Unit,
    close: () -> Unit
) {
    val p = node.person
    val phone = viewModel.details(p.id).collectAsStateWithLifecycle(null).value?.phones?.firstOrNull()?.number
    val context = LocalContext.current
    Column(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Avatar(p, 64.dp)
            Column(Modifier.weight(1f)) {
                Text(p.displayName, style = MaterialTheme.typography.titleLarge)
                (if (p.id == state.meId) "You" else state.relation[p.id])?.let {
                    Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val shape = Modifier.size(140.dp, 36.dp)
                val pad = PaddingValues(horizontal = 12.dp)
                Button(onOpenProfile, shape, colors = accentButtonColors(), contentPadding = pad) {
                    Icon(Icons.Default.Person, null, Modifier.size(18.dp))
                    Text("Profile", Modifier.padding(start = 6.dp))
                }
                OutlinedButton(onAddRelative, shape, contentPadding = pad) {
                    Icon(Icons.Default.Add, null, Modifier.size(18.dp))
                    Text("Add relative", Modifier.padding(start = 6.dp))
                }
            }
        }
        if (phone != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Contact(Icons.Default.Call, "Call") { context.open(Intent(Intent.ACTION_DIAL, "tel:$phone".toUri())) }
                Contact(Icons.AutoMirrored.Filled.Send, "SMS") { context.open(Intent(Intent.ACTION_SENDTO, "smsto:$phone".toUri())) }
                whatsAppUrl(phone)?.let { url -> Contact(ChatIcon, "WhatsApp") { context.open(Intent(Intent.ACTION_VIEW, url.toUri())) } }
            }
        }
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
private fun RowScope.Contact(icon: ImageVector, label: String, onClick: () -> Unit) = FilledTonalButton(
    onClick,
    Modifier.weight(1f).height(44.dp),
    shape = RoundedCornerShape(12.dp),
    contentPadding = PaddingValues(horizontal = 8.dp)
) {
    Icon(icon, null, Modifier.size(18.dp))
    Text(label, Modifier.padding(start = 6.dp), maxLines = 1)
}

/** A tree option in the peek sheet; [on] means it's in effect and tapping undoes it. */
private class Tile(val icon: ImageVector, val label: String, val on: Boolean, val run: () -> Unit)

@Composable
private fun RowScope.TileButton(t: Tile, onClick: () -> Unit) = Surface(
    onClick,
    Modifier.weight(1f).height(84.dp).semantics { selected = t.on },
    shape = RoundedCornerShape(16.dp),
    color = if (t.on) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
    border = if (t.on) BorderStroke(2.dp, LocalContrast.current.accentFill) else null
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(t.icon, null)
        Text(
            t.label,
            Modifier.padding(top = 6.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (t.on) FontWeight.SemiBold else null,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun TreeCanvas(
    state: TreeState,
    geo: Geometry,
    camera: Camera,
    morph: Morph,
    named: List<String>,
    onTap: (String) -> Unit,
    onUnfold: (String) -> Unit,
    onMove: (String, Float, Float) -> Unit
) {
    val density = LocalDensity.current
    val r = with(density) { Radius.toPx() }
    val layout = state.layout
    // A person being dragged, and where they are, until the saved spot comes back from the database.
    val moving = remember { mutableStateMapOf<String, Offset>() }
    LaunchedEffect(state.positions) { moving.keys.retainAll { id -> state.positions[id] == null } }
    fun centre(id: String) = moving[id] ?: geo.centre(id)

    val measurer = rememberTextMeasurer(cacheSize = 0)
    val textColor = MaterialTheme.colorScheme.onBackground
    val labelStyle = TextStyle(fontSize = 13.sp, color = textColor)
    // Measured when first drawn and kept by text, so zoomed-out frames and data refreshes don't re-measure everyone.
    val labels = remember(labelStyle) { HashMap<String, TextLayoutResult>() }
    val labelWidth = Constraints(maxWidth = (geo.pitch - with(density) { 10.dp.toPx() }).toInt())
    fun label(text: String) =
        labels.getOrPut(text) { measurer.measure(text, labelStyle, TextOverflow.Ellipsis, maxLines = 1, constraints = labelWidth) }
    val initialsStyle = TextStyle(fontSize = with(density) { (r * 0.7f).toSp() }, fontWeight = FontWeight.SemiBold, color = Color.White)
    val initials = remember { HashMap<String, TextLayoutResult>() }
    val badges = remember(state.hidden, labelStyle) {
        state.hidden.mapValues { (_, n) -> measurer.measure("+$n", labelStyle.copy(fontWeight = FontWeight.SemiBold)) }
    }
    val photos = remember { mutableStateMapOf<String, ImageBitmap>() }
    val context = LocalContext.current
    LaunchedEffect(state.nodes) {
        val loader = SingletonImageLoader.get(context)
        // shortcut: loads every photo up front at 128 px; switch to loading only visible bubbles if large trees use too much memory.
        state.nodes.values.filter { it.person.photoPath != null && it.person.id !in photos }.forEach { n ->
            // Software bitmaps: circle() redraws the photo on a plain Canvas, which can't read hardware bitmaps.
            val request = ImageRequest.Builder(context).data(File(n.person.photoPath!!)).size(128).allowHardware(false).build()
            (loader.execute(request) as? SuccessResult)?.image?.toBitmap()?.let { photos[n.person.id] = it.circle() }
        }
    }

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
    val curve = remember { Path() }

    /** Where a fold's "+N" badge sits: above the bubble for a fold upwards, under the name for one downwards. */
    fun badgeAt(id: String): Offset? = when (state.view.folds[id]) {
        Fold.UP -> centre(id) - Offset(0f, r + badgeGap)
        Fold.DOWN -> centre(id) + Offset(0f, labelBand + badgeGap)
        null -> null
    }?.takeIf { id in state.hidden }

    fun world(screen: Offset) = Offset((screen.x - camera.ox) / camera.scale, (screen.y - camera.oy) / camera.scale)
    fun hit(world: Offset) = state.nodes.keys.firstOrNull { id -> (centre(id) - world).getDistance() <= r * 1.2f }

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
                        dragged?.let { id ->
                            moving[id]?.let { onMove(id, (it.x - geo.origin.x) / geo.pitch, (it.y - geo.origin.y) / geo.row) }
                        }
                        dragged = null
                    },
                    onDragCancel = {
                        dragged?.let(moving::remove)
                        dragged = null
                    },
                    onDrag = { _, amount -> dragged?.let { id -> moving[id] = centre(id) + amount / camera.scale } }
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
    ) {
        if (camera.ox.isNaN()) return@Canvas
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
        // One read of the drag state per frame, and one path rebuilt for every curve.
        val moved = moving.toMap()
        val path = curve
        val t = morph.t
        val animating = t < 1f
        val pinAt = morph.still?.let { if (it in state.nodes) geo.centre(it) else null }
        fun centre(id: String): Offset {
            moved[id]?.let { return it }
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
                path.cubicTo(start.x, mid, end.x, mid, end.x, end.y)
                val alpha = min(fade(p.child), p.parents.minOf(::fade))
                drawPath(path, line, alpha, Stroke(stroke, pathEffect = if (p.kind == LineKind.STEP) dashed else null))
            }
            for (ll in l.looseLines) {
                if (skip(ll.a, ll.b)) continue
                val a = centre(ll.a)
                val b = centre(ll.b)
                if (!visible(a, b)) continue
                path.rewind()
                if (a.y == b.y) {
                    // Same row: arc over the bubbles in between.
                    path.moveTo(a.x, a.y - r)
                    path.quadraticTo((a.x + b.x) / 2, a.y - r - abs(b.x - a.x) * 0.25f, b.x, b.y - r)
                } else {
                    path.moveTo(a.x, a.y)
                    path.lineTo(b.x, b.y)
                }
                drawPath(path, line, min(fade(ll.a), fade(ll.b)), Stroke(stroke, pathEffect = dotted))
            }
        }

        fun DrawScope.node(id: String, n: TreeNode) {
            val c = centre(id)
            if (!view.contains(c)) return
            val f = fade(id)
            val rr = r * f
            val alpha = (if (n.person.isDeceased) 0.5f else 1f) * f
            if (id == state.meId) drawCircle(accent, rr + 5.dp.toPx() * f, c, alpha = f, style = Stroke(3.dp.toPx()))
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
                    sexMarks[n.person.sex]?.let { mark ->
                        // Small symbol on a page-coloured dot at the bubble's top right.
                        val m = c + Offset(r * 0.72f, -r * 0.72f)
                        val mr = r * 0.42f
                        drawCircle(page, mr, m, alpha = alpha)
                        translate(m.x - mr * 0.8f, m.y - mr * 0.8f) { with(mark) { draw(Size(mr * 1.6f, mr * 1.6f), alpha, markTint) } }
                    }
                }
            }
            if (s >= LABEL_MIN_SCALE) pill(label(n.label), Offset(c.x, c.y + rr + pillGap), page, pillPad, alpha)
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
            lines(layout) { _, _ -> false }
            // Lines to people on their way out, from the layout they're leaving.
            if (animating) morph.old?.let { o -> lines(o.state.layout) { a, b -> a in state.nodes && b in state.nodes } }
            for ((id, n) in state.nodes) node(id, n)
            if (animating) for ((id, n) in morph.gone) node(id, n)
        }
        if (s < LABEL_MIN_SCALE) {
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
}

/** Draws [text] centred horizontally under [top] on a page-coloured pill that hides the lines behind it. */
private fun DrawScope.pill(text: TextLayoutResult, top: Offset, background: Color, pad: Float, alpha: Float) {
    val w = text.size.width + pad * 2
    val h = text.size.height.toFloat()
    drawRoundRect(background, Offset(top.x - w / 2, top.y), Size(w, h), CornerRadius(h / 2), alpha = 0.92f)
    drawText(text, topLeft = Offset(top.x - text.size.width / 2f, top.y), alpha = alpha)
}

/** A square copy of the photo cut to a circle, drawn as is in place of a clip on every frame. */
private fun Bitmap.circle(): ImageBitmap {
    val side = min(width, height)
    val out = createBitmap(side, side)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    android.graphics.Canvas(out).apply {
        drawCircle(side / 2f, side / 2f, side / 2f, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        drawBitmap(this@circle, ((side - width) / 2).toFloat(), ((side - height) / 2).toFloat(), paint)
    }
    return out.asImageBitmap()
}

private fun DrawScope.centred(text: TextLayoutResult, at: Offset, alpha: Float) =
    drawText(text, topLeft = at - Offset(text.size.width / 2f, text.size.height / 2f), alpha = alpha)
