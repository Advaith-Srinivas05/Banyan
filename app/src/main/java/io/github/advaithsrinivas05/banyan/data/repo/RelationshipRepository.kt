package io.github.advaithsrinivas05.banyan.data.repo

import androidx.room3.withWriteTransaction
import io.github.advaithsrinivas05.banyan.data.db.BanyanDatabase
import io.github.advaithsrinivas05.banyan.data.db.Relationship
import io.github.advaithsrinivas05.banyan.domain.Link
import io.github.advaithsrinivas05.banyan.domain.LinkProblem
import io.github.advaithsrinivas05.banyan.domain.RelationType
import io.github.advaithsrinivas05.banyan.domain.checkLink
import javax.inject.Inject

class RelationshipRepository
@Inject
constructor(private val db: BanyanDatabase) {
    private val dao = db.relationshipDao()

    fun all() = dao.observeAll()

    suspend fun delete(id: String) = dao.delete(id)

    /** Links [a] and [b] as [type], or with [on] false takes that link away. */
    suspend fun set(a: String, b: String, type: RelationType, on: Boolean) {
        if (on) save(Relationship(personA = a, personB = b, type = type)) else dao.deleteBetween(a, b, type)
    }

    /**
     * Adds or edits a relationship, accepting either direction ("A CHILD B" is stored as
     * "B PARENT A"). Returns the problem instead of saving if the link is invalid.
     */
    suspend fun save(r: Relationship): LinkProblem? = db.withWriteTransaction {
        val link = Link(r.personA, r.personB, r.type).canonical()
        val others =
            dao
                .between(r.personA, r.personB)
                .filter { it.id != r.id }
                .map { Link(it.personA, it.personB, it.type) }
        val problem = checkLink(link, others)
        if (problem == null) {
            dao.upsert(r.copy(personA = link.from, personB = link.to, type = link.type))
            // Knowing and not knowing each other replace one another.
            when (link.type) {
                RelationType.KNOWS -> dao.deleteBetween(link.from, link.to, RelationType.NOT_KNOWS)
                RelationType.NOT_KNOWS -> dao.deleteBetween(link.from, link.to, RelationType.KNOWS)
                else -> {}
            }
        }
        problem
    }
}
