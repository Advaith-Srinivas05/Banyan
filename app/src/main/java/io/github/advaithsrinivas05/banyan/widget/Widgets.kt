package io.github.advaithsrinivas05.banyan.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.graphics.scale
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.db.ImportantDate
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.domain.Upcoming
import io.github.advaithsrinivas05.banyan.domain.YearlyDate
import io.github.advaithsrinivas05.banyan.domain.datesIn
import io.github.advaithsrinivas05.banyan.domain.withoutNames
import io.github.advaithsrinivas05.banyan.ui.common.displayName
import io.github.advaithsrinivas05.banyan.ui.common.initials
import io.github.advaithsrinivas05.banyan.ui.common.yearlyDates
import io.github.advaithsrinivas05.banyan.ui.home.comingUp
import io.github.advaithsrinivas05.banyan.ui.theme.PaletteMode
import io.github.advaithsrinivas05.banyan.ui.theme.paletteFor
import io.github.advaithsrinivas05.banyan.work.Reminders
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Someone as a widget shows them. [photo] is already small; without one it's their [initials]. */
class Face(val name: String, val initials: String, val photo: Bitmap?)

/**
 * Everything the widgets show. With [locked] on it gives out nothing about who anyone is, because all of it is handed to
 * the launcher to draw.
 */
class WidgetData(
    val today: LocalDate,
    val look: PaletteMode,
    val locked: Boolean,
    private val dates: List<YearlyDate>,
    val people: Map<String, Face>,
    val numbers: Map<String, String>,
    val waiting: Waiting
) {
    /** The next year of dates, soonest first. */
    val coming = shown(comingUp(dates, today))

    /** The dates in [month], whether they have passed or not. */
    fun inMonth(month: YearMonth) = shown(datesIn(dates, month))

    private fun shown(list: List<Upcoming>) = if (locked) list.map { it.withoutNames() } else list

    /** The faces for [u], none while they are hidden. */
    fun faces(u: Upcoming) = u.personIds.mapNotNull { people[it] }
}

/** A widget that follows [WidgetData] for as long as it runs, and is drawn at the size it really is. */
abstract class BanyanWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    @Composable
    protected abstract fun Content(d: WidgetData)

    override suspend fun provideGlance(context: Context, id: GlanceId) = coroutineScope {
        val data = Widgets.data(context).stateIn(this)
        provideContent {
            val d by data.collectAsState()
            Content(d)
        }
    }
}

/** What the three widgets share: where their data comes from and when they are redrawn. */
object Widgets {
    /** The widest a face is drawn, in dp. */
    private const val FACE = 48
    private const val NEW_DAY = "io.github.advaithsrinivas05.banyan.NEW_DAY"
    private const val WINDOW = 10 * 60 * 1000L

    internal val all = mapOf<GlanceAppWidget, Class<out GlanceAppWidgetReceiver>>(
        ComingUpWidget to ComingUpReceiver::class.java,
        CalendarWidget to CalendarReceiver::class.java,
        KeepInTouchWidget to KeepInTouchReceiver::class.java
    )

    /** Bumped on every redraw, so a widget that is still running notices a new day. */
    private val redraws = MutableStateFlow(0)
    private val photos = ConcurrentHashMap<String, Bitmap>()

    /** The theme, and whether names are hidden because of the app lock. */
    internal fun looks(settings: AppSettings) =
        combine(settings.themeMode, settings.themeColors, settings.appLock, settings.widgetNames) { mode, colors, lock, names ->
            Triple(mode, colors, lock && !names)
        }

    fun data(context: Context): Flow<WidgetData> {
        val deps = Reminders.deps(context)
        val people = deps.people()
        // Last, so that a redraw takes the time it happens at.
        val looks = combine(looks(deps.settings()), CallLog.logged, redraws) { look, logged, _ -> look to logged }
        return combine(
            people.people(),
            people.dates(),
            people.numbers(),
            deps.keepInTouch().state,
            looks
        ) { all, dates, numbers, keep, (look, logged) ->
            val (mode, colors, locked) = look
            build(
                context,
                all,
                dates,
                numbers,
                paletteFor(colors, context).look(mode),
                locked,
                LocalDate.now(),
                waiting(keep, logged, locked)
            )
        }.conflate().flowOn(Dispatchers.Default)
    }

    internal fun build(
        context: Context,
        people: List<Person>,
        dates: List<ImportantDate>,
        numbers: Map<String, String>,
        look: PaletteMode,
        locked: Boolean,
        today: LocalDate,
        waiting: Waiting
    ): WidgetData {
        val yearly = yearlyDates(people, dates, emptySet(), false)
        val due = waiting.due.map { it.personId } + listOfNotNull(waiting.next, waiting.logged?.personId)
        val shown = if (locked) emptySet() else (comingUp(yearly, today).flatMap { it.personIds } + due).toSet()
        return WidgetData(
            today,
            look,
            locked,
            yearly,
            faces(context, people.filter { it.id in shown }),
            numbers.filterKeys { it in shown },
            waiting
        )
    }

    private fun faces(context: Context, people: List<Person>): Map<String, Face> {
        photos.keys.retainAll(people.mapNotNull { it.photoPath }.toSet())
        return people.associate { p ->
            val photo = p.photoPath?.let { path -> photos[path] ?: small(context, path)?.also { photos[path] = it } }
            p.id to Face(p.firstName ?: p.displayName, p.initials, photo)
        }
    }

    /** The square photo at [path], small enough that a widget full of them stays within what Android lets it send. */
    private fun small(context: Context, path: String): Bitmap? {
        val px = (FACE * context.resources.displayMetrics.density).toInt()
        val size = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, size)
        val options = BitmapFactory.Options().apply { inSampleSize = (size.outWidth / px).coerceAtLeast(1) }
        return BitmapFactory.decodeFile(path, options)?.scale(px, px)
    }

    /** Redraws the widgets whenever something they show changes. Never returns. */
    @OptIn(FlowPreview::class)
    suspend fun watch(context: Context) {
        val deps = Reminders.deps(context)
        val people = deps.people()
        combine(people.people(), people.dates(), people.numbers(), deps.keepInTouch().state, looks(deps.settings())) { _, _, _, _, _ -> }
            .debounce(500)
            .conflate()
            .collect { redraw(context) }
    }

    /** Draws every widget again from what is in Banyan now. Does nothing when none is on the home screen. */
    suspend fun redraw(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val placed = all.filterValues { manager.getAppWidgetIds(ComponentName(context, it)).isNotEmpty() }.keys
        if (placed.isEmpty()) return
        redraws.update { it + 1 }
        placed.forEach { it.updateAll(context) }
        atMidnight(context)
    }

    /** Redraws at the next midnight, or when the phone is next awake after it. Being a little late is fine, so it needs no permission. */
    fun atMidnight(context: Context) {
        val intent = Intent(context, NewDayReceiver::class.java).setAction(NEW_DAY)
        val fire = PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val at = LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        context.getSystemService(AlarmManager::class.java).setWindow(AlarmManager.RTC, at, WINDOW, fire)
    }
}

/** Redraws the widgets at midnight, and when the clock or the time zone changes. */
class NewDayReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                Widgets.redraw(context)
            } finally {
                pending.finish()
            }
        }
    }
}

/** A widget's receiver, which also starts the midnight redraws once it's placed and after a restart. */
abstract class WidgetReceiver(override val glanceAppWidget: GlanceAppWidget) : GlanceAppWidgetReceiver() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        Widgets.atMidnight(context)
    }
}
