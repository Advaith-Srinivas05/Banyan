package io.github.advaithsrinivas05.banyan.data.repo

import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.PersonDao
import io.github.advaithsrinivas05.banyan.data.db.Relationship
import io.github.advaithsrinivas05.banyan.domain.Link
import io.github.advaithsrinivas05.banyan.domain.LinkProblem
import io.github.advaithsrinivas05.banyan.domain.NEW_PERSON
import io.github.advaithsrinivas05.banyan.domain.RelationChoice
import io.github.advaithsrinivas05.banyan.domain.Sex
import javax.inject.Inject

/** Saves a connection picked in the add-connection sheet, from a profile or from the tree. */
class ConnectionSaver
@Inject
constructor(private val relationships: RelationshipRepository, private val people: PersonDao) {
    /**
     * Saves "[other] is [choice] of [to]", replacing [existing] when editing, then the ticked follow-on links [also].
     * A [sex] picked with the relation is kept when [other] had none. Returns an error message, or null when saved.
     */
    suspend fun link(
        other: Person,
        to: String,
        choice: RelationChoice,
        sex: Sex? = null,
        also: List<Link> = emptyList(),
        existing: Relationship? = null
    ): String? {
        val r = (existing ?: Relationship(personA = other.id, personB = to, type = choice.type))
            .copy(personA = other.id, personB = to, type = choice.type, status = choice.status)
        val problem = relationships.save(r)
        if (problem == null) {
            if (other.sex == null && sex != null) people.setSex(other.id, sex)
            // Follow-ons were checked against existing links when offered; a clash now just skips that one.
            also.forEach { relationships.save(Relationship(personA = it.from, personB = it.to, type = it.type)) }
        }
        return message(problem)
    }

    /** Links [newId], a person just made from a phone contact, as [choice] of [to]; [NEW_PERSON] in [also] is them. */
    suspend fun linkNew(newId: String, to: String, choice: RelationChoice, also: List<Link>) {
        fun String.orNew() = if (this == NEW_PERSON) newId else this
        // A brand-new person has no other links, so these can't clash.
        relationships.save(Relationship(personA = newId, personB = to, type = choice.type, status = choice.status))
        also.forEach { relationships.save(Relationship(personA = it.from.orNew(), personB = it.to.orNew(), type = it.type)) }
    }

    private fun message(problem: LinkProblem?) = when (problem) {
        null -> null
        LinkProblem.DUPLICATE -> "They're already linked this way."
        LinkProblem.CONTRADICTION -> "They're already linked the other way round."
        LinkProblem.SELF_LINK -> "A person can't be linked to themselves."
    }
}
