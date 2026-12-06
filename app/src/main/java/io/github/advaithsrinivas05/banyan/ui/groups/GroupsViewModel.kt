package io.github.advaithsrinivas05.banyan.ui.groups

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.db.LayoutPosition
import io.github.advaithsrinivas05.banyan.data.db.LayoutPositionDao
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.PersonTag
import io.github.advaithsrinivas05.banyan.data.db.Tag
import io.github.advaithsrinivas05.banyan.data.repo.GroupRepository
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.domain.Point
import io.github.advaithsrinivas05.banyan.domain.layoutGroups
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** A top-level group with everyone in it or in one of its [subs]. */
data class GroupCard(val tag: Tag, val members: List<Person>, val subs: List<Tag>)

/** A soft blob drawn around [members]; [sub] blobs are smaller and sit inside their parent's. */
data class Blob(val tag: Tag, val members: List<String>, val sub: Boolean)

/**
 * The groups map. [positions] are layout spots in units where 1 is the closest two people sit; [saved] are dragged
 * spots that take over from them. [colors] is each person's bubble colour.
 */
data class GroupsMap(
    val meId: String,
    val people: Map<String, Person>,
    val positions: Map<String, Point>,
    val saved: Map<String, Point>,
    val blobs: List<Blob>,
    val colors: Map<String, Int>,
    val groups: List<Tag>,
    val hidden: Set<String>
) {
    fun at(id: String) = saved[id] ?: positions.getValue(id)
}

const val GROUPS_VIEW = "groups"

private class Base(val people: List<Person>, val tags: List<Tag>, val links: List<PersonTag>)

/** Groups listed Family first, then by name. */
internal fun List<Tag>.topLevel() = filter { it.parentTagId == null }.sortedWith(compareBy({ !it.isSystem }, { it.name.lowercase() }))

@HiltViewModel
class GroupsViewModel
@Inject
constructor(
    private val people: PersonRepository,
    private val groups: GroupRepository,
    private val settings: AppSettings,
    private val positionDao: LayoutPositionDao
) : ViewModel() {
    val showMap = settings.groupsMap

    fun setMap(on: Boolean) = settings.setGroupsMap(on)

    private val base = combine(people.people(), groups.all(), people.personTags()) { p, t, l -> Base(p, t, l) }

    val cards =
        base.map { b ->
            val inTag = b.links.groupBy({ it.tagId }, { it.personId })
            b.tags.topLevel().map { t ->
                val subs = b.tags.filter { it.parentTagId == t.id }.sortedBy { it.name.lowercase() }
                val ids = (listOf(t) + subs).flatMap { inTag[it.id].orEmpty() }.toSet()
                GroupCard(t, b.people.filter { it.id in ids }, subs)
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val map =
        combine(base, settings.hiddenGroups, positionDao.observe(GROUPS_VIEW)) { b, hidden, saved ->
            val me = b.people.firstOrNull { it.isMe } ?: return@combine null
            val tagById = b.tags.associateBy { it.id }
            fun shown(t: Tag): Boolean = t.id !in hidden && (t.parentTagId == null || tagById[t.parentTagId]?.let(::shown) == true)
            val visible = b.tags.filter(::shown).associateBy { it.id }
            val parentOf = visible.values.mapNotNull { t -> t.parentTagId?.let { t.id to it } }.toMap()
            val byPerson = b.links.filter { it.tagId in visible }.groupBy({ it.personId }, { it.tagId })
            // The list is in name order, so the layout's sunflowers fill in that order and stay put between runs.
            val groupsOf = b.people.mapNotNull { p -> byPerson[p.id]?.let { p.id to it.toSet() } }.toMap()
            val positions = layoutGroups(me.id, groupsOf, parentOf)
            // A bubble takes the colour of its smallest group, the one that says most about the person.
            val size = groupsOf.values.flatten().groupingBy { it }.eachCount()
            val colors = groupsOf.mapValues { (_, gs) -> visible.getValue(gs.minWith(compareBy({ size[it] }, { it }))).color }
            // You sit in the middle of everyone, so no blob reaches out to you.
            val blobs = visible.values.sortedBy { it.parentTagId != null }.map { t ->
                val ids = if (t.parentTagId == null) {
                    groupsOf.filterValues { gs -> gs.any { it == t.id || parentOf[it] == t.id } }.keys
                } else {
                    groupsOf.filterValues { t.id in it }.keys
                }
                Blob(t, ids.filter { it != me.id }, t.parentTagId != null)
            }.filter { it.members.isNotEmpty() }
            GroupsMap(
                me.id,
                b.people.filter { it.id in positions }.associateBy { it.id },
                positions,
                saved.filter { it.personId in positions }.associate { it.personId to Point(it.x, it.y) },
                blobs,
                colors,
                b.tags.topLevel(),
                hidden
            )
        }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun details(id: String) = people.details(id)

    fun toggle(tagId: String) {
        val h = settings.hiddenGroups.value
        settings.setHiddenGroups(if (tagId in h) h - tagId else h + tagId)
    }

    fun showAll() = settings.setHiddenGroups(emptySet())

    fun move(id: String, at: Point) {
        viewModelScope.launch { positionDao.upsert(LayoutPosition(id, GROUPS_VIEW, at.x, at.y)) }
    }

    fun resetPositions() {
        viewModelScope.launch { positionDao.reset(GROUPS_VIEW) }
    }

    fun create(name: String, color: Int, parentId: String?) {
        viewModelScope.launch { groups.save(Tag(name = name, color = color, parentTagId = parentId)) }
    }
}
