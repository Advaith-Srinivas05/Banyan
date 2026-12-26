package io.github.advaithsrinivas05.banyan.ui.common

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.offset
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import io.github.advaithsrinivas05.banyan.ui.theme.BrandColors
import io.github.advaithsrinivas05.banyan.ui.theme.LocalBrand
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import kotlin.math.roundToInt

/**
 * Runs from 0 to 1 as a tab opens, for its words to rise into place as the old tab's fade away. It stays at 1 on coming
 * back from a page over the tab, and when not [on].
 */
@Composable
fun rememberEntrance(spec: AnimationSpec<Float>, on: Boolean = true): State<Float> {
    var entered by rememberSaveable { mutableStateOf(!on) }
    val progress = remember { Animatable(if (entered) 1f else 0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, spec)
        entered = true
    }
    return progress.asState()
}

/** Fades and rises into place while the [entrance], which runs evenly, goes from [from] to [to]. */
fun Modifier.enters(entrance: State<Float>, from: Float, to: Float) = layout { content, limits ->
    // The layer reaches past the edges, as it cuts off a card's shadow there until the fade ends.
    val extra = ShadowRoom.roundToPx()
    val placed = content.measure(limits.offset(extra * 2, extra * 2))
    layout(placed.width - extra * 2, placed.height - extra * 2) { placed.place(-extra, -extra) }
}.graphicsLayer {
    val t = LinearOutSlowInEasing.transform(((entrance.value - from) / (to - from)).coerceIn(0f, 1f))
    alpha = t
    translationY = Rise.toPx() * (1 - t)
}.padding(ShadowRoom)

/** Room for a card's shadow around it. */
private val ShadowRoom = 12.dp

/** How far words rise as they come in. */
private val Rise = 10.dp

/** How tall the banner's search pill is, at the usual text size. */
private val PillHeight = 56.dp

/** How far the pill hangs over the banner's edge. */
val BannerOverhang = 28.dp

/** The banner's height with its pill, below the status bar and at the usual text size. */
val BannerHeight = 130.dp

/**
 * A tab's header: Home's banner made smaller, with [title], a [line] about what's on the page and a search [pill] over
 * its edge, [buttons] at the pill's end. Fixed over a page it's always the same height, so the page can leave it room.
 *
 * [select] takes the words' place while picking from what's on the page, and nothing else moves. [away] from 0 to 1
 * slides the banner off the top and leaves the pill and [buttons] floating.
 */
@Composable
fun TabBanner(
    title: String,
    line: String,
    modifier: Modifier = Modifier,
    away: () -> Float = { 0f },
    select: (@Composable RowScope.() -> Unit)? = null,
    buttons: @Composable RowScope.() -> Unit = {},
    pill: @Composable () -> Unit
) {
    val brand = LocalBrand.current
    val contrast = LocalContrast.current
    val status = WindowInsets.statusBars
    val selecting = animateFloatAsState(if (select != null) 1f else 0f, tween(200), label = "words to select")
    val words = rememberEntrance(tween(350, delayMillis = 120, easing = LinearOutSlowInEasing))
    Layout(
        {
            // A Surface, so what's scrolled under the banner can't be tapped through it.
            Surface(color = brand.container) {
                Leaves(brand, Modifier.fillMaxSize().graphicsLayer { alpha = lerp(1f, 0.35f, selecting.value) })
            }
            Text(
                title,
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineSmall.copy(fontSize = 26.sp),
                fontWeight = FontWeight.SemiBold,
                color = brand.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(line, style = MaterialTheme.typography.bodyMedium, color = brand.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Ticks are filled in the banner's text colour, as the accent is too close to the banner itself.
                CompositionLocalProvider(
                    LocalContentColor provides brand.content,
                    LocalContrast provides contrast.copy(accentFill = brand.content, onAccentFill = brand.container)
                ) { select?.invoke(this) }
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = contrast.cardBorder ?: BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 3.dp
            ) { Box(contentAlignment = Alignment.CenterStart, propagateMinConstraints = true) { pill() } }
            Row(verticalAlignment = Alignment.CenterVertically) {
                CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant) { buttons() }
            }
        },
        modifier.fillMaxWidth()
    ) { parts, limits ->
        val t = away()
        val w = limits.maxWidth
        val loose = Constraints(maxWidth = w)
        val top = status.getTop(this)
        val over = BannerOverhang.roundToPx()
        val side = 20.dp.roundToPx()
        val full = PillHeight.roundToPx()

        val name = parts[1].measure(Constraints(maxWidth = w - side * 2))
        val about = parts[2].measure(Constraints(maxWidth = w - side * 2))
        val aboutTop = 6.dp.roundToPx() + name.height + 2.dp.roundToPx()
        val tall = maxOf(BannerHeight.roundToPx() - over, aboutTop + about.height + over + 10.dp.roundToPx())
        val back = parts[0].measure(Constraints.fixed(w, top + tall))
        val room = tall - over
        val picking = parts[3].measure(Constraints(minWidth = w - 16.dp.roundToPx(), maxWidth = w - 16.dp.roundToPx(), maxHeight = room))

        val tail = parts[5].measure(loose)
        val wide = w - 32.dp.roundToPx()
        val shut = if (t == 0f) wide else parts[4].maxIntrinsicWidth(Constraints.Infinity).coerceAtMost(w - tail.width - 36.dp.roundToPx())
        val pillHeight = lerp(full, 44.dp.roundToPx(), t)
        val pillWidth = lerp(wide, shut, t)
        val find = parts[4].measure(
            if (t == 0f) Constraints(pillWidth, pillWidth, pillHeight) else Constraints.fixed(pillWidth, pillHeight)
        )
        val pillTop = top + lerp(room, 12.dp.roundToPx(), t)

        layout(w, top + room + maxOf(full, find.height)) {
            val up = ((top + tall) * t).roundToInt()
            back.place(0, -up)
            val fade = (1 - t * 2.6f).coerceAtLeast(0f)
            val pick = selecting.value
            fun rise(w: Float) = (Rise.toPx() * (1 - w)).roundToInt()
            // Left out rather than see-through while picking, so screen readers don't find them.
            if (pick < 1f) {
                val nameIn = words.value
                // The line follows the title.
                val lineIn = ((nameIn - 0.3f) / 0.7f).coerceAtLeast(0f)
                name.placeRelativeWithLayer(side, top + 6.dp.roundToPx() - up + rise(nameIn)) { alpha = fade * nameIn * (1 - pick) }
                about.placeRelativeWithLayer(side, top + aboutTop - up + rise(lineIn)) { alpha = fade * lineIn * (1 - pick) }
            }
            if (select != null) {
                picking.placeRelativeWithLayer(8.dp.roundToPx(), top + (room - picking.height) / 2 - up) { alpha = fade * pick }
            }
            find.placeRelative(lerp(16.dp, 12.dp, t).roundToPx(), pillTop)
            tail.placeRelative(w - lerp(24.dp, 14.dp, t).roundToPx() - tail.width, pillTop + (find.height - tail.height) / 2)
        }
    }
}

/** A [TabBanner] pill that opens a search page: [label] is what screen readers say. [end] keeps clear of its buttons. */
@Composable
fun BannerSearch(text: String, label: String, onClick: () -> Unit, end: Dp = 18.dp) {
    Row(
        Modifier.fillMaxSize().clickable(role = Role.Button, onClick = onClick).padding(start = 16.dp, end = end),
        Arrangement.spacedBy(12.dp),
        Alignment.CenterVertically
    ) {
        Icon(Icons.Default.Search, label, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text,
            Modifier.clearAndSetSemantics {},
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** The filled round button at the end of a [TabBanner]'s pill, for adding what the page lists. */
@Composable
fun BannerButton(icon: Painter, label: String, onClick: () -> Unit) {
    val fill = LocalContrast.current
    FilledIconButton(
        onClick,
        Modifier.size(40.dp),
        colors = IconButtonDefaults.filledIconButtonColors(fill.accentFill, fill.onAccentFill)
    ) { Icon(icon, label, Modifier.size(22.dp)) }
}

/**
 * The banyan's leaves coming in from the top right corner, drawn on a 384 wide board. A part of a banner that starts
 * [above] under its top passes that on, so the parts join up.
 */
@Composable
internal fun Leaves(brand: BrandColors, modifier: Modifier, above: Dp = 0.dp) = Canvas(modifier.clipToBounds()) {
    val (back, low, mid, front) = brand.leaves
    fun oval(color: Color, cx: Float, cy: Float, rx: Float, ry: Float) = drawOval(color, Offset(cx - rx, cy - ry), Size(rx * 2, ry * 2))
    val px = 1.dp.toPx()
    val left = size.width - 384 * px
    val up = -above.toPx()
    withTransform({
        translate(left, up)
        scale(px, px, Offset.Zero)
    }) {
        listOf(262f to (40f to 78f), 284f to (48f to 98f), 338f to (56f to 104f), 358f to (50f to 86f)).forEach { (x, ys) ->
            drawLine(low, Offset(x, ys.first), Offset(x, ys.second), 2.5f, StrokeCap.Round)
        }
        oval(back, 300f, 20f, 110f, 44f)
        oval(low, 250f, 6f, 60f, 32f)
        oval(mid, 330f, 4f, 78f, 38f)
        oval(front, 384f, 22f, 46f, 34f)
        listOf(Triple(222f, 66f, 2.5f), Triple(310f, 84f, 2f), Triple(196f, 34f, 1.6f))
            .forEach { (x, y, r) -> drawCircle(brand.accent, r, Offset(x, y)) }
    }
}
