package io.github.advaithsrinivas05.banyan.domain

import java.time.LocalDate
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CalendarSendTest {
    private fun date(
        id: String,
        type: DateType = DateType.BIRTHDAY,
        name: String = "Meera Rao",
        label: String? = null,
        day: Int = 14,
        month: Int = 3,
        year: Int? = 1994,
        deceased: Boolean = false,
        inContacts: Boolean = false,
        fromCalendar: Boolean = false,
        pinned: String? = null,
        partners: List<String> = emptyList()
    ) = SendDate(id, name, type, label, day, month, year, deceased, inContacts, fromCalendar, pinned, name, partners)

    private val rules = SendRules("usual", setOf(SendKind.BIRTHDAYS, SendKind.ANNIVERSARIES), rememberDeceased = false)

    @Test
    fun onlyPickedKindsFollowSettings() {
        assertEquals("usual", rules.calendarOf(date("a")))
        assertNull("The contact has it", rules.calendarOf(date("a", inContacts = true)))
        assertNull(rules.calendarOf(date("a", DateType.CUSTOM)))
        assertNull("It came from a calendar", rules.calendarOf(date("a", fromCalendar = true)))
        assertNull(rules.calendarOf(date("a", deceased = true)))
        assertEquals("usual", SendRules("usual", SendKind.entries.toSet(), false).calendarOf(date("a", DateType.DEATH, deceased = true)))
    }

    @Test
    fun aDatesOwnCalendarWins() {
        assertEquals("trips", rules.calendarOf(date("a", pinned = "trips")))
        assertEquals("trips", rules.calendarOf(date("a", inContacts = true, pinned = "trips")))
        assertNull(rules.calendarOf(date("a", pinned = NO_CALENDAR)))
    }

    @Test
    fun pickingWhereItGoesAnywayKeepsItFollowingSettings() {
        assertNull(rules.pin(date("a"), "usual"))
        assertEquals("trips", rules.pin(date("a"), "trips"))
        assertEquals(NO_CALENDAR, rules.pin(date("a"), null))
        assertEquals("usual", rules.pin(date("a", inContacts = true), "usual"))
        assertNull(rules.pin(date("a", inContacts = true), null))
    }

    @Test
    fun entriesReadWell() {
        fun entry(d: SendDate) = calendarEntries(listOf(d.copy(pinned = "c")), rules, Locale.ENGLISH).single()
        assertEquals("Meera Rao's birthday" to "Born 14 March 1994.", entry(date("a")).run { title to note })
        assertEquals("", entry(date("a", year = null)).note)
        assertEquals("Remembering Meera Rao", entry(date("a", DateType.DEATH)).title)
        assertEquals("Meera Rao's Graduation", entry(date("a", DateType.CUSTOM, label = "Graduation")).title)
        assertEquals(emptyList<CalendarEntry>(), calendarEntries(listOf(date("a", day = 0, month = 0)), rules))
    }

    @Test
    fun aSharedAnniversaryIsOneEntryUnlessSplitBetweenCalendars() {
        val hers = date("b", DateType.ANNIVERSARY, partners = listOf("Arjun Rao"))
        val his = date("a", DateType.ANNIVERSARY, name = "Arjun Rao", partners = listOf("Meera Rao"))
        val one = calendarEntries(listOf(hers, his), rules).single()
        assertEquals("Arjun Rao and Meera Rao's anniversary", one.title)
        assertEquals("a,b", one.key)
        assertEquals(2, calendarEntries(listOf(hers, his.copy(pinned = "trips")), rules).size)
        val friend = date("c", DateType.ANNIVERSARY, name = "Kavya")
        assertEquals("Not their partner", listOf("a,b", "c"), calendarEntries(listOf(hers, friend, his), rules).map { it.key })
    }

    @Test
    fun leapDayShowsEveryYear() {
        val e = calendarEntries(listOf(date("a", day = 29, month = 2, year = 1996)), rules).single()
        assertEquals("FREQ=YEARLY;BYMONTH=2;BYMONTHDAY=-1", e.rule)
        assertEquals(LocalDate.of(2027, 2, 28), e.inYear(2027))
        assertEquals(LocalDate.of(2028, 2, 29), e.inYear(2028))
    }
}
