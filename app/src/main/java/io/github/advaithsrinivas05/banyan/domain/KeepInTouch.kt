package io.github.advaithsrinivas05.banyan.domain

import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

const val DAY_MS = 86_400_000L

/** Snoozed with no end: stays on the list but is never in a reminder until turned back on. */
const val SNOOZE_FOREVER = Long.MAX_VALUE

/**
 * A keep-in-touch setting. On a group, [days] is how often. On a person, [days] overrides their groups, null follows
 * them, and [on] false means never (they leave the list). [since] is when it was set, which counts as the last catch-up
 * for someone with none logged.
 */
data class Nudge(val days: Int?, val on: Boolean = true, val since: Long = 0)

/** What applies to one person: how often, and where it comes from ([group] null for the person's own setting). */
data class Interval(val days: Int, val since: Long, val group: String?)

/**
 * The interval for someone with their own [own] setting and in [groups] (sub-groups count as their parents too, so
 * pass both). Their own setting wins; otherwise the most frequent group setting does.
 */
fun intervalFor(own: Nudge?, groups: Map<String, Nudge>): Interval? {
    if (own?.on == false) return null
    own?.days?.let { return Interval(it, own.since, null) }
    return groups.filterValues { it.days != null }.minWithOrNull(compareBy({ it.value.days }, { it.key }))
        ?.let { (g, n) -> Interval(n.days!!, n.since, g) }
}

/** Someone past their interval: [last] is their latest catch-up, null if none is logged. */
data class Due(val personId: String, val interval: Interval, val last: Long?, val dueAt: Long, val snoozed: Boolean)

/**
 * Everyone whose interval has run out at [now], most overdue first. [joined] is when each person was added: a group
 * setting older than the person counts from when they joined.
 */
fun overdue(
    intervals: Map<String, Interval>,
    last: Map<String, Long>,
    joined: Map<String, Long>,
    snoozedUntil: Map<String, Long>,
    now: Long
): List<Due> = intervals.mapNotNull { (id, iv) ->
    val from = last[id] ?: maxOf(iv.since, joined[id] ?: 0)
    val due = from + iv.days * DAY_MS
    if (due > now) null else Due(id, iv, last[id], due, (snoozedUntil[id] ?: 0) > now)
}.sortedWith(compareBy({ it.snoozed }, { it.dueAt }))

/**
 * Who goes in today's reminder: overdue, not snoozed, and either never reminded about this time round or last
 * reminded a week or more ago. [reminded] maps people to when they were last in a reminder.
 */
fun toRemind(due: List<Due>, reminded: Map<String, Long>, now: Long): List<Due> = due.filter { d ->
    !d.snoozed && reminded[d.personId].let { it == null || it < d.dueAt || now - it >= 7 * DAY_MS }
}

/** [last] catch-up, how many [thisYear], and the average days between them ([averageGap], null with fewer than two). */
data class ContactStats(val last: Long?, val thisYear: Int, val averageGap: Int?)

fun contactStats(times: List<Long>, now: Long, zone: ZoneId = ZoneId.systemDefault()): ContactStats {
    val sorted = times.sorted()
    val year = Instant.ofEpochMilli(now).atZone(zone).year
    val gap = if (sorted.size < 2) null else ((sorted.last() - sorted.first()) / (sorted.size - 1) / DAY_MS).toInt()
    return ContactStats(sorted.lastOrNull(), sorted.count { Instant.ofEpochMilli(it).atZone(zone).year == year }, gap)
}

/** "today", "yesterday", "5 days", "3 weeks", "4 months", "2 years": how many calendar days ago [then] was. */
fun since(then: Long, now: Long, zone: ZoneId = ZoneId.systemDefault()): String {
    fun day(t: Long) = Instant.ofEpochMilli(t).atZone(zone).toLocalDate()
    val days = ChronoUnit.DAYS.between(day(then), day(now)).toInt()
    return when {
        days <= 0 -> "today"
        days == 1 -> "yesterday"
        days < 14 -> "$days days"
        days < 60 -> "${days / 7} weeks"
        days < 730 -> "${days / 30} months"
        else -> "${days / 365} years"
    }
}

/** [since] as said in a sentence: "today", "yesterday", "5 days ago". */
fun ago(then: Long, now: Long): String = since(then, now).let { if (it == "today" || it == "yesterday") it else "$it ago" }

/** "every week", "every 2 weeks", "every month", "every 3 months", "every year", "every 10 days". */
fun everyLabel(days: Int): String = when {
    days == 7 -> "every week"
    days % 365 == 0 -> if (days == 365) "every year" else "every ${days / 365} years"
    days % 30 == 0 -> if (days == 30) "every month" else "every ${days / 30} months"
    days % 7 == 0 -> "every ${days / 7} weeks"
    days == 1 -> "every day"
    else -> "every $days days"
}
