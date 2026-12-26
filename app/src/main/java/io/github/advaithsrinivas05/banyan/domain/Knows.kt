package io.github.advaithsrinivas05.banyan.domain

/**
 * Who knows whom. A pair marked as not knowing each other never does. Otherwise two people know each other when
 * they're linked as knowing, share a group in [everyoneKnows], or one knows everyone in a group the other is in.
 *
 * [groupsOf] is each person's own groups (leave out ones that shouldn't count, such as Family); being in a sub-group
 * counts as being in its parent, using [parentOf]. [groupLinks] are person to group, [links] and [apart] person pairs
 * in either order.
 */
class Knows(
    groupsOf: Map<String, Collection<String>>,
    parentOf: Map<String, String>,
    private val everyoneKnows: Set<String>,
    groupLinks: Collection<Pair<String, String>>,
    links: Collection<Pair<String, String>>,
    apart: Collection<Pair<String, String>>
) {
    private val groups = groupsOf.mapValues { (_, gs) ->
        buildSet { gs.forEach { g -> generateSequence(g) { parentOf[it] }.forEach(::add) } }
    }
    private val linkedTo = groupLinks.groupBy({ it.first }, { it.second })
    private val links = links.mapTo(HashSet()) { pair(it.first, it.second) }
    private val apart = apart.mapTo(HashSet()) { pair(it.first, it.second) }

    fun knows(a: String, b: String): Boolean {
        if (a == b || pair(a, b) in apart) return false
        if (pair(a, b) in links) return true
        val ga = groups[a].orEmpty()
        val gb = groups[b].orEmpty()
        return ga.any { it in gb && it in everyoneKnows } ||
            linkedTo[a].orEmpty().any { it in gb } ||
            linkedTo[b].orEmpty().any { it in ga }
    }

    private fun pair(a: String, b: String) = if (a < b) a to b else b to a
}
