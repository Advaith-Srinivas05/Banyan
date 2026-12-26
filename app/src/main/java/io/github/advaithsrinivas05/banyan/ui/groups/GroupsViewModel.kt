package io.github.advaithsrinivas05.banyan.ui.groups

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.db.FAMILY_TAG_ID
import io.github.advaithsrinivas05.banyan.data.db.GroupLink
import io.github.advaithsrinivas05.banyan.data.db.OrgUnit
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.PersonTag
import io.github.advaithsrinivas05.banyan.data.db.Relationship
import io.github.advaithsrinivas05.banyan.data.db.Tag
import io.github.advaithsrinivas05.banyan.data.repo.GroupRepository
import io.github.advaithsrinivas05.banyan.data.repo.OrgRepository
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.data.repo.RelationshipRepository
import io.github.advaithsrinivas05.banyan.domain.Knows
import io.github.advaithsrinivas05.banyan.domain.RelationType
import io.github.advaithsrinivas05.banyan.domain.VennLayout
import io.github.advaithsrinivas05.banyan.domain.layoutVenn
import io.github.advaithsrinivas05.banyan.ui.people.PersonRow
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** A top-level group with everyone in it or in one of its [subs]. */
data class GroupCard(val tag: Tag, val members: List<Person>, val subs: List<Tag>)

/** An organisation with everyone anywhere in it, and the [units] right inside it. */
data class OrgCard(val org: OrgUnit, val members: List<Person>, val units: List<OrgUnit>)

/** An organisation or a unit as the search lists it, with what it's inside in [within]. */
data class OrgHit(val unit: OrgUnit, val count: Int, val within: String?)

/** A group as the search lists it: [count] covers its sub-groups, [parent] is the group it's in. */
data class GroupHit(val tag: Tag, val count: Int, val parent: String?)

/** What the Groups search looks through: every group, everyone in one, and every organisation and unit. */
data class GroupsIndex(val groups: List<GroupHit>, val people: List<PersonRow>, val orgs: List<OrgHit> = emptyList())

/**
 * The groups map. [people] is everyone by id, seated or not, so people leaving the map can fade out. [groupsOf] is
 * each seated person's groups as drawn, biggest first; [colors] is the bubble colour of people in one group (or one
 * group and its sub-group), others stay neutral. [knows] and [groupLinks] are the links drag-to-link toggles. [focus] is the person whose groups are shown alone, [also] the
 * people they know outside those groups.
 */
data class GroupsMap(
    val people: Map<String, Person>,
    val layout: VennLayout,
    val tags: Map<String, Tag>,
    val groupsOf: Map<String, List<String>>,
    val colors: Map<String, Int>,
    val knows: Set<Pair<String, String>>,
    val groupLinks: Set<Pair<String, String>>,
    val familyIds: Set<String>,
    val family: Tag?,
    val hidden: Set<String>,
    val focus: String? = null,
    val also: List<String> = emptyList()
)

internal class Base(
    val people: List<Person>,
    val tags: List<Tag>,
    val links: List<PersonTag>,
    val relationships: List<Relationship>,
    val groupLinks: List<GroupLink>
)

/** Every group in the order they're listed everywhere: Family, then the biggest, each followed by its sub-groups by name. */
internal fun groupOrder(tags: List<Tag>, links: List<PersonTag>): List<Tag> {
    val inTag = links.groupBy({ it.tagId }, { it.personId })
    val subs = tags.groupBy { it.parentTagId }

    fun family(t: Tag): List<Tag> = listOf(t) + subs[t.id].orEmpty().sortedBy { it.name.lowercase() }.flatMap(::family)
    val families = tags.filter { it.parentTagId == null }.sortedBy { it.name.lowercase() }.map(::family)
    val size = families.associate { f -> f.first().id to f.flatMap { inTag[it.id].orEmpty() }.distinct().size }
    return families.sortedWith(compareBy({ !it.first().isSystem }, { -size.getValue(it.first().id) })).flatten()
}

internal fun groupsIndex(b: Base): GroupsIndex {
    val order = groupOrder(b.tags, b.links)
    val byId = order.associateBy { it.id }
    val subs = order.groupBy { it.parentTagId }
    val inTag = b.links.groupBy({ it.tagId }, { it.personId })
    val tagsOf = b.links.groupBy({ it.personId }, { it.tagId })

    fun members(t: Tag): Set<String> = inTag[t.id].orEmpty().toSet() + subs[t.id].orEmpty().flatMap(::members)
    return GroupsIndex(
        order.map { GroupHit(it, members(it).size, byId[it.parentTagId]?.name) },
        b.people.mapNotNull { p -> tagsOf[p.id]?.let { mine -> PersonRow(p, order.filter { it.id in mine }) } }
    )
}

@HiltViewModel
class GroupsViewModel
@Inject
constructor(
    private val people: PersonRepository,
    private val groups: GroupRepository,
    private val relationships: RelationshipRepository,
    private val settings: AppSettings,
    private val organisations: OrgRepository
) : ViewModel() {
    private companion object {
        /** The cards as last shown, so the tab opens filled in instead of filling mid-fade. */
        @Volatile
        var lastCards: List<GroupCard>? = null
    }

    val showMap = settings.groupsMap

    fun setMap(on: Boolean) = settings.setGroupsMap(on)

    private val base =
        combine(people.people(), groups.all(), people.personTags(), relationships.all(), groups.groupLinks()) { p, t, l, r, g ->
            Base(p, t, l, r, g)
        }

    val cards =
        base.map { b ->
            val inTag = b.links.groupBy({ it.tagId }, { it.personId })
            groupOrder(b.tags, b.links).filter { it.parentTagId == null }.map { t ->
                val subs = b.tags.filter { it.parentTagId == t.id }.sortedBy { it.name.lowercase() }
                val ids = (listOf(t) + subs).flatMap { inTag[it.id].orEmpty() }.toSet()
                GroupCard(t, b.people.filter { it.id in ids }, subs)
            }
        }.onEach { lastCards = it }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), lastCards)

    val index =
        combine(base, organisations.all()) { b, o ->
            groupsIndex(b).copy(
                orgs = o.units.map { u ->
                    val within = o.path(u.id).dropLast(1).joinToString(" › ") { it.name }.ifEmpty { null }
                    OrgHit(u, o.chart(u.id).peopleUnder(u.id).size, within)
                }
            )
        }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GroupsIndex(emptyList(), emptyList()))

    val orgs = combine(organisations.all(), people.people()) { o, all ->
        o.units.filter { it.parentId == null }.map { org ->
            val ids = o.chart(org.id).peopleUnder(org.id)
            OrgCard(org, all.filter { it.id in ids }, o.units.filter { it.parentId == org.id })
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Saves a new organisation, then opens it with [then]. */
    fun createOrg(name: String, kind: String, color: Int, then: (String) -> Unit) {
        val org = OrgUnit(name = name, kind = kind, color = color)
        viewModelScope.launch {
            organisations.create(org)
            then(org.id)
        }
    }

    private val focused = MutableStateFlow<String?>(null)

    /** Shows only [id]'s groups, or every group again when null. */
    fun focus(id: String?) {
        focused.value = id
    }

    val map =
        combine(base, settings.hiddenGroups, focused) { b, hidden, f -> groupsMap(b, hidden, f) }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun details(id: String) = people.details(id)

    fun toggle(tagId: String) {
        val h = settings.hiddenGroups.value
        settings.setHiddenGroups(if (tagId in h) h - tagId else h + tagId)
    }

    fun showAll() = settings.setHiddenGroups(emptySet())

    val linkHintSeen = settings.linkHintSeen

    fun dismissLinkHint() = settings.setLinkHintSeen()

    /** Links or unlinks two people as knowing each other. */
    fun setKnows(a: String, b: String, on: Boolean) {
        viewModelScope.launch { relationships.set(a, b, RelationType.KNOWS, on) }
    }

    /** Marks [a] and [b] as not knowing each other, or undoes that. */
    fun setApart(a: String, b: String, on: Boolean) {
        viewModelScope.launch { relationships.set(a, b, RelationType.NOT_KNOWS, on) }
    }

    /** Marks [personId] as knowing everyone in [tagId], or not. */
    fun setGroupLink(personId: String, tagId: String, on: Boolean) {
        viewModelScope.launch { if (on) groups.linkToGroup(personId, tagId) else groups.unlinkFromGroup(personId, tagId) }
    }

    /** Saves a new group and returns its id. */
    fun create(name: String, color: Int, parentId: String?): String {
        val tag = Tag(name = name, color = color, parentTagId = parentId)
        viewModelScope.launch { groups.save(tag) }
        return tag.id
    }
}

/**
 * Builds the map from the data: groups not [hidden] and not Family, sub-groups nested one level (deeper ones count as
 * their level-one ancestor), Me left out. With a [focus] who's on the map, only their groups and the people they know.
 */
internal fun groupsMap(b: Base, hidden: Set<String>, focus: String?): GroupsMap {
    val tagById = b.tags.associateBy { it.id }
    fun inFamily(t: Tag): Boolean = t.id == FAMILY_TAG_ID || tagById[t.parentTagId]?.let(::inFamily) == true
    fun shown(t: Tag): Boolean = t.id !in hidden && (t.parentTagId == null || tagById[t.parentTagId]?.let(::shown) == true)
    fun drawn(t: Tag): Tag = tagById[t.parentTagId]?.let { p -> if (p.parentTagId == null) t else drawn(p) } ?: t
    val visible = b.tags.filter { shown(it) && !inFamily(it) }.associateBy { it.id }
    val byName = compareBy<Tag> { it.name.lowercase() }
    val parentOf = visible.values.mapNotNull { t -> t.parentTagId?.takeIf { tagById[it]?.parentTagId == null }?.let { t.id to it } }.toMap()
    val me = b.people.firstOrNull { it.isMe }?.id
    val byPerson = b.links.filter {
        it.tagId in visible && it.personId != me
    }.groupBy({ it.personId }, { drawn(visible.getValue(it.tagId)) })
    // A sub-group's members count in its parent too, as they do on the cards.
    val size = byPerson.values.flatMap { gs -> gs.flatMap { listOfNotNull(it.id, parentOf[it.id]) }.distinct() }
        .groupingBy { it }.eachCount()
    // The list is in name order, so the layout is the same for the same people. Biggest group first: it has the most
    // room for someone who has to be tethered.
    val groupsOf = b.people.mapNotNull { p ->
        val gs = byPerson[p.id]?.distinct() ?: return@mapNotNull null
        p.id to gs.sortedWith(compareByDescending<Tag> { size[it.id] }.then(byName)).map { it.id }
    }.toMap()
    val names = visible.values.filter { drawn(it) == it }.sortedWith(byName).associate { it.id to it.name }
    val pairs = { type: RelationType -> b.relationships.filter { it.type == type }.map { it.personA to it.personB } }
    val f = focus?.takeIf { it in groupsOf }
    var also = emptyList<String>()
    val layout = if (f == null) {
        layoutVenn(names, parentOf, groupsOf)
    } else {
        val knows = Knows(
            groupsOf,
            parentOf,
            visible.values.filter { it.everyoneKnows }.map { drawn(it).id }.toSet(),
            b.groupLinks.mapNotNull { l -> visible[l.tagId]?.let { l.personId to drawn(it).id } },
            pairs(RelationType.KNOWS),
            pairs(RelationType.NOT_KNOWS)
        )
        val known = b.people.filter { !it.isMe && knows.knows(f, it.id) }.map { it.id }.toSet()
        val tops = groupsOf.getValue(f).map { parentOf[it] ?: it }.toSet()
        also = b.people.filter { p -> p.id in known && groupsOf[p.id].orEmpty().none { (parentOf[it] ?: it) in tops } }.map { it.id }
        layoutVenn(names, parentOf, groupsOf.filterKeys { it == f || (it in known && it !in also) }, f, also)
    }
    val familyIds = if (FAMILY_TAG_ID in hidden) {
        emptySet()
    } else {
        b.links.filter { tagById[it.tagId]?.let(::inFamily) == true }.map { it.personId }.toSet()
    }
    return GroupsMap(
        b.people.associateBy { it.id },
        layout,
        visible.filterKeys { it in names },
        groupsOf,
        // A bubble takes a group's colour only when that names one group; a sub-group names it over its parent.
        groupsOf.mapNotNull { (id, gs) -> gs.singleOrNull { g -> gs.none { parentOf[it] == g } }?.let { id to visible.getValue(it).color } }
            .toMap(),
        pairs(RelationType.KNOWS).toSet(),
        b.groupLinks.map { it.personId to it.tagId }.toSet(),
        familyIds,
        tagById[FAMILY_TAG_ID],
        hidden,
        f,
        also
    )
}
