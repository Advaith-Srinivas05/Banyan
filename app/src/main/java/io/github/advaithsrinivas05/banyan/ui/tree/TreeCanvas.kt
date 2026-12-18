package io.github.advaithsrinivas05.banyan.ui.tree

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalDensity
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
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.advaithsrinivas05.banyan.domain.FamilyLayout
import io.github.advaithsrinivas05.banyan.domain.Fold
import io.github.advaithsrinivas05.banyan.domain.LineKind
import io.github.advaithsrinivas05.banyan.domain.RelationType
import io.github.advaithsrinivas05.banyan.domain.Sex
import io.github.advaithsrinivas05.banyan.ui.common.Camera
import io.github.advaithsrinivas05.banyan.ui.common.FemaleIcon
import io.github.advaithsrinivas05.banyan.ui.common.MaleIcon
import io.github.advaithsrinivas05.banyan.ui.common.centred
import io.github.advaithsrinivas05.banyan.ui.common.initials
import io.github.advaithsrinivas05.banyan.ui.common.pill
import io.github.advaithsrinivas05.banyan.ui.common.rememberCirclePhotos
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

private val Pitch = 88.dp
private val RowHeight = 150.dp
private val Radius = 26.dp

// Names are drawn at this size at 100% and scale with the tree; below this zoom they'd be too small to read.
internal const val LABEL_MIN_SCALE = 0.75f
private const val INITIALS_MIN_SCALE = 0.45f

/** Sizes the tree is drawn and touched with, in pixels. */
internal class TreeMetrics(density: Density) {
    val pitch = with(density) { Pitch.toPx() }
    val row = with(density) { RowHeight.toPx() }
    val radius = with(density) { Radius.toPx() }
    val pillPad = with(density) { 6.dp.toPx() }
    val pillGap = with(density) { 4.dp.toPx() }
    val labelBand = radius + pillGap + with(density) { 22.dp.toPx() }
    val badgeGap = with(density) { 16.dp.toPx() }
    val spanLine = with(density) { 15.dp.toPx() }

    // How near on screen the held bubble must come to someone to link, however far the tree is zoomed out.
    val reach = with(density) { 28.dp.toPx() }

    /** Where a fold's "+N" badge sits: above the bubble for a fold upwards, under the name for one downwards. */
    fun badgeAt(scene: TreeScene, id: String): Offset? {
        val state = scene.state
        if (id !in state.hidden || id !in scene) return null
        val c = scene.centre(id)
        return when (state.view.folds[id]) {
            Fold.UP -> c - Offset(0f, radius + badgeGap)
            Fold.DOWN -> c + Offset(0f, labelBand + badgeGap + if (state.nodes[id]?.lifeSpan != null) spanLine else 0f)
            null -> null
        }
    }
}

/**
 * What the recorded tree depends on at a zoom: line widths keep a steady on-screen width when zoomed out, stepped so
 * a pinch re-records the tree a few times rather than on every frame; names and initials show above their zooms.
 */
private data class Detail(val stroke: Float, val labels: Boolean, val initials: Boolean) {
    companion object {
        fun at(scale: Float): Detail {
            val k = 1f / min(scale, 1f)
            val stepped = 1.25f.pow((ln(k) / ln(1.25f)).roundToInt())
            return Detail(stepped, scale >= LABEL_MIN_SCALE, scale >= INITIALS_MIN_SCALE)
        }
    }
}

private data class WorldKey(
    val scene: TreeScene,
    val detail: Detail,
    val t: Float,
    val landing: Landing?,
    val held: Set<String>?,
    val photos: Int,
    val look: Any
)

private class Recorded {
    var key: WorldKey? = null
    var bounds = Rect.Zero
}

/**
 * Draws the tree. Everyone is recorded once into a GPU layer in world units, and only re-recorded when the people,
 * their glide, the zoom step or the theme change; panning, edge scrolling and camera glides just move that layer, so
 * they cost the same with five people or five hundred. On top, in screen units each frame: the held people of a
 * [session], the ring on who they'd link to and the hint, names kept readable when zoomed out, and a [ring] on
 * someone just added.
 */
@Composable
internal fun TreeCanvas(
    scene: TreeScene,
    camera: Camera,
    morph: Morph,
    metrics: TreeMetrics,
    named: List<String>,
    session: DragSession?,
    ring: String?,
    square: Boolean,
    modifier: Modifier
) {
    val state = scene.state
    val density = LocalDensity.current
    val r = metrics.radius
    val measurer = rememberTextMeasurer(cacheSize = 0)
    val textColor = MaterialTheme.colorScheme.onBackground
    val labelStyle = TextStyle(fontSize = 13.sp, color = textColor, textAlign = TextAlign.Center)
    val spanStyle = SpanStyle(fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    // Narrow enough that a name's pill never covers the line dropping between a couple.
    val labelWidth = Constraints(maxWidth = (metrics.pitch - with(density) { 22.dp.toPx() }).toInt())
    val initialsStyle = TextStyle(fontSize = with(density) { (r * 0.7f).toSp() }, fontWeight = FontWeight.SemiBold, color = Color.White)
    // Measured when first drawn and kept by text, so re-recording the tree doesn't measure everyone again.
    val labels = remember(labelStyle) { HashMap<String, TextLayoutResult>() }
    val initials = remember(initialsStyle) { HashMap<String, TextLayoutResult>() }
    val looseTags = remember(labelStyle) { HashMap<RelationType, TextLayoutResult>() }
    val hints = remember(labelStyle) { HashMap<String, TextLayoutResult>() }
    val farNames = remember(labelStyle) { HashMap<String, TextLayoutResult>() }
    val badges = remember(state.hidden, labelStyle) {
        state.hidden.mapValues { (_, n) -> measurer.measure("+$n", labelStyle.copy(fontWeight = FontWeight.SemiBold)) }
    }
    val outline = remember(labelStyle) { measurer.measure("Not in your tree yet", labelStyle.copy(fontSize = 12.sp)) }
    val photos = rememberCirclePhotos(remember(state.nodes, state.drawer) { (state.nodes.values + state.drawer).map { it.person } })

    val line = MaterialTheme.colorScheme.onSurfaceVariant
    val page = MaterialTheme.colorScheme.background
    val bubbleDefault = MaterialTheme.colorScheme.secondary
    val accent = LocalContrast.current.accentFill
    val onAccent = LocalContrast.current.onAccentFill
    val tertiary = MaterialTheme.colorScheme.tertiary
    val sexMarks = mapOf(Sex.FEMALE to rememberVectorPainter(FemaleIcon), Sex.MALE to rememberVectorPainter(MaleIcon))
    val markTint = remember(textColor) { ColorFilter.tint(textColor) }
    val grey = remember { ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) }
    // Anything that changes how the tree looks without changing who is in it.
    val look = remember(line, page, bubbleDefault, accent, onAccent, textColor, square, labelStyle) { Any() }
    val path = remember { Path() }
    val world = rememberGraphicsLayer()
    val recorded = remember { Recorded() }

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

    // A dotted line between rows says what it is, so it doesn't read as a parent's line.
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

    fun nodeOf(id: String) = state.nodes[id] ?: state.drawer.firstOrNull { it.person.id == id } ?: morph.landing?.nodes?.get(id)

    fun DrawScope.lines(
        l: FamilyLayout,
        detail: Detail,
        centre: (String) -> Offset,
        fade: (String) -> Float,
        skip: (String, String) -> Boolean
    ) {
        val stroke = 2.dp.toPx() * detail.stroke
        val dashed = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx() * detail.stroke, 5.dp.toPx() * detail.stroke))
        val dotted = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx() * detail.stroke, 4.dp.toPx() * detail.stroke))
        for (c in l.couples) {
            if (skip(c.a, c.b)) continue
            val a = centre(c.a)
            val b = centre(c.b)
            // Measured along the line so a dragged partner still connects edge to edge.
            val dir = (b - a) / (b - a).getDistance().coerceAtLeast(1f)
            val fa = fade(c.a)
            val fb = fade(c.b)
            drawLine(line, a + dir * r * fa, b - dir * r * fb, stroke, pathEffect = if (c.ex) dashed else null, alpha = min(fa, fb))
        }
        for (p in l.parentLines) {
            if (p.parents.all { skip(it, p.child) }) continue
            val tops = p.parents.map(centre)
            val start = Offset(tops.map { it.x }.average().toFloat(), tops.map { it.y }.average().toFloat())
            val end = centre(p.child) - Offset(0f, r * fade(p.child) + 2.dp.toPx())
            // A couple's stem drops between their name pills; curves start below the name row.
            val stemEnd = start.y + metrics.labelBand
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
            val alpha = min(fade(p.child), p.parents.minOf(fade))
            drawPath(path, line, alpha, Stroke(stroke, pathEffect = if (p.kind == LineKind.STEP) dashed else null))
        }
        for (ll in l.looseLines) {
            if (skip(ll.a, ll.b)) continue
            val a = centre(ll.a)
            val b = centre(ll.b)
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
                if (detail.labels) {
                    val tag = looseTag(ll.type)
                    val m = start * 0.25f + bend * 0.5f + end * 0.25f
                    pill(tag, m - Offset(0f, tag.size.height / 2f), page, metrics.pillPad, alpha)
                }
            }
        }
    }

    /** One bubble with its marks and name; [see] below 1 draws it see-through and without its name. */
    fun DrawScope.node(id: String, n: TreeNode, c: Offset, f: Float, detail: Detail, see: Float = 1f, badge: Boolean = false) {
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
            if (detail.initials && f == 1f) {
                centred(initials.getOrPut(n.person.initials) { measurer.measure(n.person.initials, initialsStyle) }, c, alpha)
            }
        }
        if (detail.initials && f == 1f) {
            sexMarks[n.person.sex]?.let { mark ->
                // Small symbol on a page-coloured dot at the bubble's top right.
                val m = c + Offset(r * 0.72f, -r * 0.72f)
                val mr = r * 0.42f
                drawCircle(page, mr, m, alpha = alpha)
                translate(m.x - mr * 0.8f, m.y - mr * 0.8f) { with(mark) { draw(Size(mr * 1.6f, mr * 1.6f), alpha, markTint) } }
            }
        }
        if (detail.labels && see == 1f) pill(label(n), Offset(c.x, c.y + rr + metrics.pillGap), page, metrics.pillPad, alpha)
        if (badge) {
            metrics.badgeAt(scene, id)?.let { b ->
                val tl = badges.getValue(id)
                val w = tl.size.width + metrics.pillPad * 2
                val h = tl.size.height + metrics.pillPad
                drawRoundRect(accent, Offset(b.x - w / 2, b.y - h / 2), Size(w, h), CornerRadius(h / 2))
                drawText(tl, onAccent, topLeft = b - Offset(tl.size.width / 2f, tl.size.height / 2f))
            }
        }
    }

    /** Everyone in world units, for the recorded layer. Held people leave a faint copy where they were. */
    fun DrawScope.drawWorld(detail: Detail, held: Set<String>?) {
        val centre = { id: String -> morph.at(scene, id) }
        val fade = { id: String -> morph.fade(scene, id) }
        val stroke = 2.dp.toPx() * detail.stroke
        val dashed = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx() * detail.stroke, 5.dp.toPx() * detail.stroke))
        lines(state.layout, detail, centre, fade) { _, _ -> false }
        for (t in state.smallTrees.values.filter { it.at != null }.distinct()) {
            lines(t.layout, detail, centre, fade) { _, _ -> false }
            val pts = t.members.map(centre)
            val box = Rect(pts.minOf { it.x }, pts.minOf { it.y }, pts.maxOf { it.x }, pts.maxOf { it.y })
                .inflate(r + metrics.pillPad * 2)
                .let { it.copy(bottom = it.bottom + metrics.labelBand - r) }
            drawRoundRect(line, box.topLeft, box.size, CornerRadius(r), alpha = 0.6f, style = Stroke(stroke, pathEffect = dashed))
            drawText(outline, line, box.topLeft - Offset(0f, outline.size.height + metrics.pillGap))
        }
        // Lines to people on their way out, from the layout they're leaving.
        if (morph.animating) {
            morph.old?.let { o -> lines(o.state.layout, detail, centre, fade) { a, b -> a in state.nodes && b in state.nodes } }
        }
        for ((id, n) in state.nodes) {
            node(id, n, centre(id), fade(id), detail, if (held != null && id in held) 0.3f else 1f, badge = !morph.animating)
        }
        if (morph.animating) for ((id, n) in morph.gone) node(id, n, centre(id), fade(id), detail)
        // People coming out of the drawer, waiting where they were let go until their spot loads.
        morph.landing?.let { l -> for ((id, at) in l.at) if (id !in state.nodes) l.nodes[id]?.let { node(id, it, at, 1f, detail) } }
    }

    /** The world area the recorded layer must hold: everyone now, where they're gliding from, and anyone landing. */
    fun worldBounds(): Rect {
        var b = scene.bounds
        morph.old?.takeIf { morph.animating }?.let { o ->
            val ob = o.bounds
            b = Rect(min(b.left, ob.left), min(b.top, ob.top), maxOf(b.right, ob.right), maxOf(b.bottom, ob.bottom))
        }
        morph.landing?.at?.values?.forEach { p ->
            b =
                Rect(
                    min(b.left, p.x - metrics.pitch),
                    min(b.top, p.y - metrics.pitch),
                    maxOf(b.right, p.x + metrics.pitch),
                    maxOf(
                        b.bottom,
                        p.y + metrics.pitch
                    )
                )
        }
        // Room above for badges and the small-tree caption, and below for names.
        return Rect(b.left, b.top - metrics.row / 2, b.right, b.bottom + metrics.row / 2)
    }

    Canvas(modifier) {
        if (camera.ox.isNaN()) return@Canvas
        val s = camera.scale
        val detail = Detail.at(s)
        val d = session
        val key = WorldKey(scene, detail, morph.t, morph.landing, d?.members, photos.size, look)
        if (key != recorded.key) {
            val b = worldBounds()
            // The screen's density, not this draw scope: recording through it asks the two scopes for density forever.
            world.record(density, layoutDirection, IntSize(b.width.toInt().coerceAtLeast(1), b.height.toInt().coerceAtLeast(1))) {
                translate(-b.left, -b.top) { drawWorld(detail, d?.members) }
            }
            recorded.key = key
            recorded.bounds = b
        }
        withTransform({
            translate(camera.ox, camera.oy)
            scale(s, s, Offset.Zero)
            translate(recorded.bounds.left, recorded.bounds.top)
        }) { drawLayer(world) }

        // Zoomed out: only the user's name and tapped or searched people's names, at a readable fixed size.
        if (s < LABEL_MIN_SCALE) {
            for (id in listOf(state.meId) + named) {
                val n = state.nodes[id] ?: continue
                val c = camera.screen(morph.at(scene, id))
                if (c.x < 0 || c.y < 0 || c.x > size.width || c.y > size.height) continue
                val text = farNames.getOrPut(n.label) { measurer.measure(n.label, labelStyle.copy(fontSize = 12.sp), maxLines = 1) }
                pill(text, Offset(c.x, c.y + r * s + metrics.pillGap), page, metrics.pillPad, 1f)
            }
        }

        ring?.takeIf { it in scene }?.let { id ->
            drawCircle(tertiary, r * s + 6.dp.toPx(), camera.screen(morph.at(scene, id)), style = Stroke(3.dp.toPx()))
        }

        if (d == null) return@Canvas
        val shift = d.shift(camera)
        val to = d.target
        val held = { id: String -> d.start.getValue(id) + shift }
        withTransform({
            translate(camera.ox, camera.oy)
            scale(s, s, Offset.Zero)
        }) {
            // A held small tree keeps its lines.
            state.smallTrees[d.id]?.takeIf { d.members.size > 1 }?.let { t ->
                lines(t.layout, detail, { held(it) }, { 1f }) { _, _ -> false }
            }
            to?.takeIf { it in scene }?.let {
                drawCircle(accent, r + 8.dp.toPx() / s, morph.at(scene, it), style = Stroke(3.dp.toPx() / s))
            }
            // See-through over someone, so who they'd be linked to stays visible.
            val see = if (to != null) 0.45f else 1f
            for (id in d.members) nodeOf(id)?.let { node(id, it, held(id), 1f, detail, see) }
        }
        // What letting go now would do, above the finger so it isn't hidden under it.
        val text = d.hint { state.nodes[it]?.label }
        val tl = hints.getOrPut(text) { measurer.measure(text, labelStyle.copy(fontWeight = FontWeight.SemiBold), maxLines = 1) }
        val bubbleTop = camera.screen(held(d.id)).y - r * s
        val top = Offset(d.finger.x, min(bubbleTop, d.finger.y - 48.dp.toPx()) - 12.dp.toPx() - tl.size.height)
        if (to != null) {
            val w = tl.size.width + metrics.pillPad * 2
            val h = tl.size.height.toFloat()
            drawRoundRect(accent, Offset(top.x - w / 2, top.y), Size(w, h), CornerRadius(h / 2))
            drawText(tl, onAccent, topLeft = Offset(top.x - tl.size.width / 2f, top.y))
        } else {
            pill(tl, top, page, metrics.pillPad, 1f)
        }
    }
}
