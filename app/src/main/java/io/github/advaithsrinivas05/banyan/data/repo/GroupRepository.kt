package io.github.advaithsrinivas05.banyan.data.repo

import androidx.room3.withWriteTransaction
import io.github.advaithsrinivas05.banyan.data.db.BanyanDatabase
import io.github.advaithsrinivas05.banyan.data.db.GroupLink
import io.github.advaithsrinivas05.banyan.data.db.PersonTag
import io.github.advaithsrinivas05.banyan.data.db.Tag
import javax.inject.Inject

/** Groups are tags: being in a group means having its tag. */
class GroupRepository
@Inject
constructor(private val db: BanyanDatabase) {
    private val dao = db.tagDao()

    fun all() = dao.observeAll()

    suspend fun save(tag: Tag) = dao.upsert(tag)

    suspend fun addMembers(tagId: String, people: Collection<String>) = dao.addMembers(people.map { PersonTag(it, tagId) })

    suspend fun removeMember(tagId: String, personId: String) = dao.removeMember(personId, tagId)

    fun groupLinks() = dao.observeGroupLinks()

    suspend fun linkToGroup(personId: String, tagId: String) = dao.addGroupLink(GroupLink(personId, tagId))

    suspend fun unlinkFromGroup(personId: String, tagId: String) = dao.removeGroupLink(personId, tagId)

    /** Deletes a group. Its sub-groups go with it unless [keepSubGroups], which makes them groups of their own. */
    suspend fun delete(id: String, keepSubGroups: Boolean) = db.withWriteTransaction {
        if (keepSubGroups) dao.promoteChildren(id)
        dao.delete(id)
    }
}
