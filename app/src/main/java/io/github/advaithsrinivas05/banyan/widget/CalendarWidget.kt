package io.github.advaithsrinivas05.banyan.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.createBitmap
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.RowScope
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import io.github.advaithsrinivas05.banyan.R
import io.github.advaithsrinivas05.banyan.domain.Upcoming
import io.github.advaithsrinivas05.banyan.domain.WEEKS
import io.github.advaithsrinivas05.banyan.domain.cellsTall
import io.github.advaithsrinivas05.banyan.domain.cellsWide
import io.github.advaithsrinivas05.banyan.domain.monthWeeks
import io.github.advaithsrinivas05.banyan.domain.occasion
import io.github.advaithsrinivas05.banyan.domain.rowHeight
import io.github.advaithsrinivas05.banyan.domain.rowsIn
import io.github.advaithsrinivas05.banyan.domain.shownMonth
import io.github.advaithsrinivas05.banyan.work.Reminders
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle.NARROW_STANDALONE
import java.time.format.TextStyle.SHORT_STANDALONE
import java.time.temporal.WeekFields
import java.util.Locale

class CalendarReceiver : WidgetReceiver(CalendarWidget)

/** The month with everyone's dates in it: a row of the days ahead, up to a month with faces and the next dates. */
object CalendarWidget : BanyanWidget() {
    /** The month last picked with the arrows, and the day it was picked. */
    private val PICKED = stringPreferencesKey("month")
    private val PICKED_ON = longPreferencesKey("picked_on")

    @Composable
    override fun Content(d: WidgetData) {
        val state = currentState<Preferences>()
        Calendar(d, shownMonth(state[PICKED], state[PICKED_ON], d.today))
    }

    suspend fun show(context: Context, id: GlanceId, month: String) {
        updateAppWidgetState(context, id) {
            it[PICKED] = month
            it[PICKED_ON] = LocalDate.now().toEpochDay()
        }
        update(context, id)
    }
}

/** An arrow was tapped. */
class ChangeMonth : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        parameters[TO]?.let { CalendarWidget.show(context, glanceId, it) }
    }

    companion object {
        val TO = ActionParameters.Key<String>("month")
    }
}

/** How a month is drawn, in dp: its day circles, text, the height of a week, and whether days show faces or just a dot. */
private class MonthLook(val circle: Float, val text: Double, val week: Float, val dot: Float, val faces: Boolean = false)

/** [picked] is the month to show; a single row has no month, only the days ahead. */
@Composable
internal fun Calendar(d: WidgetData, picked: YearMonth, firstDay: DayOfWeek = WeekFields.of(Locale.getDefault()).firstDayOfWeek) {
    val width = LocalSize.current.width.value
    val height = LocalSize.current.height.value
    val wide = cellsWide(width).coerceAtLeast(2)
    val tall = cellsTall(height)
    WidgetCard(false, Reminders.OPEN_UPCOMING, picked.takeIf { tall > 1 && it != YearMonth.from(d.today) }) {
        val small = MonthLook(19f, 11.0, 25f, 4f)
        when {
            tall == 1 -> DaysAhead(d, 2 * wide - 1, height)
            wide == 2 -> Narrow(d, picked, small, width, height, firstDay)
            wide == 3 && tall == 2 -> SmallMonth(d, picked, MonthLook(21f, 12.0, 25f, 4f), width - 28, height - 18, firstDay, 14)
            tall == 4 -> Beneath(d, picked, wide, width, height, firstDay)
            wide == 4 -> Beside(d, picked, if (tall == 2) small else MonthLook(23f, 12.0, 42f, 5f), height, firstDay)
            else -> Column(GlanceModifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp)) {
                MonthHeader(picked, HEADER, 16.0)
                Month(d, picked, MonthLook(26f, 13.5, 40f, 5f), width - 28, height - 18 - HEADER, firstDay)
            }
        }
    }
}

/** [count] days from today, with a face on each that has a date. */
@Composable
private fun DaysAhead(d: WidgetData, count: Int, height: Float) = Row(
    GlanceModifier.fillMaxSize().padding(horizontal = 8.dp),
    verticalAlignment = Alignment.CenterVertically
) {
    val c = LocalColors.current
    val size = minOf(36f, height - if (d.locked) 33 else 28).dp
    repeat(count) { i ->
        val day = d.today.plusDays(i.toLong())
        val dates = d.coming.filter { it.date == day }
        Column(
            GlanceModifier.defaultWeight().fillMaxHeight().opens(dates.firstOrNull()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Line(day.format(DateTimeFormatter.ofPattern("EEE")), snug(12.0), if (i == 0) c.ink else c.muted, bold = true, center = true)
            Spacer(GlanceModifier.height(2.dp))
            if (dates.isNotEmpty() && !d.locked) {
                FaceImage(d.faces(dates.first()).firstOrNull(), size)
            } else {
                Box(GlanceModifier.size(size).let { if (i == 0) it.fill(c.fill, Corners.PILL) else it }, Alignment.Center) {
                    Line(day.dayOfMonth.toString(), snug(16.0), if (i == 0) c.onFill else c.ink, bold = i == 0, center = true)
                }
                if (d.locked) Dot(5f, dates.isNotEmpty())
            }
        }
    }
}

/** [month] under its name and arrows, [side] dp from the edges. */
@Composable
private fun SmallMonth(d: WidgetData, month: YearMonth, look: MonthLook, width: Float, height: Float, firstDay: DayOfWeek, side: Int = 8) =
    Column(GlanceModifier.fillMaxWidth().padding(horizontal = side.dp)) {
        // The arrows give up some of their height when the weeks need it.
        val header = (height / 5.5f).coerceIn(22f, SMALL_HEADER)
        MonthHeader(month, header, 13.0, short = width < 170)
        Month(d, month, look, width, height - header, firstDay)
    }

private const val SMALL_HEADER = 30f

/** Two cells wide: the month, and under it as many dates as fit, at least one once it's three tall. */
@Composable
private fun Narrow(d: WidgetData, month: YearMonth, look: MonthLook, width: Float, height: Float, firstDay: DayOfWeek) {
    val row = rowHeight(44f, textScale())
    val room = height - 22 - SMALL_HEADER - heightOf(look)
    val rows = (room / row).toInt().coerceIn(if (cellsTall(height) > 2) 1 else 0, MOST)
    Column(GlanceModifier.fillMaxSize().padding(vertical = 8.dp)) {
        SmallMonth(d, month, look, width - 16, height - 22 - rows * row, firstDay)
        if (rows > 0) {
            Column(GlanceModifier.fillMaxWidth().padding(horizontal = 10.dp)) {
                Spacer(GlanceModifier.height(1.dp).fillMaxWidth().background(LocalColors.current.line.provider))
                Spacer(GlanceModifier.height(3.dp))
                SideDates(d, month, rows, row)
            }
        }
    }
}

/** The month on the left and the next dates in a panel on the right. */
@Composable
private fun Beside(d: WidgetData, month: YearMonth, look: MonthLook, height: Float, firstDay: DayOfWeek) {
    val row = rowHeight(49f, textScale())
    Row(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        Box(GlanceModifier.width(176.dp)) { SmallMonth(d, month, look, 160f, height - 18, firstDay) }
        Box(GlanceModifier.defaultWeight().fillMaxHeight().padding(end = 8.dp, top = 8.dp, bottom = 8.dp)) {
            Column(
                GlanceModifier.fillMaxSize().fill(LocalColors.current.panel, Corners.PANEL).padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) { SideDates(d, month, rowsIn(height - 18, row).coerceAtMost(MOST), row) }
        }
    }
}

/** The next dates, or [month]'s own once it isn't this one. */
private fun WidgetData.listed(month: YearMonth) = if (month == YearMonth.from(today)) coming else inMonth(month)

/** What to say when [month] has nothing [listed]. */
private fun WidgetData.none(month: YearMonth) =
    if (month == YearMonth.from(today)) NONE else "No dates in " + month.format(DateTimeFormatter.ofPattern("LLLL"))

/** What's [listed] for [month] in little width: the day, whose it is and what. */
@Composable
private fun SideDates(d: WidgetData, month: YearMonth, rows: Int, height: Float) = Column(GlanceModifier.fillMaxWidth()) {
    val dates = d.listed(month)
    if (dates.isEmpty()) NoDates(d.none(month))
    dates.take(rows).forEach { u ->
        Row(
            GlanceModifier.height(height.dp).fillMaxWidth().opens(u),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DateNumber(u.date, (16 + 12 * textScale()).dp)
            Spacer(GlanceModifier.width(8.dp))
            if (u.names.isEmpty()) {
                TwoLines(u.kind, whenStart(u.date, d.today), 14.0, 12.0)
            } else {
                TwoLines(u.names.joinToString(" and "), u.occasion(d.today), 14.0, 12.0)
            }
        }
    }
}

/** The month with faces on its days, and under it the next dates, or the month's own once it isn't this one. */
@Composable
private fun Beneath(d: WidgetData, month: YearMonth, wide: Int, width: Float, height: Float, firstDay: DayOfWeek) {
    val look = if (wide == 3) MonthLook(25f, 13.0, 39f, 5f, true) else MonthLook(28f, 14.0, 39f, 5f, true)
    val side = if (wide == 3) 8 else 14
    val row = rowHeight(46f, textScale())
    val room = height - HEADER - 26
    val rows = ((room - heightOf(look)) / row).toInt().coerceIn(1, MOST)
    val dates = d.listed(month).take(rows)
    Column(GlanceModifier.fillMaxSize()) {
        Column(GlanceModifier.defaultWeight().fillMaxWidth().padding(start = side.dp, end = side.dp, top = 8.dp)) {
            MonthHeader(month, HEADER, 16.0)
            Month(d, month, look, width - 2 * side, room - rows * row, firstDay)
        }
        Box(GlanceModifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, bottom = 8.dp)) {
            Column(
                GlanceModifier.fillMaxWidth().fill(LocalColors.current.panel, Corners.PANEL)
                    .padding(start = 6.dp, end = 10.dp, top = 2.dp, bottom = 2.dp)
            ) {
                dates.forEach { DateRow(it, d.today, row.dp) }
                if (dates.isEmpty()) {
                    Box(GlanceModifier.fillMaxWidth().height(row.dp), Alignment.Center) {
                        NoDates(d.none(month))
                    }
                }
            }
        }
    }
}

private const val NONE = "Add the dates that matter"

@Composable
private fun NoDates(text: String) = Text(
    text,
    GlanceModifier.fillMaxWidth(),
    TextStyle(LocalColors.current.muted.provider, 13.sp, textAlign = TextAlign.Center),
    maxLines = 3
)

private const val HEADER = 40f

/** The month's name with an arrow either way, [height] dp tall. [short] is "Dec 2026". */
@Composable
private fun MonthHeader(month: YearMonth, height: Float, text: Double, short: Boolean = false) =
    Row(GlanceModifier.fillMaxWidth().height(height.dp), verticalAlignment = Alignment.CenterVertically) {
        val ink = LocalColors.current.ink
        val name = month.format(DateTimeFormatter.ofPattern(if (short) "LLL yyyy" else "LLLL yyyy"))
        Line(name, snug(text), ink, GlanceModifier.defaultWeight().padding(start = if (short) 4.dp else 6.dp), bold = true)
        Arrow(R.drawable.ic_widget_left, month.minusMonths(1), height)
        Arrow(R.drawable.ic_widget_right, month.plusMonths(1), height)
    }

@Composable
private fun Arrow(icon: Int, to: YearMonth, height: Float) {
    val change = actionRunCallback<ChangeMonth>(actionParametersOf(ChangeMonth.TO to to.toString()))
    Box(GlanceModifier.width(maxOf(height, 28f).dp).height(height.dp).clickable(change), Alignment.Center) {
        Icon(icon, to.format(DateTimeFormatter.ofPattern("LLLL")), 20.dp, LocalColors.current.ink)
    }
}

@Composable
private fun dayNameHeight() = 16 * minOf(textScale(), SNUG)

/** How tall a month likes to be, from its day names down. */
@Composable
private fun heightOf(look: MonthLook) = dayNameHeight() + WEEKS * look.week

/** The days of [month] in [width] by [height] dp. Its weeks move closer together when they would not all fit. */
@Composable
private fun Month(d: WidgetData, month: YearMonth, look: MonthLook, width: Float, height: Float, firstDay: DayOfWeek) {
    val weeks = monthWeeks(month, firstDay)
    val row = ((height - dayNameHeight()) / weeks.size).coerceIn(12f, look.week * 1.15f)
    val marks = listOf(month.minusMonths(1), month, month.plusMonths(1)).flatMap(d::inMonth).groupBy { it.date }
    val names = if (width / 7 >= 28 * minOf(textScale(), SNUG)) SHORT_STANDALONE else NARROW_STANDALONE
    val locale = LocalContext.current.resources.configuration.locales[0]
    Column(GlanceModifier.fillMaxWidth()) {
        Row(GlanceModifier.fillMaxWidth().height(dayNameHeight().dp), verticalAlignment = Alignment.CenterVertically) {
            weeks.first().forEach {
                Box(GlanceModifier.defaultWeight(), Alignment.Center) {
                    val name = it.dayOfWeek.getDisplayName(names, locale)
                    Line(name, snug((look.text - 1).coerceIn(10.0, 12.0)), LocalColors.current.ink, bold = true, center = true)
                }
            }
        }
        weeks.forEach { week ->
            Row(GlanceModifier.fillMaxWidth().height(row.dp), verticalAlignment = Alignment.CenterVertically) {
                week.forEach { day -> Day(d, day, YearMonth.from(day) == month, marks[day].orEmpty(), look, width / 7, row) }
            }
        }
    }
}

@Composable
private fun RowScope.Day(
    d: WidgetData,
    day: LocalDate,
    inMonth: Boolean,
    dates: List<Upcoming>,
    look: MonthLook,
    width: Float,
    height: Float
) {
    val c = LocalColors.current
    val today = day == d.today
    val cell = GlanceModifier.defaultWeight().fillMaxHeight()
    val faces = if (look.faces && inMonth) dates.flatMap { d.faces(it) } else emptyList()
    if (faces.isNotEmpty()) {
        val context = LocalContext.current
        val scale = minOf(textScale(), SNUG)
        val picture =
            remember(faces, day, today, width, height, c) {
                drawDay(context, faces, day, today, width, height, look.circle, scale, c.now(context))
            }
        val label = day.format(DateTimeFormatter.ofPattern("d MMMM")) + ", " + faces.joinToString { it.name }
        Box(cell.opens(dates.first()), Alignment.Center) {
            Image(ImageProvider(picture), label, GlanceModifier.width(width.dp).height(height.dp))
        }
        return
    }
    val tap = if (inMonth) cell.opens(dates.firstOrNull()) else cell
    Column(tap, verticalAlignment = Alignment.CenterVertically, horizontalAlignment = Alignment.CenterHorizontally) {
        val circle = GlanceModifier.size(minOf(look.circle, height - look.dot).dp)
        val now = today && inMonth
        Box(if (now) circle.fill(c.fill, Corners.PILL) else circle, Alignment.Center) {
            val color = when {
                now -> c.onFill
                !inMonth -> c.muted.faded
                day < d.today -> c.muted
                else -> c.ink
            }
            Line(day.dayOfMonth.toString(), snug(look.text), color, bold = inMonth && (today || dates.isNotEmpty()), center = true)
        }
        Dot(look.dot, dates.isNotEmpty(), LocalColors.current.run { if (inMonth) accent else muted.faded })
    }
}

/** Marks a day with a date. The others keep its room, so the numbers line up. */
@Composable
private fun Dot(size: Float, on: Boolean, color: Shade = LocalColors.current.accent) =
    Box(GlanceModifier.size(size.dp).let { if (on) it.fill(color, Corners.PILL) else it }) {}

/** A day's faces with its number on a badge, filling a cell [w] by [h] dp. Today has a ring round it. */
private fun drawDay(
    context: Context,
    faces: List<Face>,
    day: LocalDate,
    today: Boolean,
    w: Float,
    h: Float,
    circle: Float,
    scale: Float,
    c: WidgetColors
): Bitmap {
    val density = context.resources.displayMetrics.density
    val out = createBitmap((w * density).toInt(), (h * density).toInt())
    val canvas = Canvas(out)
    canvas.scale(density, density)
    // In a narrow cell a larger badge would hide the face.
    val grown = if (w < 40) 1f else scale
    val shown = faces.take(if (w < 40) 1 else 2)
    val size = minOf(if (shown.size == 1) circle + 6 else circle - 6, h - 6, w - 6)
    val across = size * stackWidth(shown.size)
    val left = (w - across) / 2
    val top = (h - size) / 2 - 1
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c.fill.toArgb() }
    if (today) canvas.drawRoundRect(left - 2, top - 2, left + across + 2, top + size + 2, size, size, paint)
    canvas.drawStack(shown, left, top, size, 1.5f, if (today) c.fill else null, c)
    val badge = 17 * grown
    val right = minOf(w, left + across + 7)
    val bottom = minOf(h, top + size + if (shown.size == 1) 4 else 9)
    canvas.drawRoundRect(right - badge - 1, bottom - badge, right, bottom, badge, badge, paint)
    canvas.drawCentred(day.dayOfMonth.toString(), right - badge / 2 - 0.5f, bottom - badge / 2, 11 * grown, c.onFill)
    return out
}
