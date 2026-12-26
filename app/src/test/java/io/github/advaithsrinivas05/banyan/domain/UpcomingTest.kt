package io.github.advaithsrinivas05.banyan.domain

import io.github.advaithsrinivas05.banyan.work.nextReminderAt
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class UpcomingTest {
    private val today = LocalDate.of(2026, 12, 11)

    private fun date(
        id: String,
        person: String,
        type: DateType,
        day: Int,
        month: Int,
        year: Int? = null,
        deceased: Boolean = false,
        offsets: Set<Int> = emptySet(),
        label: String? = null,
        partners: List<String> = emptyList()
    ) = YearlyDate(id, person, person, deceased, type, label, day, month, year, offsets, partners)

    @Test
    fun listWrapsTheYearMergesPartnersAndRemembersTheDead() {
        val rows = upcoming(
            listOf(
                date("1", "Meera", DateType.BIRTHDAY, 12, 12, 1996),
                date("2", "Mohan", DateType.ANNIVERSARY, 2, 1, 1992, offsets = setOf(0), partners = listOf("Asha")),
                date("3", "Asha", DateType.ANNIVERSARY, 2, 1, 1992, offsets = setOf(1), partners = listOf("Mohan")),
                date("4", "Gopal", DateType.BIRTHDAY, 13, 12, 1936, deceased = true),
                date("5", "Gopal", DateType.DEATH, 14, 12, 2020, deceased = true),
                date("6", "Priya", DateType.CUSTOM, 15, 12, label = "Graduation"),
                date("7", "Asha", DateType.BIRTHDAY, 10, 12, 1970)
            ),
            today,
            30
        )
        assertEquals(
            listOf("Meera turns 30", "Remembering Gopal", "Remembering Gopal, 6 years", "Priya", "Mohan and Asha, 35 years"),
            rows.map { it.title }
        )
        assertEquals("Would have turned 90", rows[1].kind)
        assertEquals(listOf(false, true, true, false, false), rows.map { it.remembering })
        assertEquals(LocalDate.of(2027, 1, 2), rows[4].date)
        assertEquals(listOf("Mohan", "Asha"), rows[4].personIds)
        assertEquals(setOf(0, 1), rows[4].offsets)
    }

    @Test
    fun onlyLinkedPartnersShareAnAnniversary() {
        val rows = listOf("Ravi" to null, "Asha" to "Mohan", "Mohan" to "Asha").map { (who, partner) ->
            date(who, who, DateType.ANNIVERSARY, 2, 1, partners = listOfNotNull(partner))
        }
        assertEquals(listOf("Ravi", "Asha and Mohan"), upcoming(rows, today, 30).map { it.title })
    }

    @Test
    fun anImpossibleDateIsLeftOut() {
        assertEquals(emptyList<Upcoming>(), upcoming(listOf(date("1", "Asha", DateType.BIRTHDAY, 30, 2)), today, 366))
    }

    @Test
    fun leapDayFallsOnThe28thInOtherYears() {
        val rows = upcoming(listOf(date("1", "Leap", DateType.BIRTHDAY, 29, 2, 2000)), LocalDate.of(2027, 2, 1), 30)
        assertEquals(LocalDate.of(2027, 2, 28), rows.single().date)
        assertEquals("Leap turns 27", rows.single().title)
    }

    @Test
    fun offsetsFollowTheDateThenTheKind() {
        val d = setOf(0, 1)
        assertEquals(d, reminderOffsets(DateType.BIRTHDAY, null, null, false, d, false))
        assertEquals(d, reminderOffsets(DateType.ANNIVERSARY, null, null, false, d, false))
        assertEquals(d, reminderOffsets(DateType.CUSTOM, null, null, false, d, false))
        assertEquals("The day itself follows its kind", d, reminderOffsets(DateType.DEATH, null, null, true, d, false))
        assertEquals("A kind that's off sends nothing", emptySet<Int>(), reminderOffsets(DateType.CUSTOM, true, "3,7", false, null, false))
        assertEquals(emptySet<Int>(), reminderOffsets(DateType.BIRTHDAY, null, null, true, d, false))
        assertEquals(d, reminderOffsets(DateType.BIRTHDAY, null, null, true, d, true))
        assertEquals(d, reminderOffsets(DateType.CUSTOM, true, null, false, d, false))
        assertEquals(setOf(3, 7), reminderOffsets(DateType.CUSTOM, true, "3,7", false, d, false))
        assertEquals(emptySet<Int>(), reminderOffsets(DateType.BIRTHDAY, false, null, false, d, false))
    }

    @Test
    fun remindersGoOutOnTheChosenDaysOnly() {
        val dates = listOf(
            date("1", "Meera", DateType.BIRTHDAY, 11, 12, 1996, offsets = setOf(0, 1)),
            date("2", "Ravi", DateType.BIRTHDAY, 18, 12, offsets = setOf(7)),
            date("3", "Anu", DateType.BIRTHDAY, 13, 12, offsets = setOf(0, 1)),
            date("4", "Priya", DateType.CUSTOM, 12, 12, label = "Graduation", offsets = setOf(1)),
            date("5", "Quiet", DateType.BIRTHDAY, 11, 12)
        )
        val due = remindersOn(dates, today)
        assertEquals(
            listOf("Meera turns 30 today", "Priya's Graduation tomorrow", "Ravi's birthday in a week"),
            due.map { it.headline() }
        )
    }

    @Test
    fun labels() {
        assertEquals("On the day and 1 day before", offsetsLabel(setOf(1, 0)))
        assertEquals("1 day before, 1 week before and 2 weeks before", offsetsLabel(setOf(14, 1, 7)))
        assertEquals("3 days before", offsetsLabel(setOf(3)))
        assertEquals("No reminder", offsetsLabel(emptySet()))
    }

    @Test
    fun nextAlarmIsLaterTodayOrTomorrow() {
        val zone = ZoneId.of("Asia/Kolkata")
        val morning = ZonedDateTime.of(2026, 12, 11, 9, 0, 0, 0, zone)
        assertEquals(ZonedDateTime.of(2026, 12, 11, 10, 0, 0, 0, zone), nextReminderAt(600, morning))
        assertEquals(ZonedDateTime.of(2026, 12, 12, 10, 0, 0, 0, zone), nextReminderAt(600, morning.withHour(10)))
        assertEquals(ZonedDateTime.of(2026, 12, 12, 8, 30, 0, 0, zone), nextReminderAt(510, morning))
    }
}
