package io.github.advaithsrinivas05.banyan.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.itemsIndexed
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
import androidx.glance.layout.width
import io.github.advaithsrinivas05.banyan.R
import io.github.advaithsrinivas05.banyan.data.db.Interaction
import io.github.advaithsrinivas05.banyan.data.db.InteractionType
import io.github.advaithsrinivas05.banyan.data.repo.KeepInTouch
import io.github.advaithsrinivas05.banyan.data.repo.KeepInTouchRepository
import io.github.advaithsrinivas05.banyan.domain.Due
import io.github.advaithsrinivas05.banyan.domain.cellsTall
import io.github.advaithsrinivas05.banyan.domain.cellsWide
import io.github.advaithsrinivas05.banyan.domain.rowHeight
import io.github.advaithsrinivas05.banyan.domain.rowsIn
import io.github.advaithsrinivas05.banyan.domain.since
import io.github.advaithsrinivas05.banyan.ui.home.dueAndNext
import io.github.advaithsrinivas05.banyan.ui.home.whenLabel
import io.github.advaithsrinivas05.banyan.work.Reminders
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class KeepInTouchReceiver : WidgetReceiver(KeepInTouchWidget)

/** Who is due a call, longest wait first: a count in a single cell, up to a scrolling list with Call and Log. */
object KeepInTouchWidget : BanyanWidget() {
    @Composable
    override fun Content(d: WidgetData) = Keep(d)
}

/** A call saved from row [index] of the widget, which can be undone from there for a moment. */
data class Logged(val personId: String, val entry: String, val index: Int)

/**
 * Who is due a call at [now]. [on] is false until someone has a keep-in-touch reminder, and [next] is who is due after
 * everyone in [due]. With the names hidden only [count] and [nextAt] are left.
 */
class Waiting(
    val on: Boolean,
    val count: Int,
    val due: List<Due> = emptyList(),
    val next: String? = null,
    val nextAt: LocalDate? = null,
    val logged: Logged? = null,
    val now: Long = System.currentTimeMillis()
)

internal fun waiting(k: KeepInTouch, logged: Logged?, locked: Boolean, now: Long = System.currentTimeMillis()): Waiting {
    val (due, next) = dueAndNext(k, now)
    val nextAt = next?.let { Instant.ofEpochMilli(it.dueAt).atZone(ZoneId.systemDefault()).toLocalDate() }
    if (locked) return Waiting(k.intervals.isNotEmpty(), due.size, nextAt = nextAt, now = now)
    return Waiting(k.intervals.isNotEmpty(), due.size, due, next?.personId, nextAt, logged, now)
}

/** Saves calls from the widget, and takes the last one back. */
internal object CallLog {
    private const val UNDO_MS = 8_000L

    /** The call that Undo is showing for. */
    val logged = MutableStateFlow<Logged?>(null)

    /** Saves a call with [personId] made now. A second tap before the widget has changed does nothing. */
    suspend fun add(keep: KeepInTouchRepository, personId: String, index: Int) {
        if (logged.value?.personId == personId || personId !in keep.state.first().people) return
        val call = Interaction(personId = personId, type = InteractionType.CALL, timestamp = System.currentTimeMillis())
        logged.value = Logged(personId, call.id, index)
        keep.log(call)
    }

    suspend fun undo(keep: KeepInTouchRepository, entry: String) {
        keep.delete(entry)
        if (logged.value?.entry == entry) logged.value = null
    }

    /** Takes Undo off the widget after a while. If Android stops the app sooner, it goes with the next redraw. */
    fun dropLater(context: Context) {
        val shown = logged.value ?: return
        CoroutineScope(Dispatchers.Default).launch {
            delay(UNDO_MS)
            if (logged.compareAndSet(shown, null)) Widgets.redraw(context)
        }
    }
}

/** Log was tapped. */
class LogCall : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        CallLog.add(Reminders.deps(context).keepInTouch(), parameters[PERSON] ?: return, parameters[INDEX] ?: 0)
        Widgets.redraw(context)
        CallLog.dropLater(context.applicationContext)
    }

    companion object {
        val PERSON = ActionParameters.Key<String>("person")
        val INDEX = ActionParameters.Key<Int>("index")
    }
}

/** Undo was tapped. The entry comes with the tap, so this works even if the app was stopped in between. */
class UndoCall : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        CallLog.undo(Reminders.deps(context).keepInTouch(), parameters[ENTRY] ?: return)
        Widgets.redraw(context)
    }

    companion object {
        val ENTRY = ActionParameters.Key<String>("entry")
    }
}

@Composable
internal fun Keep(d: WidgetData) = WidgetCard(true, if (d.waiting.on) Reminders.OPEN_OVERDUE else Reminders.OPEN_HOME) {
    val size = LocalSize.current
    val wide = cellsWide(size.width.value)
    val tall = cellsTall(size.height.value)
    val scale = textScale()
    val w = d.waiting
    // Undo goes where Log was, so only where there are buttons.
    val rows = rows(w, undo = wide > 2)
    when {
        !w.on -> Note(R.drawable.ic_widget_bell, "Keep in touch", "Pick a group to start.", wide, tall)
        w.count == 0 && rows.isEmpty() -> Note(R.drawable.ic_widget_check, "All caught up", nextLabel(d), wide, tall)
        wide == 1 -> Counted(d, size.height.value)
        d.locked -> Hidden(w.count, wide, tall, size.height.value)
        tall == 1 -> {
            val button = minOf(if (wide == 4) 48f else 44f, size.height.value - 6).dp
            Row(
                GlanceModifier.fillMaxSize().padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) { PersonRow(d, rows.first(), 0, wide, button) }
        }
        wide == 2 && tall == 2 -> Longest(d)
        else -> Waiters(d, rows, wide, tall, size.height.value, scale)
    }
}

/** One line of the list: someone due, or with [due] null the call just logged. */
private class Waiter(val personId: String, val due: Due?)

/** Everyone due, with the call just logged still in its place when there is [undo]. */
private fun rows(w: Waiting, undo: Boolean): List<Waiter> {
    val rows = w.due.map { Waiter(it.personId, it) }
    val logged = w.logged?.takeIf { undo } ?: return rows
    return rows.filterTo(mutableListOf()) {
        it.personId != logged.personId
    }.apply { add(logged.index.coerceIn(0, size), Waiter(logged.personId, null)) }
}

private fun nextLabel(d: WidgetData): String {
    val at = d.waiting.nextAt?.let { whenLabel(it, d.today) } ?: return "Nobody is due a call."
    return d.people[d.waiting.next]?.let { "${it.name} is next, $at." } ?: "The next call is due $at."
}

/** How many are due, over as many of their faces as fit. */
@Composable
private fun Counted(d: WidgetData, height: Float) {
    val ink = LocalColors.current.ink
    val faces = ((height - 24 - 56 * minOf(textScale(), SNUG)) / 48).toInt().coerceIn(0, 5)
    Column(
        GlanceModifier.fillMaxSize().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Line(d.waiting.count.toString(), snug(30.0), ink, bold = true, center = true)
        // A row on its side has room for the number only.
        if (height >= 70) Line("due a call", snug(12.0), ink, bold = true, center = true)
        d.waiting.due.take(faces).forEach {
            Box(GlanceModifier.height(48.dp).opensPerson(it.personId), Alignment.BottomCenter) { FaceImage(d.people[it.personId], 44.dp) }
        }
    }
}

/** The app is locked: how many are due, and nothing about who. */
@Composable
private fun Hidden(count: Int, wide: Int, tall: Int, height: Float) {
    val c = LocalColors.current
    if (tall == 1) {
        Row(GlanceModifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconCircle(R.drawable.ic_widget_person, 40.dp, c.soft, c.onSoft)
            Spacer(GlanceModifier.width(10.dp))
            TwoLines("$count due a call", if (wide == 2) "Unlock" else "Unlock to see who")
        }
        return
    }
    val top = headerHeight()
    Column(GlanceModifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 12.dp)) {
        Header(count, if (wide > 2) "Unlock" else null)
        repeat(rowsIn(height - 26 - top, 56f).coerceAtMost(minOf(count, MOST - 1))) {
            Row(GlanceModifier.height(56.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconCircle(R.drawable.ic_widget_person, 40.dp, c.soft, c.onSoft)
                Spacer(GlanceModifier.width(12.dp))
                Column {
                    Spacer(GlanceModifier.width(60.dp).height(12.dp).fill(c.soft, Corners.PILL))
                    Spacer(GlanceModifier.height(8.dp))
                    Spacer(GlanceModifier.width(84.dp).height(9.dp).fill(c.soft, Corners.PILL))
                }
            }
        }
    }
}

/** Two by two cells: three faces, how many, and the longest wait. */
@Composable
private fun Longest(d: WidgetData) {
    val c = LocalColors.current
    val first = d.waiting.due.firstOrNull()
    Column(GlanceModifier.fillMaxSize().padding(14.dp)) {
        FacesImage(d.waiting.due.take(3).mapNotNull { d.people[it.personId] }, 44.dp, most = 3)
        Spacer(GlanceModifier.defaultWeight())
        Line("${d.waiting.count} due a call", 18.0, c.ink, bold = true)
        if (first != null) Line(d.people[first.personId]?.name + ", " + ago(first, d.waiting.now).lowercase(), 13.5, c.muted)
    }
}

/** How many are due, then each of them. Four cells tall and up it scrolls. */
@Composable
private fun Waiters(d: WidgetData, rows: List<Waiter>, wide: Int, tall: Int, height: Float, scale: Float) {
    val row = rowHeight(if (wide == 2) 54f else 56f, scale)
    Column(GlanceModifier.fillMaxSize().padding(start = 12.dp, end = 12.dp, top = if (tall == 4) 10.dp else 12.dp)) {
        Header(d.waiting.count, if (wide == 4) "See all" else null)
        if (tall == 4) {
            LazyColumn(GlanceModifier.fillMaxWidth().defaultWeight()) {
                itemsIndexed(rows.take(LISTED)) { i, it -> Listed(d, it, i, wide, row) }
            }
        } else {
            rows.take(rowsIn(height - 14 - headerHeight(), row).coerceAtMost(MOST - 1)).forEachIndexed { i, it ->
                Listed(d, it, i, wide, row)
            }
        }
    }
}

@Composable
private fun Listed(d: WidgetData, waiter: Waiter, index: Int, wide: Int, height: Float) =
    Row(GlanceModifier.height(height.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        PersonRow(d, waiter, index, wide, 44.dp)
    }

@Composable
private fun headerHeight() = 24 * textScale() + 4

@Composable
private fun Header(count: Int, end: String?) =
    Row(GlanceModifier.height(headerHeight().dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        val ink = LocalColors.current.ink
        Line("$count due a call", 15.0, ink, GlanceModifier.defaultWeight(), bold = true)
        if (end != null) Line(end, 14.0, ink, bold = true)
    }

/** Someone due, with Call and Log when there is room for them, or the call just logged with Undo. */
@Composable
private fun RowScope.PersonRow(d: WidgetData, waiter: Waiter, index: Int, wide: Int, button: Dp) {
    val c = LocalColors.current
    val name = d.people[waiter.personId]?.name.orEmpty()
    // Large text needs the room more than a face does.
    val face = minOf(button, 44.dp).takeIf { wide != 3 || textScale() <= 1.4f }
    if (waiter.due == null) {
        if (face != null) {
            IconCircle(R.drawable.ic_widget_check, face, c.fill, c.onFill)
            Spacer(GlanceModifier.width(10.dp))
        }
        TwoLines("Logged a call", "$name, just now")
        val undo = actionRunCallback<UndoCall>(actionParametersOf(UndoCall.ENTRY to d.waiting.logged!!.entry))
        Box(GlanceModifier.height(button).fill(c.soft, Corners.PILL).clickable(undo).padding(horizontal = 18.dp), Alignment.Center) {
            Line("Undo", snug(14.0), c.onSoft, bold = true)
        }
        return
    }
    Row(GlanceModifier.defaultWeight().fillMaxHeight().opensPerson(waiter.personId), verticalAlignment = Alignment.CenterVertically) {
        if (face != null) {
            FaceImage(d.people[waiter.personId], face)
            Spacer(GlanceModifier.width(10.dp))
        }
        val ago = ago(waiter.due, d.waiting.now)
        TwoLines(name, if (wide == 4 && "ago" in ago) ago.replace("ago", "since you talked") else ago)
    }
    if (wide < 3) return
    d.numbers[waiter.personId]?.let {
        Spacer(GlanceModifier.width(8.dp))
        CallButton(name, it, c.fill, c.onFill, button)
    }
    Spacer(GlanceModifier.width(8.dp))
    val log = actionRunCallback<LogCall>(actionParametersOf(LogCall.PERSON to waiter.personId, LogCall.INDEX to index))
    RoundButton(R.drawable.ic_widget_log, "Log a call with $name", GlanceModifier.clickable(log), c.soft, c.onSoft, button)
}

/** "6 weeks ago", "Yesterday", or "Never logged". */
private fun ago(due: Due, now: Long) = when (val s = due.last?.let { since(it, now) }) {
    null -> "Never logged"
    "today", "yesterday" -> s.replaceFirstChar { it.uppercase() }
    else -> "$s ago"
}
