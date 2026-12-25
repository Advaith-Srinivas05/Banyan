package io.github.advaithsrinivas05.banyan.widget

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.createBitmap
import androidx.core.net.toUri
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalGlanceId
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.RowScope
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import io.github.advaithsrinivas05.banyan.R
import io.github.advaithsrinivas05.banyan.domain.Upcoming
import io.github.advaithsrinivas05.banyan.domain.cellsWide
import io.github.advaithsrinivas05.banyan.domain.titleOn
import io.github.advaithsrinivas05.banyan.ui.home.whenLabel
import io.github.advaithsrinivas05.banyan.ui.theme.PaletteMode
import io.github.advaithsrinivas05.banyan.work.Reminders
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.ceil
import kotlin.math.max

/** A widget's colours: [soft] is for quiet buttons and icon circles, [panel] for a list set into the card. */
class WidgetColors(
    val card: Color,
    val edge: Color,
    val ink: Color,
    val muted: Color,
    val accent: Color,
    val fill: Color,
    val onFill: Color,
    val panel: Color,
    val line: Color,
    val soft: Color,
    val onSoft: Color,
    val avatar: Color,
    val onAvatar: Color
)

/** The usual look: one of Home's cards. */
fun PaletteMode.cardColors() = WidgetColors(
    card = scheme.surfaceContainerLow,
    edge = (contrast.cardBorder?.brush as? SolidColor)?.value ?: scheme.outlineVariant,
    ink = scheme.onSurface,
    muted = scheme.onSurfaceVariant,
    accent = scheme.tertiary,
    fill = contrast.accentFill,
    onFill = contrast.onAccentFill,
    // Short of the full raised shade, on which small text gets hard to read in the dark.
    panel = lerp(scheme.surfaceContainerLow, scheme.surfaceContainerHigh, 0.7f),
    line = scheme.outlineVariant,
    soft = scheme.secondaryContainer,
    onSoft = scheme.onSecondaryContainer,
    avatar = scheme.secondary,
    onAvatar = scheme.onSecondary
)

/** The same, on the tone Home's "due a call" tile has. */
fun PaletteMode.softColors(): WidgetColors {
    val card = scheme.secondaryContainer
    val ink = scheme.onSecondaryContainer
    val soft = if (card.luminance() < 0.5f) lerp(card, ink, 0.14f) else lerp(card, scheme.surfaceContainerLow, 0.55f)
    return WidgetColors(
        card = card,
        edge = card,
        ink = ink,
        muted = lerp(ink, card, 0.15f),
        accent = ink,
        fill = contrast.accentFill,
        onFill = contrast.onAccentFill,
        panel = card,
        line = lerp(card, ink, 0.16f),
        soft = soft,
        onSoft = ink,
        avatar = scheme.secondary,
        onAvatar = scheme.onSecondary
    )
}

internal val LocalColors = staticCompositionLocalOf<WidgetShades> { error("No widget colours") }

/** Corners a [fill] can have. Before Android 12 a widget can't round its own, so each has a drawable too. */
enum class Corners(val radius: Dp, @DrawableRes val shape: Int) {
    CARD(24.dp, R.drawable.widget_card),
    PANEL(18.dp, R.drawable.widget_panel),
    PILL(99.dp, R.drawable.widget_pill)
}

fun GlanceModifier.fill(color: Shade, corners: Corners) = if (Build.VERSION.SDK_INT >= 31) {
    background(color.provider).cornerRadius(corners.radius)
} else {
    background(ImageProvider(corners.shape), colorFilter = ColorFilter.tint(color.provider))
}

private fun GlanceModifier.cardFill(color: Shade) = if (Build.VERSION.SDK_INT >= 31) {
    background(color.provider).cornerRadius(android.R.dimen.system_app_widget_background_radius)
} else {
    fill(color, Corners.CARD)
}

/**
 * The card a widget sits on, in the look picked for it: [soft] is the tone of Home's "due a call" tile. A tap anywhere that
 * isn't something else opens [open], on [month] if there is one.
 */
@Composable
internal fun WidgetCard(soft: Boolean, open: String, month: YearMonth? = null, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val look = LocalLook.current
    val colors = remember(look, soft) { look.shades(context, soft) }
    // A see-through card can't have an edge: the card over it would tint the edge's colour into the whole card.
    val outer = if (colors.solid) GlanceModifier.cardFill(colors.edge).padding(1.dp) else GlanceModifier
    CompositionLocalProvider(LocalColors provides colors) {
        Box(GlanceModifier.fillMaxSize().appWidgetBackground().then(outer)) {
            Box(GlanceModifier.cardFill(colors.card).fillMaxSize().clickable(openApp(open, month = month)), Alignment.Center, content)
            if (Build.VERSION.SDK_INT < 31 && cellsWide(LocalSize.current.width.value) >= 2) Gear()
        }
    }
}

/** Opens this widget's settings. Only before Android 12, whose launchers have no way to ask for them. */
@Composable
private fun Gear() {
    val context = LocalContext.current
    val id = LocalGlanceId.current
    val widgetId = remember(id) { runCatching { GlanceAppWidgetManager(context).getAppWidgetId(id) }.getOrNull() }
    val tap = widgetId?.let { GlanceModifier.clickable(actionStartActivity(WidgetSettingsActivity.intent(context, it))) } ?: GlanceModifier
    Box(GlanceModifier.fillMaxSize(), Alignment.TopEnd) {
        Box(tap.size(40.dp).padding(6.dp), Alignment.Center) {
            IconCircle(R.drawable.ic_widget_settings, 28.dp, LocalColors.current.soft, LocalColors.current.onSoft, 16.dp)
        }
    }
}

@Composable
internal fun openApp(what: String, person: String? = null, month: YearMonth? = null, date: String? = null) =
    LocalContext.current.let { context ->
        actionStartActivity(
            Reminders.intent(context).putExtra(Reminders.OPEN, what).putExtra(Reminders.PERSON, person)
                .putExtra(Reminders.MONTH, month?.toString()).putExtra(Reminders.DATE, date)
        )
    }

/** Opens the Upcoming page with [u] selected on a tap. With none, or its names hidden, the tap is left to whatever is behind. */
@Composable
internal fun GlanceModifier.opens(u: Upcoming?) = if (u == null || u.personIds.isEmpty()) {
    this
} else {
    clickable(openApp(Reminders.OPEN_UPCOMING, month = YearMonth.from(u.date), date = u.key))
}

/** Opens [id]'s profile on a tap. */
@Composable
internal fun GlanceModifier.opensPerson(id: String) = clickable(openApp(Reminders.OPEN_PERSON, id))

/** The phone's text size, 1 being the usual. */
@Composable
internal fun textScale() = LocalContext.current.resources.configuration.fontScale

/** [size] for a label with nowhere to grow: it follows the phone's text size only a little way. */
@Composable
internal fun snug(size: Double) = size * minOf(1f, SNUG / textScale())

/** How far [snug] text grows. */
internal const val SNUG = 1.2f

/** One line of text that ends in "…" when it doesn't fit. */
@Composable
internal fun Line(
    text: String,
    size: Double,
    color: Shade,
    modifier: GlanceModifier = GlanceModifier,
    bold: Boolean = false,
    center: Boolean = false
) = Text(
    text,
    modifier,
    TextStyle(
        color.provider,
        size.sp,
        if (bold) FontWeight.Medium else FontWeight.Normal,
        textAlign = if (center) TextAlign.Center else TextAlign.Start
    ),
    maxLines = 1
)

/** An icon on a circle. */
@Composable
internal fun IconCircle(
    @DrawableRes icon: Int,
    size: Dp,
    fill: Shade,
    tint: Shade,
    iconSize: Dp = size / 2,
    modifier: GlanceModifier = GlanceModifier
) = Box(modifier.size(size).fill(fill, Corners.PILL), Alignment.Center) { Icon(icon, null, iconSize, tint) }

@Composable
internal fun Icon(@DrawableRes icon: Int, label: String?, size: Dp, tint: Shade, modifier: GlanceModifier = GlanceModifier) =
    Image(ImageProvider(icon), label, modifier.size(size), colorFilter = ColorFilter.tint(tint.provider))

/** A round button saying [label] to screen readers. */
@Composable
internal fun RoundButton(@DrawableRes icon: Int, label: String, modifier: GlanceModifier, fill: Shade, tint: Shade, size: Dp = 44.dp) =
    Box(modifier.size(size).fill(fill, Corners.PILL), Alignment.Center) { Icon(icon, label, 20.dp, tint) }

/** Opens the dialer with [name]'s [number] in it. */
@Composable
internal fun CallButton(name: String, number: String, fill: Shade, tint: Shade, size: Dp = 44.dp) = RoundButton(
    R.drawable.ic_widget_call,
    "Call $name",
    GlanceModifier.clickable(actionStartActivity(Intent(Intent.ACTION_DIAL, "tel:$number".toUri()))),
    fill,
    tint,
    size
)

/** A person's face, or a plain figure when [face] is hidden. */
@Composable
internal fun FaceImage(face: Face?, size: Dp) = FacesImage(listOfNotNull(face), size)

/** Up to two overlapping faces, or a plain figure when there are none to show. A ring of [behind], or a gap without it, sets them apart. */
@Composable
internal fun FacesImage(faces: List<Face>, size: Dp, behind: Shade? = null, most: Int = 2) {
    val c = LocalColors.current
    if (faces.isEmpty()) return IconCircle(R.drawable.ic_widget_person, size, c.soft, c.onSoft)
    val context = LocalContext.current
    val shown = faces.take(most)
    val picture = remember(shown, size, c, behind) { drawFaces(context, shown, size.value, behind?.now(context), c.now(context)) }
    Image(ImageProvider(picture), null, GlanceModifier.height(size).width(size * stackWidth(shown.size)))
}

private const val OVERLAP = 0.2f

internal fun stackWidth(faces: Int) = 1 + (faces - 1) * (1 - OVERLAP)

private fun drawFaces(context: Context, faces: List<Face>, size: Float, behind: Color?, c: WidgetColors): Bitmap {
    val density = context.resources.displayMetrics.density
    val px = size * density
    val out = createBitmap(ceil(px * stackWidth(faces.size)).toInt(), ceil(px).toInt())
    Canvas(out).drawStack(faces, 0f, 0f, px, 2 * density, behind, c)
    return out
}

/**
 * [faces] side by side, each [px] across and overlapping the one before with a [ring] of [behind] between them. With no
 * [behind] the ring is cut out, so whatever is under the picture shows through.
 */
internal fun Canvas.drawStack(faces: List<Face>, left: Float, top: Float, px: Float, ring: Float, behind: Color?, c: WidgetColors) =
    faces.forEachIndexed { i, face ->
        val x = left + i * px * (1 - OVERLAP)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            if (behind == null) xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR) else color = behind.toArgb()
        }
        if (i > 0) drawCircle(x + px / 2, top + px / 2, px / 2 + ring, paint)
        drawFace(face, x, top, px, c)
    }

/** [face] as a circle [px] across. */
private fun Canvas.drawFace(face: Face, left: Float, top: Float, px: Float, c: WidgetColors) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    val r = px / 2
    if (face.photo != null) {
        paint.shader = BitmapShader(face.photo, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
            val scale = px / max(1, face.photo.width)
            setLocalMatrix(
                Matrix().apply {
                    setScale(scale, scale)
                    postTranslate(left, top)
                }
            )
        }
        drawCircle(left + r, top + r, r, paint)
        return
    }
    paint.color = c.avatar.toArgb()
    drawCircle(left + r, top + r, r, paint)
    drawCentred(face.initials, left + r, top + r, px * 0.38f, c.onAvatar)
}

internal fun Canvas.drawCentred(text: String, x: Float, y: Float, size: Float, color: Color) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color.toArgb()
        textSize = size
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, 600, false)
    }
    drawText(text, x, y - (paint.ascent() + paint.descent()) / 2, paint)
}

/** "Today", "Tue" or "Tuesday" within a week, else "27 Dec". */
internal fun shortDay(date: LocalDate, today: LocalDate, full: Boolean = false): String = when (ChronoUnit.DAYS.between(today, date)) {
    0L -> "Today"
    in 1L..6L -> date.format(DateTimeFormatter.ofPattern(if (full) "EEEE" else "EEE"))
    else -> date.format(DateTimeFormatter.ofPattern("d MMM"))
}

/** "On Tuesday", "In 12 days". */
internal fun whenStart(date: LocalDate, today: LocalDate) = whenLabel(date, today).replaceFirstChar { it.uppercase() }

/** The month over the day, as a date's own column. */
@Composable
internal fun DateNumber(date: LocalDate, width: Dp) =
    Column(GlanceModifier.width(width), horizontalAlignment = Alignment.CenterHorizontally) {
        val c = LocalColors.current
        Line(date.format(DateTimeFormatter.ofPattern("MMM")), snug(12.0), c.muted, center = true)
        Line(date.dayOfMonth.toString(), 17.0, c.ink, bold = true, center = true)
    }

/** The whole of a date: its day, whose and what it is, how far off, and [end] on the right. */
@Composable
internal fun DateRow(u: Upcoming, today: LocalDate, height: Dp, end: @Composable () -> Unit = {}) {
    val c = LocalColors.current
    Row(GlanceModifier.height(height).fillMaxWidth().opens(u), verticalAlignment = Alignment.CenterVertically) {
        DateNumber(u.date, (24 + 14 * textScale()).dp)
        Spacer(GlanceModifier.width(10.dp))
        TwoLines(u.titleOn(today), if (u.names.isEmpty()) whenStart(u.date, today) else "${u.kind}, ${whenLabel(u.date, today)}")
        end()
    }
}

/** A name over a detail, taking whatever width is left. [on] makes both stand out in that colour. */
@Composable
internal fun RowScope.TwoLines(top: String, under: String, size: Double = 15.0, smaller: Double = 12.5, on: Shade? = null) {
    val c = LocalColors.current
    Column(GlanceModifier.defaultWeight()) {
        Line(top, size, on ?: c.ink, bold = true)
        Line(under, smaller, on ?: c.muted, bold = on != null)
    }
}

/** An icon with a line or two under it, for a widget with nothing to list. Only the icon fits in a single cell. */
@Composable
internal fun Note(@DrawableRes icon: Int, title: String, detail: String, wide: Int, tall: Int) {
    val c = LocalColors.current
    if (tall == 1 && wide > 1) {
        Row(GlanceModifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconCircle(icon, 40.dp, c.soft, c.onSoft)
            Spacer(GlanceModifier.width(10.dp))
            if (wide > 2) return@Row TwoLines(title, detail)
            Text(title, GlanceModifier.defaultWeight(), TextStyle(c.ink.provider, 14.sp, FontWeight.Medium), maxLines = 2)
        }
        return
    }
    Column(
        GlanceModifier.fillMaxSize().padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconCircle(icon, 44.dp, c.soft, c.onSoft)
        if (wide == 1) return@Column
        Spacer(GlanceModifier.height(10.dp))
        val style = TextStyle(c.ink.provider, 16.sp, FontWeight.Medium, textAlign = TextAlign.Center)
        Text(title, style = style, maxLines = 2)
        Text(detail, style = TextStyle(c.muted.provider, 13.sp, textAlign = TextAlign.Center), maxLines = 3)
    }
}
