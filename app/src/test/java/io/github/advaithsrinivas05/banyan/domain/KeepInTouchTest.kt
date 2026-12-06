package io.github.advaithsrinivas05.banyan.domain

import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KeepInTouchTest {
    private val now = 1_000 * DAY_MS

    @Test
    fun ownSettingWinsAndOtherwiseTheMostFrequentGroup() {
        val groups = mapOf("family" to Nudge(14, since = 1), "friends" to Nudge(30, since = 2))
        assertEquals(Interval(14, 1, "family"), intervalFor(null, groups))
        assertEquals(Interval(60, 5, null), intervalFor(Nudge(60, since = 5), groups))
        // Following groups, but with a snooze kept on the person.
        assertEquals(Interval(14, 1, "family"), intervalFor(Nudge(null, snoozedUntil = 9), groups))
        assertNull(intervalFor(Nudge(7, on = false), groups))
        assertNull(intervalFor(null, emptyMap()))
    }

    @Test
    fun overdueCountsFromTheLastCatchUpOrFromWhenTheSettingStarted() {
        val iv = Interval(10, now - 20 * DAY_MS, "family")
        val due = overdue(
            mapOf("a" to iv, "b" to iv, "c" to iv, "d" to iv),
            last = mapOf("a" to now - 11 * DAY_MS, "b" to now - 3 * DAY_MS),
            joined = mapOf("d" to now - 5 * DAY_MS),
            snoozedUntil = emptyMap(),
            now = now
        )
        // a talked 11 days ago; c has nothing logged since the setting began 20 days ago; b talked recently;
        // d only joined 5 days ago.
        assertEquals(listOf("c", "a"), due.map { it.personId })
        assertNull(due.first().last)
    }

    @Test
    fun snoozedPeopleStayListedLastButAreNotReminded() {
        val iv = Interval(7, 0, null)
        val due = overdue(
            mapOf("a" to iv, "b" to iv),
            last = mapOf("a" to now - 30 * DAY_MS, "b" to now - 8 * DAY_MS),
            joined = emptyMap(),
            snoozedUntil = mapOf("a" to SNOOZE_FOREVER),
            now = now
        )
        assertEquals(listOf("b", "a"), due.map { it.personId })
        assertTrue(due.last().snoozed)
        assertEquals(listOf("b"), toRemind(due, emptyMap(), now).map { it.personId })
    }

    @Test
    fun remindedOnceThenWeeklyUntilACatchUp() {
        val d = Due("a", Interval(7, 0, null), now - 10 * DAY_MS, now - 3 * DAY_MS, snoozed = false)
        assertEquals(1, toRemind(listOf(d), emptyMap(), now).size)
        assertEquals(0, toRemind(listOf(d), mapOf("a" to now - 2 * DAY_MS), now).size)
        assertEquals(1, toRemind(listOf(d), mapOf("a" to now - 7 * DAY_MS), now).size)
        // Reminded during an earlier overdue spell, before this one began.
        assertEquals(1, toRemind(listOf(d), mapOf("a" to now - 4 * DAY_MS), now).size)
    }

    @Test
    fun statsCountThisYearAndAverageTheGaps() {
        fun at(y: Int, m: Int, d: Int) = LocalDate.of(y, m, d).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val times = listOf(at(2026, 12, 1), at(2025, 12, 21), at(2026, 1, 10))
        val s = contactStats(times, at(2026, 12, 6), ZoneOffset.UTC)
        assertEquals(at(2026, 12, 1), s.last)
        assertEquals(2, s.thisYear)
        assertEquals(172, s.averageGap)
        assertNull(contactStats(times.take(1), at(2026, 12, 6), ZoneOffset.UTC).averageGap)
    }

    @Test
    fun labels() {
        assertEquals("every 2 weeks", everyLabel(14))
        assertEquals("every 3 months", everyLabel(90))
        assertEquals("every year", everyLabel(365))
        assertEquals("every 10 days", everyLabel(10))
        assertEquals("yesterday", since(now - DAY_MS, now))
        // Late last night is yesterday, even if under a day ago.
        assertEquals("yesterday", since(now - 60_000, now, ZoneOffset.UTC))
        assertEquals("today", since(now + 60_000, now + 3_600_000, ZoneOffset.UTC))
        assertEquals("3 weeks", since(now - 21 * DAY_MS, now))
    }
}
