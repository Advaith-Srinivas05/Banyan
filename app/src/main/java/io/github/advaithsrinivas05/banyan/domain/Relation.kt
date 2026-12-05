package io.github.advaithsrinivas05.banyan.domain

import kotlinx.serialization.Serializable

/**
 * A link reads "from is [type] of to", e.g. `Link(mom, me, PARENT)`.
 *
 * Directed types come in pairs (PARENT/CHILD); only the first of each pair is stored, so
 * "me CHILD mom" and "mom PARENT me" end up as the same row. Symmetric types are stored with
 * the smaller id first for the same reason.
 *
 * Directed types must be declared as adjacent (stored, inverse) pairs before the symmetric ones,
 * and names are persisted, so never rename an entry.
 */
enum class RelationType(val symmetric: Boolean = false) {
    PARENT,
    CHILD,
    STEP_PARENT,
    STEP_CHILD,
    ADOPTIVE_PARENT,
    ADOPTED_CHILD,
    PARENT_IN_LAW,
    CHILD_IN_LAW,
    INTRODUCER,
    INTRODUCED_BY,
    SPOUSE(symmetric = true),
    SIBLING(symmetric = true),
    HALF_SIBLING(symmetric = true),
    STEP_SIBLING(symmetric = true),
    SIBLING_IN_LAW(symmetric = true),
    FRIEND(symmetric = true),
    COLLEAGUE(symmetric = true),
    CLASSMATE(symmetric = true),
    CUSTOM(symmetric = true)
    ;

    val inverse: RelationType
        get() =
            when {
                symmetric -> this
                ordinal % 2 == 0 -> entries[ordinal + 1]
                else -> entries[ordinal - 1]
            }

    val isCanonical: Boolean get() = symmetric || ordinal % 2 == 0

    /** Family links pre-select the Family tag on a person added through them. */
    val isFamily: Boolean get() = this !in setOf(INTRODUCER, INTRODUCED_BY, FRIEND, COLLEAGUE, CLASSMATE, CUSTOM)
}

/** Names are persisted; never rename an entry. */
enum class Sex { MALE, FEMALE }

/** Ex-partners are a SPOUSE link with status EX or DIVORCED. */
enum class RelationStatus { CURRENT, EX, DIVORCED }

@Serializable
data class Link(val from: String, val to: String, val type: RelationType) {
    fun canonical(): Link = when {
        type.symmetric -> if (from <= to) this else Link(to, from, type)
        type.isCanonical -> this
        else -> Link(to, from, type.inverse)
    }
}

enum class LinkProblem { SELF_LINK, DUPLICATE, CONTRADICTION }

/** Checks a new link against existing (canonical) links between the same people. */
fun checkLink(link: Link, existing: List<Link>): LinkProblem? {
    if (link.from == link.to) return LinkProblem.SELF_LINK
    val c = link.canonical()
    // Custom links differ by their label, so several may join the same pair.
    if (c.type != RelationType.CUSTOM && c in existing) return LinkProblem.DUPLICATE
    if (!c.type.symmetric && Link(c.to, c.from, c.type) in existing) return LinkProblem.CONTRADICTION
    return null
}
