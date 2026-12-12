package io.github.advaithsrinivas05.banyan.domain

import io.github.advaithsrinivas05.banyan.domain.RelationType.CHILD
import io.github.advaithsrinivas05.banyan.domain.RelationType.PARENT
import io.github.advaithsrinivas05.banyan.domain.RelationType.SIBLING
import io.github.advaithsrinivas05.banyan.domain.RelationType.SPOUSE

/** Stands in for a person who is still being added and has no id yet. */
const val NEW_PERSON = ""

/** A link offered alongside a new one; [on] is whether it starts ticked. */
data class Suggestion(val link: Link, val on: Boolean = true)

/**
 * Links that usually follow from "[other] is [type] of [profile]", given the stored [links]. Only birth parents and
 * full siblings are carried over; half and step relations never are.
 */
fun followOnLinks(other: String, profile: String, type: RelationType, links: List<FamilyLink>): List<Suggestion> {
    fun parents(x: String) = links.filter { it.type == PARENT && it.to == x }.map { it.from }
    fun children(x: String) = links.filter { it.type == PARENT && it.from == x }.map { it.to }
    fun linked(a: String, b: String, t: RelationType) =
        links.any { it.type == t && ((it.from == a && it.to == b) || (it.from == b && it.to == a)) }
    fun across(l: FamilyLink, x: String) = if (l.from == x) l.to else l.from
    fun siblings(x: String) = links.filter { it.type == SIBLING && (it.from == x || it.to == x) }.map { across(it, x) }
    fun currentPartners(x: String) = links.filter { it.type == SPOUSE && !it.ex && (it.from == x || it.to == x) }.map { across(it, x) }
    fun sameParents(x: String) = parents(x).toSet().takeIf { it.isNotEmpty() }?.let { ps ->
        ps.flatMap(::children).filter { parents(it).toSet() == ps }
    }.orEmpty()
    fun asSiblings(others: List<String>) = others.distinct()
        .filter { it != other && it != profile && !linked(it, other, SIBLING) }
        .map { Suggestion(Link(other, it, SIBLING)) }

    return when (type) {
        PARENT -> {
            val toSiblings = siblings(profile).filter { other !in parents(it) }.map { Suggestion(Link(other, it, PARENT)) }
            val coParent = (parents(profile) - other).singleOrNull()?.takeUnless { linked(it, other, SPOUSE) }
            toSiblings + listOfNotNull(coParent?.let { Suggestion(Link(it, other, SPOUSE)) })
        }
        CHILD -> {
            val partner = currentPartners(profile).singleOrNull()
            val coParent = partner?.takeIf { it !in parents(other) }?.let { Suggestion(Link(it, other, PARENT)) }
            // Only children of this same couple: a child with another parent would be a half-sibling.
            val brood = setOfNotNull(profile, partner)
            listOfNotNull(coParent) + asSiblings(children(profile).filter { parents(it).toSet() == brood })
        }
        SIBLING -> parents(profile).filter { it !in parents(other) }.map { Suggestion(Link(it, other, PARENT)) } +
            asSiblings(siblings(profile) + sameParents(profile))
        // Their children with no other parent may be step-children, so this one starts unticked.
        SPOUSE -> children(profile).filter { parents(it) == listOf(profile) }.map { Suggestion(Link(other, it, PARENT), on = false) }
        else -> emptyList()
    }.filter { it.link.from != it.link.to }
}
