package io.github.advaithsrinivas05.banyan.domain

/**
 * [person]'s place in [unit]. [rank] is where their role comes in the organisation's list, 0 the most senior, null without
 * one. [boss] is who they were set to report to, null to work it out from the roles.
 */
data class Seat(val unit: String, val person: String, val rank: Int? = null, val boss: String? = null)

/** Someone on the reporting chart, [depth] steps under whoever is at the top of it, by the [seat] that put them there. */
data class ChartRow(val seat: Seat, val depth: Int)

/** Who reports to whom in one organisation. [parentOf] is what each unit is inside, null for the organisation itself. */
class OrgChart(private val parentOf: Map<String, String?>, private val seats: List<Seat>) {
    private val inUnit = seats.groupBy { it.unit }
    private val people = seats.map { it.person }.toSet()
    private val kids = parentOf.entries.groupBy({ it.value }, { it.key })

    /** [unit] and everything it's inside, nearest first. */
    fun path(unit: String): List<String> = buildList {
        var at: String? = unit
        while (at != null && at !in this) {
            add(at)
            at = parentOf[at]
        }
    }

    /** [unit] and everything inside it. */
    fun under(unit: String): Set<String> {
        val found = linkedSetOf(unit)
        val left = ArrayDeque(found)
        while (left.isNotEmpty()) kids[left.removeFirst()].orEmpty().forEach { if (found.add(it)) left += it }
        return found
    }

    /** Everyone in [unit] or in something inside it. */
    fun peopleUnder(unit: String): Set<String> = under(unit).flatMapTo(linkedSetOf()) { u -> inUnit[u].orEmpty().map { it.person } }

    /**
     * Who [seat] reports to: whoever was set, else the closest role above theirs in their own unit, or in the nearest
     * unit around it that has one. Several when more than one person has that role, so it's between them.
     */
    fun bosses(seat: Seat): List<String> {
        seat.boss?.takeIf { it in people && it != seat.person }?.let { return listOf(it) }
        path(seat.unit).forEach { u ->
            val above = inUnit[u].orEmpty().filter { s ->
                s.person != seat.person && s.rank != null && (seat.rank == null || s.rank < seat.rank)
            }
            val closest = above.maxOfOrNull { it.rank!! } ?: return@forEach
            return above.filter { it.rank == closest }.map { it.person }.distinct()
        }
        return emptyList()
    }

    /** Everyone who reports to [person], or to someone who does. */
    fun below(person: String): Set<String> {
        val reports = seats.flatMap { s -> bosses(s).map { it to s.person } }.groupBy({ it.first }, { it.second })
        val found = linkedSetOf<String>()
        val left = ArrayDeque(listOf(person))
        while (left.isNotEmpty()) reports[left.removeFirst()].orEmpty().forEach { if (it != person && found.add(it)) left += it }
        return found
    }

    /**
     * Everyone under [unit], each under who they report to. Someone in several units is there once, by their most senior
     * seat. Whoever reports to nobody here, or to one of several, starts a line of their own.
     */
    fun rows(unit: String): List<ChartRow> {
        val shown = under(unit)
        val order = compareBy<Seat>({ it.rank ?: Int.MAX_VALUE }, { path(it.unit).size })
        val main = seats.filter { it.unit in shown }.groupBy { it.person }.mapValues { (_, s) -> s.minWith(order) }
        val under = main.values.groupBy { s -> bosses(s).singleOrNull()?.takeIf { it in main } }
        val done = HashSet<String>()
        val rows = ArrayList<ChartRow>()

        fun add(seat: Seat, depth: Int) {
            if (!done.add(seat.person)) return
            rows += ChartRow(seat, depth)
            under[seat.person].orEmpty().sortedWith(order).forEach { add(it, depth + 1) }
        }
        under[null].orEmpty().sortedWith(order).forEach { add(it, 0) }
        // Two people can end up reporting to each other after a role changes; nobody is left out for it.
        main.values.sortedWith(order).forEach { add(it, 0) }
        return rows
    }
}
