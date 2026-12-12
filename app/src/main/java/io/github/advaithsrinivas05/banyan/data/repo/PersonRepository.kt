package io.github.advaithsrinivas05.banyan.data.repo

import io.github.advaithsrinivas05.banyan.data.db.ImportantDate
import io.github.advaithsrinivas05.banyan.data.db.PersonDao
import io.github.advaithsrinivas05.banyan.data.db.PersonDetails
import io.github.advaithsrinivas05.banyan.data.db.Phone
import javax.inject.Inject

class PersonRepository
@Inject
constructor(private val dao: PersonDao) {
    fun people() = dao.observeAll()

    fun me() = dao.observeMe()

    /** People matching [query] in names, nicknames, notes, other details or social handles, optionally within a tag. */
    fun search(query: String, tagId: String? = null) =
        dao.search("%" + query.trim().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%", tagId)

    fun personTags() = dao.observePersonTags()

    fun dates() = dao.observeDates()

    fun details(id: String) = dao.observeDetails(id)

    suspend fun saveDate(date: ImportantDate) = dao.upsertDate(date)

    suspend fun delete(id: String) = dao.delete(id)

    suspend fun setStarred(id: String, starred: Boolean) = dao.setStarred(id, starred)

    suspend fun addPhone(personId: String, number: String) = dao.addPhone(Phone(personId = personId, number = number.trim()))

    /** Saves a new or edited person. A first name, last name or nickname is required. */
    suspend fun save(details: PersonDetails, now: Long = System.currentTimeMillis()) {
        val p = details.person
        require(listOf(p.firstName, p.lastName, p.nicknames).any { !it.isNullOrBlank() }) {
            "A person needs a name or nickname"
        }
        dao.save(details.copy(person = p.copy(createdAt = p.createdAt.takeIf { it > 0 } ?: now, updatedAt = now)))
    }
}
