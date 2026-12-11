package io.github.advaithsrinivas05.banyan.data.db

import androidx.room3.Dao
import androidx.room3.Embedded
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Relation
import androidx.room3.Transaction
import androidx.room3.Upsert
import io.github.advaithsrinivas05.banyan.domain.RelationType
import kotlinx.coroutines.flow.Flow

/** A person with every multi-value field; saved and loaded as one unit by the edit form. */
data class PersonDetails(
    @Embedded val person: Person,
    @Relation(entity = Phone::class, parentColumns = ["id"], entityColumns = ["personId"])
    val phones: List<Phone> = emptyList(),
    @Relation(entity = Email::class, parentColumns = ["id"], entityColumns = ["personId"])
    val emails: List<Email> = emptyList(),
    @Relation(entity = Address::class, parentColumns = ["id"], entityColumns = ["personId"])
    val addresses: List<Address> = emptyList(),
    @Relation(entity = SocialHandle::class, parentColumns = ["id"], entityColumns = ["personId"])
    val handles: List<SocialHandle> = emptyList(),
    @Relation(entity = ImportantDate::class, parentColumns = ["id"], entityColumns = ["personId"])
    val dates: List<ImportantDate> = emptyList(),
    @Relation(entity = CustomField::class, parentColumns = ["id"], entityColumns = ["personId"])
    val customFields: List<CustomField> = emptyList(),
    @Relation(entity = PersonTag::class, parentColumns = ["id"], entityColumns = ["personId"])
    val tags: List<PersonTag> = emptyList()
)

@Dao
abstract class PersonDao {
    @Query("SELECT * FROM person ORDER BY COALESCE(firstName, nicknames, lastName) COLLATE NOCASE")
    abstract fun observeAll(): Flow<List<Person>>

    @Query("SELECT * FROM person WHERE isMe = 1")
    abstract fun observeMe(): Flow<Person?>

    /** [like] is a LIKE pattern escaped with backslash; a [tagId] filter includes its sub-tags. */
    @Query(
        """
        SELECT * FROM person WHERE
            (:like = '%%' OR id IN (
                SELECT id FROM person
                WHERE COALESCE(firstName, '') || ' ' || COALESCE(lastName, '') LIKE :like ESCAPE '\'
                    OR nicknames LIKE :like ESCAPE '\' OR notes LIKE :like ESCAPE '\'
                UNION SELECT personId FROM custom_field WHERE label LIKE :like ESCAPE '\' OR value LIKE :like ESCAPE '\'
                UNION SELECT personId FROM social_handle WHERE handle LIKE :like ESCAPE '\'
            ))
            AND (:tagId IS NULL OR id IN (
                SELECT personId FROM person_tag
                WHERE tagId = :tagId OR tagId IN (SELECT id FROM tag WHERE parentTagId = :tagId)
            ))
        ORDER BY COALESCE(firstName, nicknames, lastName) COLLATE NOCASE
        """
    )
    abstract fun search(like: String, tagId: String?): Flow<List<Person>>

    @Query("SELECT * FROM person_tag")
    abstract fun observePersonTags(): Flow<List<PersonTag>>

    @Query("SELECT * FROM important_date")
    abstract fun observeDates(): Flow<List<ImportantDate>>

    @Transaction
    @Query("SELECT * FROM person WHERE id = :id")
    abstract fun observeDetails(id: String): Flow<PersonDetails?>

    @Query("DELETE FROM person WHERE id = :id")
    abstract suspend fun delete(id: String)

    /** Replaces the person and all their field rows. Saving someone as "me" unsets the previous one. */
    @Transaction
    open suspend fun save(d: PersonDetails) {
        val id = d.person.id
        if (d.person.isMe) clearMe()
        // Upsert, not REPLACE: REPLACE deletes the row first, which would cascade to relationships.
        upsert(d.person)
        deletePhones(id)
        deleteEmails(id)
        deleteAddresses(id)
        deleteHandles(id)
        deleteDates(id)
        deleteCustomFields(id)
        deleteTags(id)
        insert(d.phones, d.emails, d.addresses, d.handles, d.dates, d.customFields, d.tags)
    }

    @Insert
    abstract suspend fun addPhone(phone: Phone)

    @Query("DELETE FROM person")
    abstract suspend fun deleteAll()

    @Query("UPDATE person SET isMe = 0 WHERE isMe = 1")
    protected abstract suspend fun clearMe()

    @Upsert
    protected abstract suspend fun upsert(person: Person)

    @Upsert
    abstract suspend fun upsertDate(date: ImportantDate)

    @Insert
    protected abstract suspend fun insert(
        phones: List<Phone>,
        emails: List<Email>,
        addresses: List<Address>,
        handles: List<SocialHandle>,
        dates: List<ImportantDate>,
        customFields: List<CustomField>,
        tags: List<PersonTag>
    )

    @Query("DELETE FROM phone WHERE personId = :id")
    protected abstract suspend fun deletePhones(id: String)

    @Query("DELETE FROM email WHERE personId = :id")
    protected abstract suspend fun deleteEmails(id: String)

    @Query("DELETE FROM address WHERE personId = :id")
    protected abstract suspend fun deleteAddresses(id: String)

    @Query("DELETE FROM social_handle WHERE personId = :id")
    protected abstract suspend fun deleteHandles(id: String)

    @Query("DELETE FROM important_date WHERE personId = :id")
    protected abstract suspend fun deleteDates(id: String)

    @Query("DELETE FROM custom_field WHERE personId = :id")
    protected abstract suspend fun deleteCustomFields(id: String)

    @Query("DELETE FROM person_tag WHERE personId = :id")
    protected abstract suspend fun deleteTags(id: String)
}

@Dao
interface RelationshipDao {
    @Query("SELECT * FROM relationship")
    fun observeAll(): Flow<List<Relationship>>

    @Query("SELECT * FROM relationship WHERE personA = :id OR personB = :id")
    fun observeFor(id: String): Flow<List<Relationship>>

    @Query("SELECT * FROM relationship WHERE (personA = :a AND personB = :b) OR (personA = :b AND personB = :a)")
    suspend fun between(a: String, b: String): List<Relationship>

    @Upsert
    suspend fun upsert(relationship: Relationship)

    @Query("DELETE FROM relationship WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM relationship WHERE type = :type AND ((personA = :a AND personB = :b) OR (personA = :b AND personB = :a))")
    suspend fun deleteBetween(a: String, b: String, type: RelationType)
}

@Dao
interface TagDao {
    @Query("SELECT * FROM tag ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<Tag>>

    @Upsert
    suspend fun upsert(tag: Tag)

    @Query("DELETE FROM tag WHERE id = :id AND isSystem = 0")
    suspend fun delete(id: String)

    @Query("DELETE FROM tag WHERE isSystem = 0")
    suspend fun deleteCustom()

    /** Makes [id]'s sub-tags top-level tags. */
    @Query("UPDATE tag SET parentTagId = NULL WHERE parentTagId = :id")
    suspend fun promoteChildren(id: String)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addMembers(rows: List<PersonTag>)

    @Query("DELETE FROM person_tag WHERE personId = :personId AND tagId = :tagId")
    suspend fun removeMember(personId: String, tagId: String)

    @Query("SELECT * FROM group_link")
    fun observeGroupLinks(): Flow<List<GroupLink>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addGroupLink(link: GroupLink)

    @Query("DELETE FROM group_link WHERE personId = :personId AND tagId = :tagId")
    suspend fun removeGroupLink(personId: String, tagId: String)
}

/** When someone was last talked to. */
data class LastContact(val personId: String, val at: Long)

@Dao
interface InteractionDao {
    @Query("SELECT * FROM interaction WHERE personId = :personId ORDER BY timestamp DESC")
    fun observeFor(personId: String): Flow<List<Interaction>>

    /** Notes aren't catch-ups, so they don't count. */
    @Query("SELECT personId, MAX(timestamp) AS at FROM interaction WHERE type != 'NOTE' GROUP BY personId")
    fun observeLastContacts(): Flow<List<LastContact>>

    @Upsert
    suspend fun upsert(interaction: Interaction)

    @Query("DELETE FROM interaction WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface NudgeRuleDao {
    @Query("SELECT * FROM nudge_rule")
    fun observeAll(): Flow<List<NudgeRule>>

    @Query("SELECT * FROM nudge_rule WHERE personId = :id")
    suspend fun forPerson(id: String): NudgeRule?

    @Query("SELECT * FROM nudge_rule WHERE tagId = :id")
    suspend fun forTag(id: String): NudgeRule?

    @Upsert
    suspend fun upsert(rule: NudgeRule)

    @Query("DELETE FROM nudge_rule WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface ContactLinkDao {
    @Query("SELECT * FROM contact_link")
    fun observeAll(): Flow<List<ContactLink>>

    @Upsert
    suspend fun upsert(link: ContactLink)

    @Query("DELETE FROM contact_link WHERE personId = :personId AND lookupKey = :lookupKey")
    suspend fun delete(personId: String, lookupKey: String)
}

@Dao
interface LayoutPositionDao {
    @Query("SELECT * FROM layout_position WHERE viewId = :viewId")
    fun observe(viewId: String): Flow<List<LayoutPosition>>

    @Upsert
    suspend fun upsert(position: LayoutPosition)

    @Query("DELETE FROM layout_position WHERE viewId = :viewId")
    suspend fun reset(viewId: String)
}
