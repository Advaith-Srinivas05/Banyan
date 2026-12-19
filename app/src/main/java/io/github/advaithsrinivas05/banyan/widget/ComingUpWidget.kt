package io.github.advaithsrinivas05.banyan.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import io.github.advaithsrinivas05.banyan.R
import io.github.advaithsrinivas05.banyan.domain.Upcoming
import io.github.advaithsrinivas05.banyan.domain.cellsTall
import io.github.advaithsrinivas05.banyan.domain.cellsWide
import io.github.advaithsrinivas05.banyan.domain.daysAway
import io.github.advaithsrinivas05.banyan.domain.rowHeight
import io.github.advaithsrinivas05.banyan.domain.rowsIn
import io.github.advaithsrinivas05.banyan.domain.shortName
import io.github.advaithsrinivas05.banyan.ui.home.whenLabel
import io.github.advaithsrinivas05.banyan.work.Reminders
import java.time.YearMonth
import java.time.format.DateTimeFormatter

class ComingUpReceiver : WidgetReceiver(ComingUpWidget)

/** The next dates: one face in a single cell, up to a scrolling list by month. */
object ComingUpWidget : BanyanWidget() {
    @Composable
    override fun Content(d: WidgetData) = ComingUp(d)
}

/** Android lists only so many pictures per widget; the rest of the year is a tap away. */
internal const val LISTED = 30

/** The most children a Glance row or column can have. */
internal const val MOST = 10

@Composable
internal fun ComingUp(d: WidgetData) = WidgetCard(d.look.cardColors(), Reminders.OPEN_UPCOMING) {
    val size = LocalSize.current
    val wide = cellsWide(size.width.value)
    val tall = cellsTall(size.height.value)
    val scale = textScale()
    when {
        d.coming.isEmpty() ->
            Note(R.drawable.ic_widget_calendar, "Add the dates that matter", "Birthdays and anniversaries show here.", wide, tall)
        wide == 1 && tall == 1 -> OneFace(d, size.height)
        wide == 1 -> FaceColumn(d, rowsIn(size.height.value - 10, 44 + 17 * minOf(scale, SNUG)))
        tall == 1 && wide == 2 -> OneDate(d)
        tall == 1 -> FaceRow(d, (size.width.value / 64).toInt().coerceIn(3, MOST), size.height.value)
        wide == 2 -> Names(d, size.height.value, scale)
        tall < 4 -> Dates(d, wide, size.height.value, scale)
        else -> Months(d, wide, scale)
    }
}

private fun WidgetData.face(u: Upcoming) = faces(u).firstOrNull()

@Composable
private fun OneFace(d: WidgetData, height: Dp) {
    val u = d.coming.first()
    Column(
        GlanceModifier.fillMaxSize().opens(u.personIds.firstOrNull()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FaceImage(d.face(u), minOf(44.dp, height - 30.dp))
        Spacer(GlanceModifier.height(3.dp))
        Line(daysAway(u.date, d.today), snug(12.0), LocalColors.current.ink, bold = true, center = true)
    }
}

@Composable
private fun FaceColumn(d: WidgetData, rows: Int) = Column(GlanceModifier.fillMaxSize().padding(vertical = 4.dp)) {
    d.coming.take(minOf(rows, MOST)).forEach { u ->
        Column(
            GlanceModifier.defaultWeight().fillMaxWidth().opens(u.personIds.firstOrNull()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            FaceImage(d.face(u), 40.dp)
            Line(shortDay(u.date, d.today), snug(12.0), LocalColors.current.ink, bold = true, center = true)
        }
    }
}

@Composable
private fun OneDate(d: WidgetData) {
    val u = d.coming.first()
    val away = whenLabel(u.date, d.today)
    Row(
        GlanceModifier.fillMaxSize().padding(horizontal = 12.dp).opens(u.personIds.firstOrNull()),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FaceImage(d.face(u), 44.dp)
        Spacer(GlanceModifier.width(10.dp))
        TwoLines(u.shortName, u.years?.let { "$it $away" } ?: whenStart(u.date, d.today), 16.0)
    }
}

@Composable
private fun FaceRow(d: WidgetData, count: Int, height: Float) = Row(
    GlanceModifier.fillMaxSize().padding(horizontal = 6.dp),
    verticalAlignment = Alignment.CenterVertically
) {
    val c = LocalColors.current
    d.coming.take(count).forEach { u ->
        Column(
            GlanceModifier.defaultWeight().fillMaxHeight().opens(u.personIds.firstOrNull()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            FaceImage(d.face(u), minOf(34f, height - 20).dp)
            // A row on its side is short, with room for the day only.
            if (height >= 76) Line(u.shortName, snug(12.5), c.ink, bold = true, center = true)
            Line(shortDay(u.date, d.today), snug(11.5), c.muted, center = true)
        }
    }
}

@Composable
private fun Names(d: WidgetData, height: Float, scale: Float) =
    Column(GlanceModifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 9.dp)) {
        val c = LocalColors.current
        val header = 20 * scale + 4
        val row = rowHeight(43f, scale)
        Box(GlanceModifier.height(header.dp), Alignment.CenterStart) { Line("Coming up", 14.0, c.accent, bold = true) }
        Column {
            d.coming.take(minOf(rowsIn(height - 20 - header, row), MOST)).forEach { u ->
                Row(
                    GlanceModifier.height(row.dp).fillMaxWidth().opens(u.personIds.firstOrNull()),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FaceImage(d.face(u), 32.dp)
                    Spacer(GlanceModifier.width(10.dp))
                    TwoLines(u.shortName, shortDay(u.date, d.today, full = true), 13.5, 12.0)
                }
            }
        }
    }

@Composable
private fun Dates(d: WidgetData, wide: Int, height: Float, scale: Float) {
    val onDay = d.coming.first().date == d.today
    val row = rowHeight(if (onDay) 49f else 54f, scale)
    var room = height - if (onDay) 14 else 2
    // Today's dates stand out and take more room, so rows are counted one at a time.
    val shown = d.coming.take(MOST).takeWhile { u ->
        room -= if (u.date == d.today) todayHeight(scale) + 3 else row
        room >= 0
    }.ifEmpty { d.coming.take(1) }
    Column(
        GlanceModifier.fillMaxSize().padding(horizontal = if (onDay) 7.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        shown.forEachIndexed { i, u ->
            Column {
                when {
                    u.date == d.today -> {
                        Today(d, u, scale)
                        Spacer(GlanceModifier.height(3.dp))
                    }
                    onDay -> Box(GlanceModifier.padding(horizontal = 5.dp)) { Listed(d, u, wide, row.dp) }
                    else -> {
                        if (i > 0) Spacer(GlanceModifier.height(1.dp).fillMaxWidth().background(LocalColors.current.line))
                        Listed(d, u, wide, row.dp - 1.dp)
                    }
                }
            }
        }
    }
}

private fun todayHeight(scale: Float) = rowHeight(62f, scale)

/** A date that has come, with Call when it's about one person. */
@Composable
private fun Today(d: WidgetData, u: Upcoming, scale: Float) {
    val c = LocalColors.current
    Row(
        GlanceModifier.height(todayHeight(scale).dp).fillMaxWidth().fill(c.fill, Corners.PANEL).padding(horizontal = 10.dp)
            .opens(u.personIds.firstOrNull()),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FacesImage(d.faces(u), 44.dp, behind = c.fill)
        Spacer(GlanceModifier.width(12.dp))
        TwoLines("Today", u.title, 12.0, 15.5, c.onFill)
        val id = u.personIds.singleOrNull()
        d.numbers[id]?.let {
            Spacer(GlanceModifier.width(8.dp))
            CallButton(u.shortName, it, c.onFill, c.fill)
        }
    }
}

@Composable
private fun Listed(d: WidgetData, u: Upcoming, wide: Int, height: Dp) = DateRow(u, d.today, height) {
    // Large text needs the room more than a face does.
    if (wide == 3 && textScale() > 1.4f) return@DateRow
    Spacer(GlanceModifier.width(8.dp))
    FacesImage(d.faces(u), 34.dp, most = if (wide == 3) 1 else 2)
}

@Composable
private fun Months(d: WidgetData, wide: Int, scale: Float) =
    Column(GlanceModifier.fillMaxSize().padding(start = 12.dp, end = 12.dp, top = 8.dp)) {
        val c = LocalColors.current
        Row(GlanceModifier.fillMaxWidth().height(44.dp).padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Line("Coming up", 16.0, c.ink, GlanceModifier.defaultWeight(), bold = true)
            RoundButton(
                R.drawable.ic_widget_add,
                "Add a date",
                GlanceModifier.clickable(openApp(Reminders.OPEN_PICK_DATE)),
                c.soft,
                c.onSoft,
                40.dp
            )
        }
        val row = rowHeight(50f, scale).dp
        LazyColumn(GlanceModifier.fillMaxWidth().defaultWeight()) {
            d.coming.take(LISTED).groupBy { YearMonth.from(it.date) }.forEach { (month, dates) ->
                item {
                    Box(GlanceModifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 3.dp)) {
                        Line(month.format(DateTimeFormatter.ofPattern("LLLL")), 13.0, c.accent, bold = true)
                    }
                }
                items(dates) { u ->
                    if (u.date == d.today) Today(d, u, scale) else Listed(d, u, wide, row)
                }
            }
        }
    }
