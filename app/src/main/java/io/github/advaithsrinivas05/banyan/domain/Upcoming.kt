package io.github.advaithsrinivas05.banyan.domain

import java.time.LocalDate
import java.time.MonthDay
import java.time.temporal.ChronoUnit

enum class DateType { BIRTHDAY, ANNIVERSARY, DEATH, CUSTOM }

/** Days before a date a reminder can go out. */
val REMINDER_CHOICES = listOf(0, 1, 3, 7, 14)

val DEFAULT_OFFSETS = setOf(0, 1)

/**
 * The days before each type of date that Settings has on; a type left out gets no reminders. Dates of people who have
 * passed away, other than the day itself, are left quiet unless [rememberDeceased].
 */
data class ReminderDefaults(val days: Map<DateType, Set<Int>> = emptyMap(), val rememberDeceased: Boolean = false)

/**
 * Days before a date to remind. [defaults] null means its kind is off. [enabled] false is off, [custom]
 * (comma-separated days) overrides the [defaults], and with neither set the date follows them. Dates of people who
 * have [deceased] follow [rememberDeceased] unless set on the date itself.
 */
fun reminderOffsets(
    type: DateType,
    enabled: Boolean?,
    custom: String?,
    deceased: Boolean,
    defaults: Set<Int>?,
    rememberDeceased: Boolean
): Set<Int> = when {
    defaults == null || enabled == false -> emptySet()
    custom != null -> custom.split(',').mapNotNull { it.trim().toIntOrNull() }.toSet()
    enabled == true -> defaults
    deceased && !rememberDeceased && type != DateType.DEATH -> emptySet()
    else -> defaults
}

/** One person's yearly date; [name] is what titles call them, [offsets] the days before it to remind, [partners] their own. */
data class YearlyDate(
    val id: String,
    val personId: String,
    val name: String,
    val deceased: Boolean,
    val type: DateType,
    val label: String?,
    val day: Int,
    val month: Int,
    val year: Int?,
    val offsets: Set<Int> = emptySet(),
    val partners: List<String> = emptyList()
)

/** Splits [rows], which share an anniversary, into the couples linked as partners and everyone else by themselves. */
fun <T> couples(rows: List<T>, person: (T) -> String, partners: (T) -> List<String>): List<List<T>> {
    val all = rows.map(person).toSet()
    return rows.groupBy { r -> listOf(person(r), partners(r).filter { it in all }.minOrNull() ?: person(r)).sorted() }.values.toList()
}

/**
 * A date on the list. [title] says whose and what ("Meera turns 30"), [kind] what sort of date it is. [remembering]
 * marks someone who has passed away. An anniversary two linked partners have is one entry with both [personIds]. [names] are
 * theirs in the same order, and [years] how many it makes, when the year is known.
 */
data class Upcoming(
    val key: String,
    val date: LocalDate,
    val title: String,
    val kind: String,
    val type: DateType,
    val personIds: List<String>,
    val remembering: Boolean,
    val offsets: Set<Int>,
    val names: List<String> = emptyList(),
    val years: Int? = null
)

/** Every date in the next [days] days, soonest first. */
fun upcoming(dates: List<YearlyDate>, today: LocalDate, days: Long): List<Upcoming> = dates
    .mapNotNull { d ->
        if (!isValidDate(d.day, d.month, null)) return@mapNotNull null
        // atYear moves 29 February to the 28th in other years.
        val md = MonthDay.of(d.month, d.day)
        val next = md.atYear(today.year).let { if (it.isBefore(today)) md.atYear(today.year + 1) else it }
        if (ChronoUnit.DAYS.between(today, next) > days) null else d to next
    }
    .groupBy { (d, next) -> if (d.type == DateType.ANNIVERSARY) "$next ${d.year} ${d.label}" else d.id }
    .values
    .flatMap { rows -> couples(rows, { it.first.personId }, { it.first.partners }) }
    .map { rows ->
        val (d, next) = rows.first()
        val names = rows.joinToString(" and ") { it.first.name }
        val years = d.year?.let { next.year - it }
        val (title, kind) = when (d.type) {
            DateType.BIRTHDAY -> when {
                d.deceased -> "Remembering $names" to (years?.let { "Would have turned $it" } ?: "Birthday")
                years != null -> "$names turns $years" to "Birthday"
                else -> "$names's birthday" to "Birthday"
            }
            DateType.ANNIVERSARY -> yearsTitle(names, years) to "Anniversary"
            DateType.DEATH -> yearsTitle("Remembering $names", years) to "Passed away"
            DateType.CUSTOM -> names to (d.label ?: "Date")
        }
        Upcoming(
            rows.joinToString(",") { it.first.id },
            next,
            title,
            kind,
            d.type,
            rows.map { it.first.personId },
            d.deceased || d.type == DateType.DEATH,
            rows.flatMap { it.first.offsets }.toSet(),
            rows.map { it.first.name },
            years
        )
    }
    .sortedBy { it.date }

private fun yearsTitle(names: String, years: Int?) = when (years) {
    null, 0 -> names
    1 -> "$names, 1 year"
    else -> "$names, $years years"
}

/** A reminder due today: [daysBefore] the date. */
data class Reminder(val item: Upcoming, val daysBefore: Int)

fun remindersOn(dates: List<YearlyDate>, today: LocalDate): List<Reminder> =
    upcoming(dates, today, REMINDER_CHOICES.max().toLong()).mapNotNull { u ->
        val n = ChronoUnit.DAYS.between(today, u.date).toInt()
        if (n in u.offsets) Reminder(u, n) else null
    }

/** "today", "tomorrow", "in a week", "in 2 weeks", "in 3 days". */
fun inDays(n: Int): String = when (n) {
    0 -> "today"
    1 -> "tomorrow"
    7 -> "in a week"
    14 -> "in 2 weeks"
    else -> "in $n days"
}

/** "Meera turns 30 tomorrow", "Priya's Graduation today": a reminder as one line. */
fun Reminder.headline(): String {
    val what = if (item.type == DateType.CUSTOM) "${item.title}'s ${item.kind}" else item.title
    return "$what ${inDays(daysBefore)}"
}

/** "On the day and 1 day before", "1 week before", "No reminder". */
fun offsetsLabel(offsets: Set<Int>): String {
    if (offsets.isEmpty()) return "No reminder"
    val parts = offsets.sorted().map {
        when (it) {
            0 -> "on the day"
            1 -> "1 day before"
            7 -> "1 week before"
            14 -> "2 weeks before"
            else -> "$it days before"
        }
    }
    return listed(parts).replaceFirstChar { it.uppercase() }
}

/** "A, B and C". */
fun listed(parts: List<String>) = if (parts.size < 2) parts.joinToString() else parts.dropLast(1).joinToString() + " and " + parts.last()
