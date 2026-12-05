package io.github.advaithsrinivas05.banyan.ui.tree

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.TagDao
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.data.repo.RelationshipRepository
import io.github.advaithsrinivas05.banyan.domain.FamilyLayout
import io.github.advaithsrinivas05.banyan.domain.FamilyLink
import io.github.advaithsrinivas05.banyan.domain.RelationStatus
import io.github.advaithsrinivas05.banyan.domain.layoutFamily
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

/** A bubble: [color] is the person's first tag colour (ARGB), or null for the theme default. */
data class TreeNode(val person: Person, val label: String, val color: Int?)

data class TreeState(val nodes: Map<String, TreeNode>, val layout: FamilyLayout, val meId: String)

/** Nickname first (the first one when several are listed), else first name, else whatever name there is. */
fun treeLabel(p: Person): String = p.nicknames?.split(',')?.firstOrNull()?.trim()?.takeIf { it.isNotEmpty() }
    ?: p.firstName?.takeIf { it.isNotBlank() }
    ?: p.lastName.orEmpty()

@HiltViewModel
class TreeViewModel
@Inject
constructor(people: PersonRepository, relationships: RelationshipRepository, tagDao: TagDao) : ViewModel() {
    /** Null while loading or before the user's own profile exists. */
    val state =
        combine(
            people.people(),
            relationships.all(),
            people.personTags(),
            tagDao.observeAll(),
            people.birthdays()
        ) { all, links, personTags, tags, birthdays ->
            val me = all.firstOrNull { it.isMe } ?: return@combine null
            val born = birthdays.associate { it.personId to ((it.year ?: 9999) * 10_000 + it.month * 100 + it.day) }
            // Siblings read oldest first; people without a birthday keep the list's name order after them.
            val ordered = all.sortedBy { born[it.id] ?: Int.MAX_VALUE }
            val layout =
                layoutFamily(
                    me.id,
                    ordered.map { it.id },
                    links.map { r ->
                        FamilyLink(r.personA, r.personB, r.type, ex = r.status == RelationStatus.EX || r.status == RelationStatus.DIVORCED)
                    }
                )
            val colorOf = tags.associate { it.id to it.color }
            val firstTag = personTags.groupBy({ it.personId }, { colorOf[it.tagId] })
            val byId = all.associateBy { it.id }
            TreeState(
                layout.x.keys.associateWith { id ->
                    val p = byId.getValue(id)
                    TreeNode(p, treeLabel(p), firstTag[id]?.firstNotNullOfOrNull { it })
                },
                layout,
                me.id
            )
        }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
