package io.github.advaithsrinivas05.banyan.widget

import android.app.Application
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Looper
import android.view.View
import android.view.View.MeasureSpec
import android.view.ViewGroup
import android.widget.TextView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi
import androidx.glance.appwidget.GlanceRemoteViews
import androidx.room3.Room
import androidx.test.core.app.ApplicationProvider
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.ThemeColors
import io.github.advaithsrinivas05.banyan.data.db.BanyanDatabase
import io.github.advaithsrinivas05.banyan.data.db.ImportantDate
import io.github.advaithsrinivas05.banyan.data.db.Interaction
import io.github.advaithsrinivas05.banyan.data.db.InteractionType
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.PersonDetails
import io.github.advaithsrinivas05.banyan.data.repo.KeepInTouch
import io.github.advaithsrinivas05.banyan.data.repo.KeepInTouchRepository
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.domain.DateType
import io.github.advaithsrinivas05.banyan.domain.Due
import io.github.advaithsrinivas05.banyan.domain.Interval
import io.github.advaithsrinivas05.banyan.work.Reminders
import java.time.YearMonth
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

/** Draws the widgets as a launcher would and reads what is on them. */
@RunWith(RobolectricTestRunner::class)
class WidgetTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    private val december = YearMonth.from(SUNDAY)

    /** Everything a widget [wide] by [tall] cells says, buttons included. */
    private fun says(wide: Int, tall: Int, content: @Composable () -> Unit) = words(draw(wide, tall, content))

    /** Taps [text] on a widget, or whatever tappable it's in. */
    private fun tap(wide: Int, tall: Int, text: String, content: @Composable () -> Unit) {
        fun all(v: View): List<View> =
            listOf(v) + ((v as? ViewGroup)?.let { g -> (0 until g.childCount).flatMap { all(g.getChildAt(it)) } } ?: emptyList())
        val found = all(draw(wide, tall, content)).first { (it as? TextView)?.text?.toString() == text }
        generateSequence(found) { it.parent as? View }.first { it.hasOnClickListeners() }.performClick()
        shadowOf(Looper.getMainLooper()).idle()
    }

    @OptIn(ExperimentalGlanceRemoteViewsApi::class)
    private fun draw(wide: Int, tall: Int, content: @Composable () -> Unit): View = runBlocking {
        val size = DpSize((wide * 92 - 20).dp, (tall * 100 - 20).dp)
        val host = AppWidgetHostView(context)
        host.addView(GlanceRemoteViews().compose(context, size, content = content).remoteViews.apply(context, host))
        val density = context.resources.displayMetrics.density
        fun exactly(dp: Float) = MeasureSpec.makeMeasureSpec((dp * density).toInt(), MeasureSpec.EXACTLY)
        // A list fills in once it has been laid out.
        repeat(2) {
            host.measure(exactly(size.width.value), exactly(size.height.value))
            host.layout(0, 0, host.measuredWidth, host.measuredHeight)
            shadowOf(Looper.getMainLooper()).idle()
        }
        host
    }

    private fun words(view: View): List<String> =
        listOfNotNull((view as? TextView)?.text?.toString(), view.contentDescription?.toString()) +
            ((view as? ViewGroup)?.let { g -> (0 until g.childCount).flatMap { words(g.getChildAt(it)) } } ?: emptyList())

    private fun everySize(content: @Composable () -> Unit) = (1..4).flatMap { w -> (1..4).map { h -> says(w, h, content) } }

    @Test
    fun everyWidgetIsOfferedByTheLauncher() {
        val offered = context.packageManager.queryBroadcastReceivers(Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE), 0)
        assertEquals(Widgets.all.values.map { it.name }.toSet(), offered.map { it.activityInfo.name }.toSet())
    }

    @Test
    fun comingUpShowsMoreAsItGrows() {
        val d = sample()
        assertEquals(listOf("2 days"), says(1, 1) { ComingUp(d) })
        assertEquals(listOf("Meera", "30 on Tuesday"), says(2, 1) { ComingUp(d) })
        assertEquals(3, says(4, 2) { ComingUp(d) }.count { "in " in it || "on " in it })
        val big = says(4, 4) { ComingUp(d) }
        assertTrue(big.toString(), big.containsAll(listOf("Coming up", "Add a date", "December", "January", "Meera turns 30")))
    }

    @Test
    fun theDayItselfStandsOutWithCall() {
        val d = sample(today = SUNDAY.plusDays(2))
        assertEquals(listOf("Today", "Meera turns 30", "Call Meera"), says(4, 2) { ComingUp(d) }.take(3))
        val noNumber = WidgetData(d.today, d.locked, DATES, d.people, emptyMap(), d.waiting)
        assertFalse("Call Meera" in says(4, 2) { ComingUp(noNumber) })
    }

    @Test
    fun calendarListsTheMonthPicked() {
        val now = says(4, 4) { Calendar(sample(), december) }
        val wanted = listOf("December 2026", "November", "January", "4 December, Ravi", "22 December, Meera", "Meera turns 30")
        assertTrue(now.toString(), now.containsAll(wanted))
        val january = says(4, 4) { Calendar(sample(), december.plusMonths(1)) }
        assertTrue(january.toString(), january.containsAll(listOf("2 January, Priya, Arjun", "Priya and Arjun, 12 years")))
        assertTrue("No dates in May" in says(3, 4) { Calendar(sample(), december.plusMonths(5)) })
        val before = says(4, 4) { Calendar(sample(dates = listOf(date("Ravi", 4, 11, 1991))), december.minusMonths(1)) }
        assertTrue(before.toString(), before.containsAll(listOf("Ravi turned 35", "Birthday, 46 days ago")))
    }

    @Test
    fun everyMonthHasArrowsAndShowsTheMonthPicked() {
        val may = december.plusMonths(5)
        for (wide in 1..4) {
            for (tall in 2..4) {
                val said = says(wide, tall) { Calendar(sample(), may) }
                assertTrue("$wide by $tall: $said", said.containsAll(listOf("April", "June", "May 2027")))
            }
            assertFalse("April" in says(wide, 1) { Calendar(sample(), may) })
        }
        assertTrue("Dec 2026" in says(2, 2) { Calendar(sample(), december) })
        assertTrue("December 2026" in says(3, 2) { Calendar(sample(), december) })
        assertTrue("Mon" in says(4, 4) { Calendar(sample(), december) })
    }

    @Test
    fun aDateOpensUpcomingWithItSelected() {
        val d = sample()
        val meera = d.coming.first { "Meera" in it.names }
        for (content in listOf<@Composable () -> Unit>({ ComingUp(d) }, { Calendar(d, december) })) {
            tap(4, 4, "Meera turns 30", content)
            val opened = shadowOf(context as Application).nextStartedActivity
            assertEquals(Reminders.OPEN_UPCOMING, opened.getStringExtra(Reminders.OPEN))
            assertEquals("2026-12", opened.getStringExtra(Reminders.MONTH))
            assertEquals(meera.key, opened.getStringExtra(Reminders.DATE))
        }
    }

    @Test
    fun keepInTouchShowsMoreAsItGrows() {
        val d = sample()
        assertEquals(listOf("6", "due a call"), says(1, 1) { Keep(d) })
        assertEquals(listOf("Ravi", "6 weeks ago"), says(2, 1) { Keep(d) })
        assertEquals(listOf("6 due a call", "Ravi, 6 weeks ago"), says(2, 2) { Keep(d) })
        val ravi = listOf("Ravi", "6 weeks since you talked", "Call Ravi", "Log a call with Ravi")
        assertEquals(ravi, says(4, 1) { Keep(d) })
        assertEquals(listOf("6 due a call", "See all") + ravi, says(4, 2) { Keep(d) }.take(6))
        val tall = says(4, 4) { Keep(d) }
        assertTrue(tall.toString(), "Log a call with Dev" in tall && "Call Dev" !in tall)
        assertTrue("Never logged" in says(3, 2) { Keep(sample(waiting = waiting("Ravi" to null))) })
    }

    @Test
    fun keepInTouchWithNobodyDue() {
        assertEquals(listOf("All caught up", "Nani is next, in 9 days."), says(4, 2) { Keep(sample(waiting = waiting())) })
        assertEquals(listOf("Keep in touch", "Pick a group to start."), says(4, 2) { Keep(sample(waiting = Waiting(false, 0))) })
    }

    @Test
    fun aLoggedCallKeepsItsPlaceWithUndo() {
        val d = sample(waiting = waiting("Ravi" to 42, "Dev" to 21, logged = Logged("Anika", "e1", 1)))
        val said = says(4, 3) { Keep(d) }
        assertEquals(listOf("Logged a call", "Anika, just now", "Undo", "Dev"), said.subList(6, 10))
        assertEquals("2 due a call", said.first())
    }

    @Test
    fun logAddsOneCallAndUndoTakesItBack() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, BanyanDatabase::class.java).build()
        val keep = KeepInTouchRepository(db)
        PersonRepository(db.personDao()).save(PersonDetails(Person(id = "p1", firstName = "Meera")))
        CallLog.add(keep, "gone", 0)
        assertNull(CallLog.logged.value)
        repeat(2) { CallLog.add(keep, "p1", 0) }
        val call = keep.forPerson("p1").first().single()
        assertEquals(InteractionType.CALL, call.type)
        assertEquals(Logged("p1", call.id, 0), CallLog.logged.value)
        CallLog.undo(keep, call.id)
        assertEquals(emptyList<Interaction>(), keep.forPerson("p1").first())
        assertNull(CallLog.logged.value)
        db.close()
    }

    @Test
    fun theAppLockHidesNamesUnlessAllowed() = runBlocking {
        val settings = AppSettings(context)
        suspend fun hidden() = Widgets.hidden(settings).first()
        assertFalse(hidden())
        settings.setAppLock(true)
        assertTrue(hidden())
        settings.setWidgetNames(true)
        assertFalse(hidden())
    }

    @Test
    fun nothingPersonalReachesALockedWidget() {
        val people = listOf(Person(id = "p1", firstName = "Meera", lastName = "Nair"), Person(id = "p2", firstName = "Kabir"))
        val dates = listOf(
            ImportantDate("d1", "p1", DateType.BIRTHDAY, day = 22, month = 12, year = 1996),
            ImportantDate("d2", "p2", DateType.BIRTHDAY, day = 20, month = 12)
        )
        val week = Interval(7, 0, null)
        val keep = KeepInTouch(
            people.associateBy { it.id },
            emptyMap(),
            mapOf("p1" to week, "p2" to week),
            emptyMap(),
            mapOf("p1" to 1),
            emptyMap(),
            emptyMap()
        )
        fun data(locked: Boolean) = Widgets.build(
            context,
            people,
            dates,
            emptyMap(),
            mapOf("p1" to "555", "p2" to "777"),
            locked,
            SUNDAY,
            waiting(keep, null, locked)
        )
        val open = data(locked = false)
        assertEquals(setOf("p1", "p2"), open.people.keys)
        assertTrue("Meera turns 30" in says(4, 2) { ComingUp(open) })

        val locked = data(locked = true)
        assertEquals(
            emptySet<String>(),
            locked.people.keys + locked.numbers.keys + (locked.coming + locked.inMonth(december)).flatMap { it.personIds + it.names }
        )
        val said = (
            everySize {
                ComingUp(locked)
            } + everySize { Calendar(locked, december) } + everySize { Keep(locked) }
            ).flatten().joinToString()
        assertTrue(said, "Birthday" in said && "2 due a call" in said)
        assertEquals(emptyList<Due>(), locked.waiting.due)
        assertNull(locked.waiting.next)
        assertFalse(said, listOf("Meera", "Nair", "Kabir", "MN", "urns 30", "Call ", "Log", "p1").any { it in said })
    }

    @Test
    fun aWidgetKeepsTheLookPickedForIt() {
        val look = WidgetLook(plain = true, colors = ThemeColors.BERRY, mode = WidgetMode.PHONE, background = 35)
        val saved = mutablePreferencesOf().also { look.saveTo(it) }
        assertEquals(look, WidgetLook.from(saved))
        assertEquals(WidgetLook(), WidgetLook.from(emptyPreferences()))
    }

    @Test
    fun aLowBackgroundTurnsGreyTextToTheMainColour() {
        val solid = WidgetLook().shades(context, soft = false)
        assertTrue(solid.solid && solid.muted != solid.ink)
        val clear = WidgetLook(background = SOLID_TEXT_BELOW - 5).shades(context, soft = false)
        assertEquals(clear.ink, clear.muted)
        assertEquals(0.55f, clear.card.day.alpha, 0.01f)
        val phone = WidgetLook(mode = WidgetMode.PHONE).shades(context, soft = true)
        assertTrue(phone.ink.day != phone.ink.night)
        val seeThrough = says(4, 2) { CompositionLocalProvider(LocalLook provides WidgetLook(background = 0)) { ComingUp(sample()) } }
        assertTrue(seeThrough.toString(), "Meera turns 30" in seeThrough)
    }
}
