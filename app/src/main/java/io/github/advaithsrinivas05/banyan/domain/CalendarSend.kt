package io.github.advaithsrinivas05.banyan.domain

import java.time.LocalDate
import java.time.Month
import java.time.MonthDay
import java.time.format.TextStyle
import java.util.Locale

/** What can be added to a calendar, picked in Settings. */
enum class SendKind(val label: String) {
    BIRTHDAYS("Birthdays"),
    CONTACT_BIRTHDAYS("Birthdays your contacts have"),
    ANNIVERSARIES("Anniversaries"),
    OTHER("Other dates")
}

/** As a date's own calendar: never added, whatever Settings says. */
const val NO_CALENDAR = "-"

/**
 * A date that may go to a calendar. [pinned] is its own calendar, [NO_CALENDAR], or null to follow Settings.
 * [fromCalendar] marks one matched from a calendar event, so it's in a calendar already.
 */
data class SendDate(
    val id: String,
    val name: String,
    val type: DateType,
    val label: String?,
    val day: Int,
    val month: Int,
    val year: Int?,
    val deceased: Boolean,
    val inContacts: Boolean,
    val fromCalendar: Boolean,
    val pinned: String?,
    val personId: String,
    val partners: List<String> = emptyList()
) {
    val kind = when (type) {
        DateType.BIRTHDAY -> if (inContacts) SendKind.CONTACT_BIRTHDAYS else SendKind.BIRTHDAYS
        DateType.ANNIVERSARY -> SendKind.ANNIVERSARIES
        DateType.DEATH, DateType.CUSTOM -> SendKind.OTHER
    }

    /** Whether it can follow Settings at all: not one from a calendar, nor a late person's unless they're remembered. */
    fun eligible(rememberDeceased: Boolean) = !fromCalendar && (!deceased || rememberDeceased || type == DateType.DEATH)
}

/** Which calendars dates go to: the [usual] one, for the picked [kinds]. */
class SendRules(val usual: String?, val kinds: Set<SendKind>, val rememberDeceased: Boolean) {
    /** Where [d] goes without a calendar of its own; null for nowhere. */
    fun default(d: SendDate) = usual.takeIf { d.kind in kinds && d.eligible(rememberDeceased) }

    fun calendarOf(d: SendDate) = when (d.pinned) {
        null -> default(d)
        NO_CALENDAR -> null
        else -> d.pinned
    }

    /** What to keep on [d] when [choice] is picked for it: nothing if that's where it would go anyway. */
    fun pin(d: SendDate, choice: String?) = if (choice == default(d)) null else choice ?: NO_CALENDAR
}

/** One yearly event to keep in [calendar]. [key] names it between runs; [dateIds] are the dates behind it. */
data class CalendarEntry(
    val key: String,
    val calendar: String,
    val title: String,
    val day: Int,
    val month: Int,
    val note: String,
    val dateIds: List<String>
) {
    /** Changes whenever the event has to be written again. */
    val text get() = "$title|$day|$month|$note"

    /** The last day of February for 29 February, so it shows every year as it does in Banyan. */
    val rule get() = if (day == 29 && month == 2) "FREQ=YEARLY;BYMONTH=2;BYMONTHDAY=-1" else "FREQ=YEARLY"

    fun inYear(year: Int): LocalDate = MonthDay.of(month, day).atYear(year)
}

/** The events [dates] make under [rules]. An anniversary two linked partners have is one event. */
fun calendarEntries(dates: List<SendDate>, rules: SendRules, locale: Locale = Locale.getDefault()): List<CalendarEntry> = dates
    .mapNotNull { d -> rules.calendarOf(d)?.takeIf { isValidDate(d.day, d.month, d.year) }?.let { d to it } }
    .groupBy { (d, cal) -> if (d.type == DateType.ANNIVERSARY) "$cal ${d.day} ${d.month} ${d.year} ${d.label}" else d.id }
    .values
    .flatMap { rows -> couples(rows, { it.first.personId }, { it.first.partners }) }
    .map { rows ->
        val (d, calendar) = rows.first()
        val names = rows.map { it.first.name }.sorted().joinToString(" and ")
        val title = when (d.type) {
            DateType.BIRTHDAY -> if (d.deceased) "Remembering $names" else "$names's birthday"
            DateType.ANNIVERSARY -> "$names's anniversary"
            DateType.DEATH -> "Remembering $names"
            DateType.CUSTOM -> "$names's ${d.label ?: "date"}"
        }
        val note = d.year?.let {
            val what = when (d.type) {
                DateType.BIRTHDAY -> "Born"
                DateType.DEATH -> "Passed away"
                else -> "Since"
            }
            "$what ${d.day} ${Month.of(d.month).getDisplayName(TextStyle.FULL, locale)} $it."
        }.orEmpty()
        val ids = rows.map { it.first.id }.sorted()
        CalendarEntry(ids.joinToString(","), calendar, title, d.day, d.month, note, ids)
    }
