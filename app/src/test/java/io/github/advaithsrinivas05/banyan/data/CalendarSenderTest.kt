package io.github.advaithsrinivas05.banyan.data

import android.content.Context
import androidx.room3.Room
import androidx.test.core.app.ApplicationProvider
import io.github.advaithsrinivas05.banyan.data.db.BanyanDatabase
import io.github.advaithsrinivas05.banyan.data.db.ImportantDate
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.PersonDetails
import io.github.advaithsrinivas05.banyan.data.db.SeedFamilyTag
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.data.system.CalendarReader
import io.github.advaithsrinivas05.banyan.domain.DateType
import io.github.advaithsrinivas05.banyan.domain.NO_CALENDAR
import io.github.advaithsrinivas05.banyan.testSender
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val FAMILY = "asha@example.com/Family@group"
private const val TRIPS = "asha@example.com/Trips@group"

@RunWith(RobolectricTestRunner::class)
class CalendarSenderTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val db = Room.inMemoryDatabaseBuilder(context, BanyanDatabase::class.java).addCallback(SeedFamilyTag).build()
    private val people = PersonRepository(db.personDao())
    private val settings = AppSettings(context)
    private val phone = FakeCalendars.install().apply {
        calendar(1, "Family")
        calendar(2, "Trips")
        calendar(3, "Holidays", access = 200)
    }
    private val sender = testSender(db, settings)

    @After fun close() = db.close()

    private fun add(name: String, day: Int = 14, calendar: String? = null) = runBlocking {
        val p = Person(firstName = name)
        people.save(PersonDetails(p, dates = listOf(birthday(p, day, calendar))))
        p
    }

    private fun birthday(p: Person, day: Int, calendar: String? = null) =
        ImportantDate("date-${p.firstName}", p.id, DateType.BIRTHDAY, day = day, month = 3, year = 1994, calendar = calendar)

    private fun run() = runBlocking { sender.run() }

    private fun turnOn() = settings.setSending { it.copy(on = true, calendar = FAMILY) }

    private fun shown() = phone.events().map { it.first to it.second }

    @Test
    fun datesGoToTheUsualCalendarOrTheirOwn() {
        add("Asha")
        add("Bala", calendar = TRIPS)
        add("Chitra", calendar = NO_CALENDAR)
        run()
        assertEquals("Nothing while it's off", 0, phone.events().size)
        turnOn()
        run()
        assertEquals(listOf(1L to "Asha's birthday", 2L to "Bala's birthday"), shown())
        val before = phone.events()
        run()
        assertEquals("Running again changes nothing", before, phone.events())
    }

    @Test
    fun changesFollowAndTurningOffCleansUp() {
        phone.event(50, 1, "My own birthday")
        val asha = add("Asha")
        turnOn()
        run()
        val id = phone.events().first { it.second == "Asha's birthday" }.third
        runBlocking { people.save(PersonDetails(asha.copy(firstName = "Usha"), dates = listOf(birthday(asha, 20)))) }
        run()
        assertEquals(
            "The same event",
            listOf("My own birthday" to 50L, "Usha's birthday" to id),
            phone.events().map {
                it.second to it.third
            }
        )
        runBlocking { people.save(PersonDetails(asha, dates = listOf(birthday(asha, 20, TRIPS)))) }
        run()
        assertEquals(listOf(2L to "Asha's birthday", 1L to "My own birthday"), shown())
        settings.setSending { it.copy(on = false) }
        run()
        assertEquals(listOf(1L to "My own birthday"), shown())
        assertTrue(settings.sending.value.sent.isEmpty())
    }

    @Test
    fun aReinstallPicksUpItsOldEvents() {
        add("Asha")
        turnOn()
        run()
        val before = phone.events()
        settings.setSending { it.copy(sent = emptyMap()) }
        run()
        assertEquals(before, phone.events())
        assertEquals(1, settings.sending.value.sent.size)
    }

    @Test
    fun oneDeletedInTheCalendarAppStaysDeleted() = runBlocking {
        listOf("Asha", "Bala", "Chitra").forEach { add(it) }
        turnOn()
        sender.run()
        phone.db.execSQL("DELETE FROM events WHERE title LIKE 'Bala%'")
        sender.run()
        sender.run()
        assertEquals(listOf("Asha's birthday", "Chitra's birthday"), shown().map { it.second })
        val pinned = db.personDao().observeDates().first().associate { it.id to it.calendar }
        assertEquals(mapOf("date-Asha" to null, "date-Bala" to NO_CALENDAR, "date-Chitra" to null), pinned)
    }

    @Test
    fun aClearedCalendarIsFilledAgainWithoutTouchingOthers() {
        listOf("Asha", "Bala").forEach { add(it) }
        turnOn()
        run()
        val reused = phone.events().first().third
        phone.db.execSQL("DELETE FROM events")
        phone.event(reused, 1, "Dentist")
        run()
        assertEquals(listOf("Asha's birthday", "Bala's birthday", "Dentist"), shown().map { it.second })
        settings.setSending { it.copy(on = false) }
        run()
        assertEquals(listOf("Dentist"), shown().map { it.second })
    }

    @Test
    fun aCalendarThatCannotTakeDatesIsLeftAlone() {
        add("Asha", calendar = "asha@example.com/Holidays@group")
        add("Bala", calendar = "gone@example.com/Old@group")
        turnOn()
        run()
        assertEquals(0, phone.events().size)
    }

    @Test
    fun banyansEventsAreNotReadBackAsNewDates() {
        phone.event(50, 1, "Ravi's birthday")
        add("Asha")
        turnOn()
        run()
        val reader = CalendarReader(context)
        assertEquals(listOf("Ravi's birthday"), reader.yearlyEvents(setOf(1L)).map { it.title })
        assertEquals(mapOf(1L to 1), reader.yearlyCounts())
    }
}
