package io.github.advaithsrinivas05.banyan.domain

import io.github.advaithsrinivas05.banyan.domain.RelationType.ADOPTIVE_PARENT
import io.github.advaithsrinivas05.banyan.domain.RelationType.PARENT
import io.github.advaithsrinivas05.banyan.domain.RelationType.PARENT_IN_LAW
import io.github.advaithsrinivas05.banyan.domain.RelationType.SPOUSE
import io.github.advaithsrinivas05.banyan.domain.RelationType.STEP_PARENT

/** Which side of a person is folded away in the tree. */
enum class Fold { UP, DOWN }

internal val parentTypes = setOf(PARENT, ADOPTIVE_PARENT, STEP_PARENT)

private class Kin(links: List<FamilyLink>) {
    val parents = HashMap<String, MutableSet<String>>()
    val children = HashMap<String, MutableSet<String>>()
    val partners = HashMap<String, MutableSet<String>>()
    val inLawParents = HashMap<String, MutableSet<String>>()

    init {
        for (l in links) {
            when (l.type) {
                in parentTypes -> {
                    parents.getOrPut(l.to) { HashSet() } += l.from
                    children.getOrPut(l.from) { HashSet() } += l.to
                }
                SPOUSE -> {
                    partners.getOrPut(l.from) { HashSet() } += l.to
                    partners.getOrPut(l.to) { HashSet() } += l.from
                }
                PARENT_IN_LAW -> inLawParents.getOrPut(l.to) { HashSet() } += l.from
                else -> Unit
            }
        }
    }

    fun line(start: String, next: Map<String, Set<String>>): Set<String> {
        val seen = HashSet<String>()
        val queue = ArrayDeque(next[start].orEmpty())
        while (queue.isNotEmpty()) {
            val p = queue.removeFirst()
            if (seen.add(p)) queue += next[p].orEmpty()
        }
        return seen
    }
}

/**
 * What folding a person takes out of the tree's input. UP: their parents, including a partner's in-law link that
 * stands for them. DOWN: their own and their partners' children. [root] and the root's own line (ancestors for
 * DOWN, descendants for UP, and partners) always stay. Build once per tree; [cut] is then cheap.
 */
class FoldCutter(links: List<FamilyLink>, root: String) {
    private val kin = Kin(links)
    private val keep = kin.partners[root].orEmpty() + root
    private val ancestors = kin.line(root, kin.parents)
    private val descendants = kin.line(root, kin.children)

    fun cut(person: String, fold: Fold): Set<String> = when (fold) {
        Fold.UP -> {
            val cut = kin.parents[person].orEmpty() + kin.partners[person].orEmpty().flatMap { kin.inLawParents[it].orEmpty() }
            cut - keep - descendants
        }
        Fold.DOWN -> {
            val cut = (kin.partners[person].orEmpty() + person).flatMap { kin.children[it].orEmpty() }.toSet()
            cut - keep - ancestors
        }
    }
}

/** [person], everyone descended from them, and the partners of all of those. */
fun descendantsOf(person: String, links: List<FamilyLink>): Set<String> {
    val kin = Kin(links)
    val out = linkedSetOf(person)
    val queue = ArrayDeque(listOf(person))
    while (queue.isNotEmpty()) {
        val p = queue.removeFirst()
        for (q in kin.children[p].orEmpty() + kin.partners[p].orEmpty()) if (out.add(q)) queue += q
    }
    return out
}
