package io.github.advaithsrinivas05.banyan.ui.person

import io.github.advaithsrinivas05.banyan.data.db.FAMILY_TAG_ID
import io.github.advaithsrinivas05.banyan.data.db.GroupLink
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.PersonTag
import io.github.advaithsrinivas05.banyan.data.db.Tag
import io.github.advaithsrinivas05.banyan.domain.Knows
import io.github.advaithsrinivas05.banyan.ui.common.displayName

/**
 * How someone is linked through groups (Family aside). [linked]: groups they know everyone in, with how many that is.
 * [people]: everyone in their everyone-knows groups or who knows everyone in one of their groups, with why. [groups]:
 * their other groups, with how many others are in each.
 */
data class GroupConnections(
    val linked: List<Pair<Tag, Int>> = emptyList(),
    val people: List<Pair<Person, String>> = emptyList(),
    val groups: List<Pair<Tag, Int>> = emptyList()
)

/** [skip] is who's already listed as family or knows, so nobody shows twice. [apart] are pairs who don't know each other. */
internal fun groupConnections(
    id: String,
    tags: List<Tag>,
    personTags: List<PersonTag>,
    groupLinks: List<GroupLink>,
    people: Map<String, Person>,
    skip: Set<String>,
    apart: List<Pair<String, String>> = emptyList()
): GroupConnections {
    val byId = tags.associateBy { it.id }
    fun inFamily(t: Tag): Boolean = t.id == FAMILY_TAG_ID || byId[t.parentTagId]?.let(::inFamily) == true
    fun withParents(tagId: String): List<String> = listOf(tagId) + byId[tagId]?.parentTagId?.let(::withParents).orEmpty()
    // A group's people include its sub-groups'.
    val members = HashMap<String, MutableSet<String>>()
    personTags.forEach { pt -> withParents(pt.tagId).forEach { members.getOrPut(it) { mutableSetOf() } += pt.personId } }
    fun others(g: Tag) = (members[g.id].orEmpty() - id).size
    val order = compareBy<Tag> { it.name.lowercase() }
    val mine = personTags.filter { it.personId == id }.flatMap { withParents(it.tagId) }.toSet()
        .mapNotNull { byId[it] }.filterNot(::inFamily).sortedWith(order)
    val knows = Knows(
        personTags.filter { byId[it.tagId]?.let(::inFamily) == false }.groupBy({ it.personId }, { it.tagId }),
        tags.mapNotNull { t -> t.parentTagId?.let { t.id to it } }.toMap(),
        tags.filter { it.everyoneKnows }.map { it.id }.toSet(),
        groupLinks.map { it.personId to it.tagId },
        emptyList(),
        apart
    )
    val why = LinkedHashMap<String, MutableList<String>>()
    fun add(p: String, reason: String) {
        if (p !in skip && p in people && knows.knows(id, p)) why.getOrPut(p) { mutableListOf() } += reason
    }
    mine.filter { it.everyoneKnows }.forEach { g -> members[g.id].orEmpty().forEach { add(it, g.name) } }
    groupLinks.forEach { l -> byId[l.tagId]?.takeIf { it in mine }?.let { add(l.personId, "Knows everyone in ${it.name}") } }
    return GroupConnections(
        groupLinks.filter { it.personId == id }.mapNotNull { byId[it.tagId] }.sortedWith(order).map { it to others(it) },
        why.map { (p, r) -> people.getValue(p) to r.joinToString(", ") }.sortedBy { it.first.displayName.lowercase() },
        mine.filterNot { it.everyoneKnows }.map { it to others(it) }.filter { it.second > 0 }
    )
}
