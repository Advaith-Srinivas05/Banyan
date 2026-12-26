package io.github.advaithsrinivas05.banyan.domain

import java.time.Instant
import java.time.ZoneId

/**
 * The last ten digits of a phone number, so "+91 98450 12345", "098450 12345" and "98450-12345" match. Null for
 * short codes and numbers too short to tell apart.
 */
fun numberKey(raw: String): String? {
    val digits = raw.filter(Char::isDigit)
    return if (digits.length < 7) null else digits.takeLast(10)
}

/** Who sent it: you ([OUT]), them ([IN]), or texts both ways that day ([BOTH]). */
enum class Direction { IN, OUT, BOTH }

/** A call from the phone's log. [seconds] is 0 for missed, rejected and unanswered calls. */
data class PhoneCall(val id: Long, val number: String, val at: Long, val out: Boolean, val seconds: Int)

/** A text from the phone. Only who and when: message bodies are never read. */
data class PhoneText(val number: String, val at: Long, val out: Boolean)

/** One Activity entry read from the phone. [seconds] is null for a day of texts. Its [id] is stable across reads. */
data class LogEntry(val id: String, val personId: String, val at: Long, val call: Boolean, val direction: Direction, val seconds: Int?)

/**
 * Activity entries for everyone whose number is in [owners] (number key to person ids; a shared number gives each
 * owner an entry). One per call; texts are one per person per day, timed at that day's last text.
 */
fun logEntries(
    calls: List<PhoneCall>,
    texts: List<PhoneText>,
    owners: Map<String, Set<String>>,
    zone: ZoneId = ZoneId.systemDefault()
): List<LogEntry> {
    fun ownersOf(number: String) = numberKey(number)?.let { owners[it] }.orEmpty()
    val callEntries = calls.flatMap { c ->
        ownersOf(c.number).map { LogEntry("call:${c.id}:$it", it, c.at, true, if (c.out) Direction.OUT else Direction.IN, c.seconds) }
    }
    val textEntries = texts
        .flatMap { t -> ownersOf(t.number).map { it to t } }
        .groupBy({ (id, t) -> id to Instant.ofEpochMilli(t.at).atZone(zone).toLocalDate() }, { it.second })
        .map { (k, day) ->
            val (id, date) = k
            val dir = when {
                day.all { it.out } -> Direction.OUT
                day.none { it.out } -> Direction.IN
                else -> Direction.BOTH
            }
            LogEntry("text:$date:$id", id, day.maxOf { it.at }, false, dir, null)
        }
    return callEntries + textEntries
}
