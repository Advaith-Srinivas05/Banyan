package io.github.advaithsrinivas05.banyan.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/** How many home screen cells wide a widget [dp] wide counts as: 1 to 4. Cells differ between launchers, so it's measured. */
fun cellsWide(dp: Float) = when {
    dp < 130 -> 1
    dp < 220 -> 2
    dp < 310 -> 3
    else -> 4
}

/** How many cells tall a widget [dp] tall counts as: 1 to 4. */
fun cellsTall(dp: Float) = when {
    dp < 130 -> 1
    dp < 250 -> 2
    dp < 340 -> 3
    else -> 4
}

/** How tall a row of two lines is at a text [scale]: [usual] dp, or more once the text needs it. */
fun rowHeight(usual: Float, scale: Float) = maxOf(usual, TWO_LINES * scale + 4)

/** How many rows [row] dp tall fit whole in [room] dp, always at least one. */
fun rowsIn(room: Float, row: Float) = (room / row).toInt().coerceAtLeast(1)

/** This date as a locked phone may show it: what and when, but not whose. */
fun Upcoming.withoutNames() = copy(title = kind, personIds = emptyList(), names = emptyList(), years = null)

/** Whose date it is, short: "Meera", or "Priya +1" for a couple. Says what it is when the names are hidden. */
val Upcoming.shortName get() = names.firstOrNull()?.let { if (names.size > 1) "$it +${names.size - 1}" else it } ?: kind

/** The weeks [month] touches, each seven days from [firstDay], so the first and last can hold days of other months. */
fun monthWeeks(month: YearMonth, firstDay: DayOfWeek): List<List<LocalDate>> =
    generateSequence(month.atDay(1).with(TemporalAdjusters.previousOrSame(firstDay))) { it.plusWeeks(1) }
        .takeWhile { it <= month.atEndOfMonth() }
        .map { start -> List(7) { start.plusDays(it.toLong()) } }
        .toList()

/** The dates in [month], leaving out people who have passed away and any year before someone was born or it began. */
fun datesIn(dates: List<YearlyDate>, month: YearMonth): List<Upcoming> =
    upcoming(dates, month.atDay(1), month.lengthOfMonth() - 1L).filterNot {
        it.remembering || (it.years ?: 1) < if (it.type == DateType.BIRTHDAY) 1 else 0
    }

/** The month a calendar shows: the one [picked] with its arrows if that was [on] today, else this month. */
fun shownMonth(picked: String?, on: Long?, today: LocalDate): YearMonth =
    if (picked != null && on == today.toEpochDay()) YearMonth.parse(picked) else YearMonth.from(today)

/** The title as it reads on [today], so a birthday gone by says "Meera turned 30". */
fun Upcoming.titleOn(today: LocalDate) =
    if (type == DateType.BIRTHDAY && years != null && date < today) "${names.first()} turned $years" else title

/** What it is, for a line under the name: "Turns 30", or "Anniversary". */
fun Upcoming.occasion(today: LocalDate) =
    if (type == DateType.BIRTHDAY && years != null) "${if (date < today) "Turned" else "Turns"} $years" else kind

/** Days from [today], as short as it goes: "Today", "1 day", "12 days". */
fun daysAway(date: LocalDate, today: LocalDate) = when (val n = ChronoUnit.DAYS.between(today, date)) {
    0L -> "Today"
    1L -> "1 day"
    else -> "$n days"
}

/** A 15sp line over a 12.5sp one, in dp at the usual text size. */
private const val TWO_LINES = 37f
