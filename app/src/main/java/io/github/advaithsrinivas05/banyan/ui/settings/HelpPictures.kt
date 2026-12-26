package io.github.advaithsrinivas05.banyan.ui.settings

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextMotion
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.advaithsrinivas05.banyan.R
import io.github.advaithsrinivas05.banyan.ui.common.StarIcon
import io.github.advaithsrinivas05.banyan.ui.theme.Contrast
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import io.github.advaithsrinivas05.banyan.ui.touch.LogIcon

// Pictures are drawn on a board this size, then scaled to fit.
private const val W = 320f
private const val H = 170f
private const val LOOP_MS = 4500

/** One thing Banyan does, shown as a moving picture over its [caption]. */
internal enum class HelpScene(val caption: String, val draw: Stage.() -> Unit) {
    LINK("Drag someone onto another person to link them.", { link() }),
    ZOOM("Pinch to zoom. Drag to move around.", { zoom() }),
    TAP("Tap someone for their details or to add a relative.", { tap() }),
    GROUPS("Hold someone, then drag them onto someone they know.", { groups() }),
    PEOPLE("Hold someone to pick several at once.", { people() }),
    ADD_DATE("Tap the pencil on someone's page to add their dates.", { addDate() }),
    DATES("Tap a day to see who it's for.", { dates() }),
    OFTEN("Choose how often on someone's Activity tab.", { often() }),
    LOG("Tap the speech bubbles to log a call or a visit.", { log() }),
    WIDGETS("Hold your home screen, then choose Widgets.", { widgets() }),
    PHONE("Save a backup, then restore it on the new phone.", { phone() })
}

/** [scene] over and over. With Android's animations off it stands still at its last moment. */
@Composable
internal fun MovingHelpPicture(scene: HelpScene) {
    val time by rememberInfiniteTransition(label = "help")
        .animateFloat(0f, 1f, infiniteRepeatable(tween(LOOP_MS, easing = LinearEasing)), "scene")
    HelpPicture(scene) { time }
}

/** [scene] at [time], from 0 to 1. */
@Composable
internal fun HelpPicture(scene: HelpScene, time: () -> Float = { 1f }) {
    val tools = Tools(
        rememberTextMeasurer(cacheSize = 32),
        MaterialTheme.colorScheme,
        LocalContrast.current,
        rememberVectorPainter(LogIcon),
        rememberVectorPainter(StarIcon),
        rememberVectorPainter(Icons.Default.Edit),
        painterResource(R.drawable.ic_nav_groups)
    )
    Canvas(Modifier.helpBoard()) { scale(size.width / W, Offset.Zero) { scene.draw(Stage(this, time(), tools)) } }
}

/** The tinted board a picture is drawn on. */
@Composable
internal fun Modifier.helpBoard() = fillMaxWidth()
    .background(MaterialTheme.colorScheme.secondaryContainer)
    .clipToBounds()
    .padding(horizontal = 12.dp, vertical = 6.dp)
    .aspectRatio(W / H)

internal class Tools(
    val measurer: TextMeasurer,
    val scheme: ColorScheme,
    val contrast: Contrast,
    val log: Painter,
    val star: Painter,
    val pencil: Painter,
    val group: Painter
)

/** A scene at [time], from 0 to 1, with what every scene draws with. */
internal class Stage(scope: DrawScope, private val time: Float, private val tools: Tools) : DrawScope by scope {
    private val scheme = tools.scheme
    private val ink = scheme.onSecondaryContainer
    private val card = scheme.surfaceContainerLow
    private val accent = tools.contrast.accentFill
    private val onAccent = tools.contrast.onAccentFill
    private val line = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round)

    /** How far along a move between [from] and [to] is, easing in and out. */
    private fun step(from: Float, to: Float) = ((time - from) / (to - from)).coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }

    /** Shown between [from] and [to], fading at both ends. */
    private fun during(from: Float, to: Float) = step(from, from + 0.08f) * (1 - step(to - 0.08f, to))

    private fun text(
        s: String,
        x: Float,
        y: Float,
        size: Float,
        color: Color = scheme.onSurface,
        bold: Boolean = false,
        centred: Boolean = false,
        alpha: Float = 1f
    ) {
        val style = TextStyle(color, size.sp, if (bold) FontWeight.SemiBold else null, textMotion = TextMotion.Animated)
        // The board's units, so the words keep their place in the picture whatever the phone's text size.
        val t = tools.measurer.measure(s, style, softWrap = false, density = Density(1f))
        drawText(t, topLeft = Offset(if (centred) x - t.size.width / 2f else x, y - t.size.height / 2f), alpha = alpha)
    }

    private fun bubble(x: Float, y: Float, r: Float, name: String, color: Color = scheme.secondary, named: Boolean = false) {
        drawCircle(color, r, Offset(x, y))
        text(name.take(1), x, y, r * 0.8f, if (color == scheme.tertiary) scheme.onTertiary else Color.White, bold = true, centred = true)
        if (named) text(name, x, y + r + 11, 12.5f, ink, centred = true)
    }

    private fun box(x: Float, y: Float, w: Float, h: Float, r: Float = 14f, fill: Color = card, edge: Color = scheme.outlineVariant) {
        drawRoundRect(fill, Offset(x, y), Size(w, h), CornerRadius(r))
        drawRoundRect(edge, Offset(x, y), Size(w, h), CornerRadius(r), style = Stroke(1f))
    }

    private fun finger(x: Float, y: Float, alpha: Float, color: Color = ink) {
        drawCircle(color, 16f, Offset(x, y), alpha = 0.28f * alpha)
        drawCircle(color, 16f, Offset(x, y), alpha = 0.85f * alpha, style = Stroke(2f))
    }

    private fun tap(x: Float, y: Float) = finger(x, y, during(0.08f, 0.36f))

    /** The ring that fills while someone is held. */
    private fun hold(x: Float, y: Float, r: Float, color: Color = ink) = drawArc(
        color,
        -90f,
        360 * step(0.08f, 0.32f),
        false,
        Offset(x - r, y - r),
        Size(r * 2, r * 2),
        alpha = 1 - step(0.4f, 0.46f),
        style = Stroke(3f)
    )

    // Compose hides this class's own functions inside its transforms, so these take a plain function.
    private fun moved(x: Float, y: Float, draw: () -> Unit) = translate(x, y) { draw() }

    private fun scaled(by: Float, x: Float, y: Float, draw: () -> Unit) = scale(by, Offset(x, y)) { draw() }

    /** What a tap opens, sliding up from below. */
    private fun rising(draw: () -> Unit) = moved(0f, 100 * (1 - step(0.28f, 0.44f)), draw)

    private fun path(d: String, color: Color = ink, alpha: Float = 1f) = drawPath(shape(d), color, alpha, line)

    private fun icon(p: Painter, x: Float, y: Float, size: Float, color: Color) = translate(x - size / 2, y - size / 2) {
        with(p) { draw(Size(size, size), colorFilter = ColorFilter.tint(color)) }
    }

    private fun tick(x: Float, y: Float, alpha: Float = 1f) {
        drawCircle(accent, 11f, Offset(x, y), alpha)
        moved(x, y) { path("M-5 0l3.5 3.5l6.5 -7", onAccent, alpha) }
    }

    fun link() {
        val x = 129 + 86 * (step(0.14f, 0.48f) - 1)
        path("M125 78H215", alpha = step(0.52f, 0.6f))
        bubble(215f, 78f, 22f, "Ines", named = true)
        bubble(x, 78f, 22f, "Felix", named = true)
        finger(x + 12, 90f, during(0f, 0.62f))
    }

    fun zoom() {
        val spread = 1 - step(0.15f, 0.6f)
        scaled(1 + 0.7f * spread, W / 2, H / 2) {
            path("M136 40H184M160 40V76M112 96V86Q112 76 124 76H196Q208 76 208 86V96M202 110H250M226 110V134")
            listOf(
                Triple(128f, 40f, "Mara"),
                Triple(192f, 40f, "Elio"),
                Triple(112f, 110f, "Eva"),
                Triple(202f, 110f, "Milo"),
                Triple(250f, 110f, "Juno"),
                Triple(226f, 146f, "Pia")
            ).forEach { (x, y, name) -> bubble(x, y, 13f, name) }
        }
        val shown = during(0f, 0.62f)
        finger(136 - 52 * spread, 68 - 34 * spread, shown)
        finger(186 + 52 * spread, 102 + 34 * spread, shown)
    }

    fun tap() {
        bubble(160f, 42f, 22f, "Clara", named = true)
        tap(170f, 52f)
        rising {
            box(46f, 98f, 228f, 90f, 18f)
            text("Clara", 64f, 117f, 14f, bold = true)
            drawRoundRect(accent, Offset(62f, 131f), Size(90f, 28f), CornerRadius(14f))
            text("Profile", 107f, 145f, 12f, onAccent, centred = true)
            box(160f, 131f, 98f, 28f, edge = scheme.outline)
            text("Add relative", 209f, 145f, 12f, centred = true)
        }
    }

    fun groups() {
        listOf(Triple(112f, scheme.secondary, "Work"), Triple(216f, scheme.tertiary, "Climbing")).forEach { (x, color, _) ->
            drawCircle(color, 64f, Offset(x, 92f), alpha = 0.22f)
            drawCircle(color, 64f, Offset(x, 92f), style = Stroke(1.5f))
        }
        box(76f, 13f, 52f, 22f, 11f, edge = scheme.secondary)
        text("Work", 102f, 24f, 11.5f, bold = true, centred = true)
        box(190f, 13f, 72f, 22f, 11f, edge = scheme.tertiary)
        text("Climbing", 226f, 24f, 11.5f, bold = true, centred = true)
        val drag = 136 * step(0.34f, 0.56f)
        if (drag > 0) drawLine(ink, Offset(96f, 88f), Offset(96 + drag, 88f), 2f)
        bubble(96f, 88f, 17f, "Hana", named = true)
        bubble(232f, 88f, 17f, "Kit", scheme.tertiary, named = true)
        hold(96f, 88f, 22f)
        finger(104 + drag, 96f, during(0f, 0.62f))
    }

    fun people() {
        val picked = step(0.34f, 0.44f)
        listOf(Triple(10f, "Amir", scheme.secondary), Triple(56f, "Bea", scheme.tertiary)).forEachIndexed { i, (y, name, color) ->
            box(40f, y, 240f, 40f, 12f)
            bubble(64f, y + 20, 13f, name, color)
            text(name, 88f, y + 20, 13.5f)
            tick(258f, y + 20, if (i == 0) picked else step(0.6f, 0.68f))
        }
        hold(64f, 30f, 18f)
        finger(74f, 40f, during(0f, 0.42f))
        finger(74f, 86f, during(0.5f, 0.74f))
        rising {
            box(82f, 112f, 156f, 42f, 21f)
            listOf(tools.log, tools.group, tools.star).forEachIndexed { i, p -> icon(p, 118f + 42 * i, 133f, 21f, scheme.onSurface) }
        }
    }

    fun addDate() {
        box(38f, 14f, 244f, 58f)
        bubble(68f, 43f, 17f, "Juno")
        text("Juno", 96f, 43f, 15f, bold = true)
        icon(tools.pencil, 256f, 43f, 20f, scheme.onSurface)
        tap(262f, 51f)
        rising { row("Birthday", "17 May") }
    }

    fun dates() {
        box(38f, 6f, 244f, 88f)
        for (r in 0..2) {
            for (c in 0..6) {
                if (r != 1 || c != 3) text("${1 + r * 7 + c}", 61f + c * 33, 22f + r * 28, 12f, scheme.onSurfaceVariant, centred = true)
            }
        }
        bubble(160f, 50f, 13f, "Juno")
        tap(170f, 60f)
        rising { row("Juno turns 5", "Birthday") }
    }

    fun often() {
        text("About", 82f, 20f, 12.5f, ink, centred = true)
        text("Connections", 160f, 20f, 12.5f, ink, centred = true)
        text("Activity", 242f, 20f, 12.5f, ink, bold = true, centred = true)
        drawLine(ink, Offset(38f, 36f), Offset(282f, 36f), 1f, alpha = 0.3f)
        drawLine(ink, Offset(216f, 36f), Offset(268f, 36f), 3f, StrokeCap.Round)
        box(38f, 54f, 244f, 76f)
        text("Keep in touch", 56f, 78f, 14f, bold = true)
        val set = step(0.36f, 0.46f)
        text("Not set", 56f, 102f, 13.5f, scheme.onSurfaceVariant, alpha = 1 - set)
        text("Every month", 56f, 102f, 13.5f, alpha = set)
        tick(254f, 92f, set)
        tap(160f, 100f)
    }

    fun log() {
        box(38f, 14f, 244f, 58f)
        bubble(68f, 43f, 17f, "Rosa")
        text("Rosa", 96f, 35f, 14f, bold = true)
        text("5 weeks since you talked", 96f, 52f, 11f, scheme.onSurfaceVariant)
        icon(tools.log, 256f, 43f, 20f, scheme.onSurface)
        tap(262f, 51f)
        rising { row("Call", "Today") }
    }

    /** The outcome under a card, ticked. */
    private fun row(title: String, detail: String) {
        box(38f, 100f, 244f, 54f, edge = accent)
        text(title, 56f, 119f, 14f, bold = true)
        text(detail, 56f, 136f, 11.5f, scheme.onSurfaceVariant)
        tick(254f, 127f)
    }

    fun widgets() {
        val back = lerp(scheme.tertiary, scheme.scrim, 0.15f)
        drawRoundRect(back, Offset(96f, 4f), Size(128f, 190f), CornerRadius(20f))
        drawRoundRect(ink, Offset(96f, 4f), Size(128f, 190f), CornerRadius(20f), style = Stroke(4f))
        for (i in 0..3) drawRoundRect(scheme.onTertiary, Offset(112f + i * 26, 138f), Size(18f, 18f), CornerRadius(6f), alpha = 0.5f)
        hold(160f, 86f, 22f, scheme.onTertiary)
        finger(160f, 86f, during(0f, 0.44f), scheme.onTertiary)
        val drop = step(0.44f, 0.6f)
        if (drop == 0f) return
        scaled(0.8f + 0.2f * drop, 160f, 74f) {
            box(108f, 26f, 104f, 96f)
            text("Coming up", 118f, 42f, 11f, bold = true)
            bubble(127f, 66f, 9f, "Juno")
            text("Juno, 17 May", 141f, 66f, 10f)
            bubble(127f, 94f, 9f, "Clara")
            text("Clara, 22 May", 141f, 94f, 10f)
        }
    }

    fun phone() {
        listOf(46f to "Old phone", 204f to "New phone").forEach { (x, name) ->
            drawRoundRect(card, Offset(x, 14f), Size(70f, 118f), CornerRadius(13f))
            drawRoundRect(ink, Offset(x, 14f), Size(70f, 118f), CornerRadius(13f), style = Stroke(3f))
            text(name, x + 35, 150f, 12f, ink, centred = true)
        }
        path("M130 73H188M180 66l8 7l-8 7")
        moved(158 * (step(0.18f, 0.62f) - 1), 0f) {
            drawPath(shape(FILE), accent)
            path("M244 53v10h10", onAccent)
        }
    }

    private companion object {
        const val FILE = "M224 53h20l10 10v32h-30z"
        val shapes = mutableMapOf<String, Path>()

        fun shape(d: String) = shapes.getOrPut(d) { PathParser().parsePathString(d).toPath() }
    }
}
