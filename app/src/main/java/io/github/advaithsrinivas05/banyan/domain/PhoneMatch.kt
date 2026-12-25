package io.github.advaithsrinivas05.banyan.domain

/** A month and day, with the year when known. */
data class YearlyDay(val month: Int, val day: Int, val year: Int?)

/** Reads a contact event date: "1990-05-17", "--05-17" (no year) or "19900517". Null if it isn't one. */
fun parseContactDate(raw: String): YearlyDay? {
    val m = Regex("""^(\d{4}|-)-?(\d{2})-?(\d{2})""").find(raw.trim()) ?: return null
    val (y, mo, d) = m.destructured
    val month = mo.toInt()
    val day = d.toInt()
    val year = y.toIntOrNull()
    return if (isValidDate(day, month, year)) YearlyDay(month, day, year) else null
}

private fun norm(s: String?) = s.orEmpty().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }.joinToString(" ")

/** The names someone can be matched by: full name, first name alone only when [firstAlone], and each nickname. */
private fun namesOf(first: String?, last: String?, nicknames: String?, firstAlone: Boolean) = buildSet {
    norm("${first.orEmpty()} ${last.orEmpty()}").takeIf { it.isNotEmpty() }?.let(::add)
    if (firstAlone) norm(first).takeIf { it.isNotEmpty() }?.let(::add)
    nicknames.orEmpty().split(',').map(::norm).filter { it.isNotEmpty() }.forEach(::add)
}

/** Just enough of a person to match a name or number against. */
data class Matchable(val id: String, val first: String?, val last: String?, val nicknames: String?, val numbers: List<String>)

/** Matches phone contacts to people by full name or nickname. A first name alone is too loose. */
class MatchIndex(people: List<Matchable>) {
    private val names = HashMap<String, String>()

    init {
        people.forEach { p -> namesOf(p.first, p.last, p.nicknames, firstAlone = false).forEach { names.putIfAbsent(it, p.id) } }
    }

    /** Someone whose name or nickname is [name]. */
    fun byName(name: String): String? = norm(name).takeIf { it.isNotEmpty() }?.let(names::get)
}

/**
 * Contacts to link by number: each of [contacts] (key to its numbers) whose numbers belong to exactly one person in
 * [owners] (number key to people), when no other contact points at that person too. Returns contact key to person id.
 */
fun numberLinks(contacts: Map<String, List<String>>, owners: Map<String, Set<String>>): Map<String, String> {
    val single = contacts.mapNotNull { (key, numbers) ->
        numbers.mapNotNull(::numberKey).flatMap { owners[it].orEmpty() }.toSet().singleOrNull()?.let { key to it }
    }
    val claimed = single.groupingBy { it.second }.eachCount()
    return single.filter { claimed[it.second] == 1 }.toMap()
}

/** What a calendar event title says: the kind of date, and the name in it if one could be picked out. */
data class TitleGuess(val type: DateType, val name: String?)

private val BIRTHDAY = Regex("""(?i)\b(happy\s+)?(birthday|bday|b'day|b-day)\b""")
private val ANNIVERSARY = Regex("""(?i)\b(happy\s+)?(wedding\s+)?anniversary\b""")
private val DEATH = Regex("""(?i)\b(death\s+anniversary|remembrance|passed\s+away)\b""")

/** Guesses the type and name from titles like "Asha's birthday", "Birthday: Asha", "Ravi & Meena anniversary". */
fun guessTitle(title: String): TitleGuess {
    val (type, word) = when {
        DEATH.containsMatchIn(title) -> DateType.DEATH to DEATH
        BIRTHDAY.containsMatchIn(title) -> DateType.BIRTHDAY to BIRTHDAY
        ANNIVERSARY.containsMatchIn(title) -> DateType.ANNIVERSARY to ANNIVERSARY
        else -> return TitleGuess(DateType.CUSTOM, null)
    }
    val name = title.replace(word, " ")
        .replace(Regex("""(?i)\b(of|for|to)\b"""), " ")
        .replace(Regex("""['’]s\b"""), " ")
        .replace(Regex("""[:\-–—!🎂🎉]"""), " ")
        .let(::norm)
        .split(' ')
        .joinToString(" ") { w -> w.replaceFirstChar(Char::uppercase) }
    return TitleGuess(type, name.ifEmpty { null })
}

/**
 * People a calendar title's [name] could mean: full name, first name or nickname. For an anniversary ("Ravi & Meena")
 * either partner counts.
 */
fun peopleNamed(name: String, people: List<Matchable>): List<String> {
    val parts = name.split(Regex("""(?i)\s*(&|\band\b|\+|,)\s*""")).map(::norm).filter { it.isNotEmpty() }
    return people.filter { p -> namesOf(p.first, p.last, p.nicknames, firstAlone = true).any { it in parts } }.map { it.id }
}

/** A yearly event from a calendar or a contact's birthday. [key] is stable; [source] says where it came from. */
data class SourceEvent(val key: String, val source: String, val title: String, val date: YearlyDay) {
    val fingerprint get() = "$title|${date.month}|${date.day}|${date.year}"
}

/** An event already dealt with: matched to [dateId], or skipped (null). [partnerDateId] is a shared anniversary's second copy. */
data class SeenEvent(
    val key: String,
    val source: String,
    val title: String,
    val fingerprint: String,
    val dateId: String?,
    val partnerDateId: String? = null
)

enum class SuggestionKind { NEW, CHANGED, REMOVED }

/** A line on the "Dates to match" list. [event] is null for a removed one, which only has [seen]. */
data class DateSuggestion(val kind: SuggestionKind, val event: SourceEvent?, val seen: SeenEvent?)

/**
 * What to ask about, given the [events] now in the chosen [sources], what was [seen] before, and which matched dates
 * still exist. Skipped events are never asked about again; an event whose date was deleted in Banyan is asked about anew.
 */
fun dateSuggestions(events: List<SourceEvent>, seen: List<SeenEvent>, liveDates: Set<String>, sources: Set<String>): List<DateSuggestion> {
    val byKey = seen.associateBy { it.key }
    val current = events.associateBy { it.key }
    val asks = events.mapNotNull { e ->
        val s = byKey[e.key]
        when {
            s == null || (s.dateId != null && s.dateId !in liveDates) -> DateSuggestion(SuggestionKind.NEW, e, null)
            s.dateId in liveDates && s.fingerprint != e.fingerprint -> DateSuggestion(SuggestionKind.CHANGED, e, s)
            else -> null
        }
    }
    val removed = seen.filter { it.source in sources && it.key !in current && it.dateId in liveDates }
        .map { DateSuggestion(SuggestionKind.REMOVED, null, it) }
    return asks + removed
}

/** The [events] already dealt with and not waiting on a change: matched to a live date, or skipped (a null dateId). */
fun settledEvents(events: List<SourceEvent>, seen: List<SeenEvent>, liveDates: Set<String>): List<Pair<SourceEvent, SeenEvent>> {
    val byKey = seen.associateBy { it.key }
    return events.mapNotNull { e ->
        byKey[e.key]?.takeIf { it.dateId == null || (it.dateId in liveDates && it.fingerprint == e.fingerprint) }?.let { e to it }
    }
}
