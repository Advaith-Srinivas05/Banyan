package io.github.advaithsrinivas05.banyan.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class WidgetLayoutTest {
    private val today = LocalDate.of(2026, 12, 20)

    @Test
    fun cellsComeFromTheMeasuredSize() {
        // As the mockups measure one to four cells, then as Android's own guide does.
        assertEquals(listOf(1, 2, 3, 4), listOf(72f, 164f, 256f, 348f).map(::cellsWide))
        assertEquals(listOf(1, 2, 2, 3), listOf(57f, 130f, 203f, 276f).map(::cellsWide))
        assertEquals(listOf(1, 2, 3, 4), listOf(80f, 180f, 280f, 380f).map(::cellsTall))
        assertEquals(listOf(1, 2, 3, 4), listOf(102f, 220f, 338f, 456f).map(::cellsTall))
        assertEquals(4, cellsWide(700f))
    }

    @Test
    fun everyMonthHasSixWeeks() {
        fun weeks(year: Int, month: Int) = monthWeeks(YearMonth.of(year, month), DayOfWeek.MONDAY)
        assertEquals(listOf(6, 6, 6), listOf(weeks(2027, 2), weeks(2026, 12), weeks(2027, 5)).map { it.size })
        assertEquals(LocalDate.of(2027, 3, 14), weeks(2027, 2).last().last())
        assertEquals(LocalDate.of(2027, 4, 26), weeks(2027, 5).first().first())
        assertEquals(LocalDate.of(2026, 11, 29), monthWeeks(YearMonth.of(2026, 12), DayOfWeek.SUNDAY).first().first())
    }

    @Test
    fun aMonthHoldsDatesAlreadyPast() {
        fun born(name: String, day: Int, month: Int, year: Int?, deceased: Boolean = false) =
            YearlyDate(name, name, name, deceased, DateType.BIRTHDAY, null, day, month, year)
        val dates = listOf(born("Ravi", 4, 12, 1991), born("Leap", 29, 2, 2000), born("Gone", 5, 12, 1930, true), born("New", 6, 12, 2026))
        val ravi = datesIn(dates, YearMonth.of(2026, 12)).single()
        assertEquals("Ravi turned 35", ravi.titleOn(today))
        assertEquals("Turned 35", ravi.occasion(today))
        val gone = datesIn(dates, YearMonth.of(2026, 12), remembering = true).single { it.remembering }
        assertEquals("Remembering Gone", gone.titleOn(today))
        assertEquals(LocalDate.of(2027, 2, 28), datesIn(dates, YearMonth.of(2027, 2)).single().date)
        assertEquals(LocalDate.of(2028, 2, 29), datesIn(dates, YearMonth.of(2028, 2)).single().date)
    }

    @Test
    fun aNewDayGoesBackToThisMonth() {
        val on = today.toEpochDay()
        assertEquals(YearMonth.of(2027, 5), shownMonth("2027-05", on, today))
        assertEquals(YearMonth.from(today), shownMonth("2027-05", on, today.plusDays(1)))
        assertEquals(YearMonth.from(today), shownMonth(null, null, today))
    }

    @Test
    fun largerTextMeansFewerRows() {
        assertEquals(listOf(3, 3, 2), listOf(1f, 1.15f, 2f).map { rowsIn(178f, rowHeight(54f, it)) })
        assertEquals("always one", 1, rowsIn(40f, rowHeight(54f, 2f)))
    }

    @Test
    fun hiddenDatesSayWhatAndWhenButNotWhose() {
        val couple = listOf("Priya", "Arjun").mapIndexed { i, name ->
            YearlyDate("d$i", "p$i", name, false, DateType.ANNIVERSARY, null, 2, 1, 2015, partners = listOf("p${1 - i}"))
        }
        val u = upcoming(couple, today, 30).single()
        assertEquals("Priya +1", u.shortName)
        assertEquals(12, u.years)
        val hidden = u.withoutNames()
        assertEquals("Anniversary", hidden.shortName)
        assertEquals(u.date, hidden.date)
        assertFalse(hidden.toString(), listOf("Priya", "Arjun").any { it in hidden.toString() })
    }

    @Test
    fun countsDaysInFewWords() {
        assertEquals(listOf("Today", "1 day", "12 days"), listOf(0L, 1, 12).map { daysAway(today.plusDays(it), today) })
    }
}
