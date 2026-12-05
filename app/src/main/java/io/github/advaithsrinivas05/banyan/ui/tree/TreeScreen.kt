package io.github.advaithsrinivas05.banyan.ui.tree

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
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
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.toBitmap
import io.github.advaithsrinivas05.banyan.domain.LineKind
import io.github.advaithsrinivas05.banyan.domain.Sex
import io.github.advaithsrinivas05.banyan.ui.common.FemaleIcon
import io.github.advaithsrinivas05.banyan.ui.common.MaleIcon
import io.github.advaithsrinivas05.banyan.ui.common.initials
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import io.github.advaithsrinivas05.banyan.ui.theme.accentButtonColors
import java.io.File
import kotlin.math.abs
import kotlin.math.min

private val Pitch = 88.dp
private val RowHeight = 150.dp
private val Radius = 26.dp

// Names are drawn at this size at 100% and scale with the tree; below this zoom they'd be too small to read.
private const val LABEL_MIN_SCALE = 0.75f
private const val INITIALS_MIN_SCALE = 0.45f
private const val MIN_SCALE = 0.08f
private const val MAX_SCALE = 2.5f

@Composable
fun TreeScreen(onOpenPerson: (String) -> Unit, viewModel: TreeViewModel = hiltViewModel()) {
    val state = viewModel.state.collectAsStateWithLifecycle().value ?: return
    Box(Modifier.fillMaxSize()) {
        TreeCanvas(state, onOpenPerson)
        if (state.nodes.size == 1) {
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
        }
    }
}

@Composable
private fun TreeCanvas(state: TreeState, onOpenPerson: (String) -> Unit) {
    val density = LocalDensity.current
    val pitch = with(density) { Pitch.toPx() }
    val row = with(density) { RowHeight.toPx() }
    val r = with(density) { Radius.toPx() }
    val layout = state.layout
    fun centre(id: String) = Offset(layout.x.getValue(id) * pitch, layout.generation.getValue(id) * row)

    var scale by rememberSaveable { mutableFloatStateOf(1f) }
    var ox by rememberSaveable { mutableFloatStateOf(Float.NaN) }
    var oy by rememberSaveable { mutableFloatStateOf(0f) }
    // People whose names stay visible when zoomed out: the user plus anyone tapped.
    var tapped by rememberSaveable { mutableStateOf(listOf<String>()) }

    val measurer = rememberTextMeasurer(cacheSize = 0)
    val textColor = MaterialTheme.colorScheme.onBackground
    val labelStyle = TextStyle(fontSize = 13.sp, color = textColor)
    val labels = remember(state, labelStyle) {
        val c = Constraints(maxWidth = (pitch - with(density) { 10.dp.toPx() }).toInt())
        state.nodes.mapValues { (_, n) -> measurer.measure(n.label, labelStyle, TextOverflow.Ellipsis, maxLines = 1, constraints = c) }
    }
    val initials = remember(state) {
        val style = TextStyle(fontSize = with(density) { (r * 0.7f).toSp() }, fontWeight = FontWeight.SemiBold, color = Color.White)
        state.nodes.mapValues { (_, n) -> measurer.measure(n.person.initials, style) }
    }
    val photos = remember { mutableStateMapOf<String, ImageBitmap>() }
    val context = LocalContext.current
    LaunchedEffect(state) {
        val loader = SingletonImageLoader.get(context)
        // shortcut: loads every photo up front at 128 px; switch to loading only visible bubbles if large trees use too much memory.
        state.nodes.values.filter { it.person.photoPath != null && it.person.id !in photos }.forEach { n ->
            val request = ImageRequest.Builder(context).data(File(n.person.photoPath!!)).size(128).build()
            (loader.execute(request) as? SuccessResult)?.image?.toBitmap()?.asImageBitmap()?.let { photos[n.person.id] = it }
        }
    }

    val line = MaterialTheme.colorScheme.onSurfaceVariant
    val page = MaterialTheme.colorScheme.background
    val bubbleDefault = MaterialTheme.colorScheme.secondary
    val meRing = LocalContrast.current.accentFill
    val sexMarks = mapOf(Sex.FEMALE to rememberVectorPainter(FemaleIcon), Sex.MALE to rememberVectorPainter(MaleIcon))
    val markTint = remember(textColor) { ColorFilter.tint(textColor) }
    val grey = remember { ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) }
    val pillPad = with(density) { 6.dp.toPx() }
    val pillGap = with(density) { 4.dp.toPx() }
    val labelBand = r + pillGap + with(density) { 22.dp.toPx() }

    Canvas(
        Modifier
            .fillMaxSize()
            .onSizeChanged { size ->
                if (ox.isNaN()) {
                    val me = centre(state.meId)
                    ox = size.width / 2f - me.x * scale
                    oy = size.height * 0.4f - me.y * scale
                }
            }
            .pointerInput(Unit) {
                detectTransformGestures { centroid, pan, zoom, _ ->
                    val next = (scale * zoom).coerceIn(MIN_SCALE, MAX_SCALE)
                    ox = (ox - centroid.x) * (next / scale) + centroid.x + pan.x
                    oy = (oy - centroid.y) * (next / scale) + centroid.y + pan.y
                    scale = next
                }
            }
            .pointerInput(state) {
                detectTapGestures { tap ->
                    val world = Offset((tap.x - ox) / scale, (tap.y - oy) / scale)
                    val hit = state.nodes.keys.firstOrNull { id -> (centre(id) - world).getDistance() <= r * 1.2f }
                    if (hit != null) {
                        if (hit !in tapped) tapped = tapped + hit
                        onOpenPerson(hit)
                    }
                }
            }
    ) {
        if (ox.isNaN()) return@Canvas
        val s = scale
        val view = Rect(-ox / s, -oy / s, (size.width - ox) / s, (size.height - oy) / s).inflate(pitch)
        // Lines keep a steady on-screen width when zoomed out instead of thinning to nothing.
        val k = 1f / min(s, 1f)
        val stroke = 2.dp.toPx() * k
        val dashed = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx() * k, 5.dp.toPx() * k))
        val dotted = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx() * k, 4.dp.toPx() * k))
        fun visible(a: Offset, b: Offset) = Rect(min(a.x, b.x), min(a.y, b.y), maxOf(a.x, b.x), maxOf(a.y, b.y)).overlaps(view)

        withTransform({
            translate(ox, oy)
            scale(s, s, Offset.Zero)
        }) {
            for (c in layout.couples) {
                val a = centre(c.a)
                val b = centre(c.b)
                if (!visible(a, b)) continue
                drawLine(line, a + Offset(r, 0f), b - Offset(r, 0f), stroke, pathEffect = if (c.ex) dashed else null)
            }
            for (p in layout.parentLines) {
                val tops = p.parents.map(::centre)
                val start = Offset(tops.map { it.x }.average().toFloat(), tops.first().y)
                val end = centre(p.child) - Offset(0f, r + 2.dp.toPx())
                if (!visible(start, end)) continue
                // A couple's stem drops between their name pills; curves start below the name row.
                val stemEnd = start.y + labelBand
                val mid = (stemEnd + end.y) / 2
                val path = Path().apply {
                    moveTo(start.x, if (tops.size == 2) start.y else start.y + r)
                    lineTo(start.x, stemEnd)
                    cubicTo(start.x, mid, end.x, mid, end.x, end.y)
                }
                drawPath(path, line, style = Stroke(stroke, pathEffect = if (p.kind == LineKind.STEP) dashed else null))
            }
            for (l in layout.looseLines) {
                val a = centre(l.a)
                val b = centre(l.b)
                if (!visible(a, b)) continue
                val path = Path().apply {
                    if (a.y == b.y) {
                        // Same row: arc over the bubbles in between.
                        moveTo(a.x, a.y - r)
                        quadraticTo((a.x + b.x) / 2, a.y - r - abs(b.x - a.x) * 0.25f, b.x, b.y - r)
                    } else {
                        moveTo(a.x, a.y)
                        lineTo(b.x, b.y)
                    }
                }
                drawPath(path, line, style = Stroke(stroke, pathEffect = dotted))
            }
            for ((id, n) in state.nodes) {
                val c = centre(id)
                if (!view.contains(c)) continue
                val alpha = if (n.person.isDeceased) 0.5f else 1f
                if (id == state.meId) drawCircle(meRing, r + 5.dp.toPx(), c, style = Stroke(3.dp.toPx()))
                val photo = photos[id]
                if (photo != null) {
                    val circle = Path().apply { addOval(Rect(c, r)) }
                    clipPath(circle) {
                        drawImage(
                            photo,
                            dstOffset = IntOffset((c.x - r).toInt(), (c.y - r).toInt()),
                            dstSize = IntSize((2 * r).toInt(), (2 * r).toInt()),
                            alpha = alpha,
                            colorFilter = if (n.person.isDeceased) grey else null
                        )
                    }
                } else {
                    drawCircle(n.color?.let { Color(it) } ?: bubbleDefault, r, c, alpha = alpha)
                    if (s >= INITIALS_MIN_SCALE) {
                        centred(initials.getValue(id), c, alpha)
                        sexMarks[n.person.sex]?.let { mark ->
                            // Small symbol on a page-coloured dot at the bubble's top right.
                            val m = c + Offset(r * 0.72f, -r * 0.72f)
                            val mr = r * 0.42f
                            drawCircle(page, mr, m, alpha = alpha)
                            translate(m.x - mr * 0.8f, m.y - mr * 0.8f) { with(mark) { draw(Size(mr * 1.6f, mr * 1.6f), alpha, markTint) } }
                        }
                    }
                }
                if (s >= LABEL_MIN_SCALE) pill(labels.getValue(id), Offset(c.x, c.y + r + pillGap), page, pillPad, alpha)
            }
        }
        if (s < LABEL_MIN_SCALE) {
            // Zoomed out: only the user's name and tapped people's names, at a readable fixed size.
            for (id in listOf(state.meId) + tapped) {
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

private fun DrawScope.centred(text: TextLayoutResult, at: Offset, alpha: Float) =
    drawText(text, topLeft = at - Offset(text.size.width / 2f, text.size.height / 2f), alpha = alpha)
