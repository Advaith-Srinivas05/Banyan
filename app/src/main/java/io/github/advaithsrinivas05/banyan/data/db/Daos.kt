package io.github.advaithsrinivas05.banyan.data.db

import androidx.room3.Dao
import androidx.room3.Embedded
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Relation
import androidx.room3.Transaction
import androidx.room3.Upsert
import io.github.advaithsrinivas05.banyan.domain.DateType
import io.github.advaithsrinivas05.banyan.domain.RelationType
import io.github.advaithsrinivas05.banyan.domain.Sex
import io.github.advaithsrinivas05.banyan.domain.YearlyDay
import io.github.advaithsrinivas05.banyan.domain.numberKey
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

    @Query("UPDATE person SET sex = :sex WHERE id = :id")
    abstract suspend fun setSex(id: String, sex: Sex)

    @Query("UPDATE person SET starred = :starred WHERE id = :id")
    abstract suspend fun setStarred(id: String, starred: Boolean)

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

    /** Notes aren't catch-ups and unanswered calls aren't talking, so they don't count. Matches [Interaction.talked]. */
    @Query(
        "SELECT personId, MAX(timestamp) AS at FROM interaction " +
            "WHERE type != 'NOTE' AND NOT (type = 'CALL' AND COALESCE(durationSec, 1) = 0) GROUP BY personId"
    )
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

    @Query("SELECT * FROM contact_link")
    suspend fun all(): List<ContactLink>

    @Upsert
    suspend fun upsert(link: ContactLink)

    @Upsert
    suspend fun upsert(links: List<ContactLink>)

    @Query("DELETE FROM contact_link WHERE personId = :personId AND lookupKey = :lookupKey")
    suspend fun delete(personId: String, lookupKey: String)
}

@Dao
abstract class LayoutPositionDao {
    @Query("SELECT * FROM layout_position WHERE viewId = :viewId")
    abstract fun observe(viewId: String): Flow<List<LayoutPosition>>

    @Upsert
    abstract suspend fun upsert(position: LayoutPosition)

    @Query("DELETE FROM layout_position WHERE viewId = :viewId AND personId IN (:ids)")
    abstract suspend fun delete(viewId: String, ids: Collection<String>)

    /** Swaps the spots of [ids] for [position] in one go, so watchers never see them with no spot in between. */
    @Transaction
    open suspend fun replace(viewId: String, ids: Collection<String>, position: LayoutPosition) {
        delete(viewId, ids)
        upsert(position)
    }
}

/** A phone-read entry as stored, to tell new and changed ones apart. */
data class ImportedRow(val id: String, val timestamp: Long, val direction: String?)

/** Storage for what is read from the phone: synced contact copies, call and text entries, calendar matches. */
@Dao
abstract class PhoneSyncDao {
    /**
     * Makes [personId]'s copy of contact [key] match its current [phones], [emails] and [birthday]. Values the person
     * already has in Banyan are skipped. A synced birthday keeps its id, so its reminder settings stay.
     */
    @Transaction
    open suspend fun syncContact(
        personId: String,
        key: String,
        phones: List<Pair<String, String?>>,
        emails: List<Pair<String, String?>>,
        birthday: YearlyDay?
    ) {
        deletePhones(personId, key)
        deleteEmails(personId, key)
        val ownNumbers = phonesOf(personId).mapNotNull { numberKey(it.number) }.toMutableSet()
        insertPhones(
            phones.filter { (n, _) -> numberKey(n)?.let(ownNumbers::add) ?: true }
                .map { (n, label) -> Phone(personId = personId, number = n, label = label, contactKey = key) }
        )
        val ownEmails = emailsOf(personId).map { it.address.lowercase() }.toMutableSet()
        insertEmails(
            emails.filter { (a, _) -> ownEmails.add(a.lowercase()) }
                .map { (a, label) -> Email(personId = personId, address = a, label = label, contactKey = key) }
        )
        val dates = birthdaysOf(personId)
        val synced = dates.firstOrNull { it.contactKey == key }
        val ownBirthday = dates.any { it.contactKey == null }
        when {
            birthday == null || ownBirthday -> synced?.let { deleteDate(it.id) }
            synced == null -> insertDate(
                ImportantDate(
                    personId = personId,
                    type = DateType.BIRTHDAY,
                    day = birthday.day,
                    month = birthday.month,
                    year = birthday.year,
                    contactKey = key
                )
            )
            else -> insertDate(synced.copy(day = birthday.day, month = birthday.month, year = birthday.year))
        }
    }

    /** Turns the copy of contact [key] (every contact when null) into plain Banyan data. */
    @Transaction
    open suspend fun detach(key: String?) {
        detachPhones(key)
        detachEmails(key)
        detachDates(key)
        detachPhotos(key)
    }

    @Query("SELECT * FROM phone WHERE personId = :personId")
    abstract suspend fun phonesOf(personId: String): List<Phone>

    @Query("SELECT * FROM email WHERE personId = :personId")
    protected abstract suspend fun emailsOf(personId: String): List<Email>

    @Query("SELECT * FROM important_date WHERE personId = :personId AND type = 'BIRTHDAY'")
    protected abstract suspend fun birthdaysOf(personId: String): List<ImportantDate>

    @Query("DELETE FROM phone WHERE personId = :personId AND contactKey = :key")
    protected abstract suspend fun deletePhones(personId: String, key: String)

    @Query("DELETE FROM email WHERE personId = :personId AND contactKey = :key")
    protected abstract suspend fun deleteEmails(personId: String, key: String)

    @Query("DELETE FROM important_date WHERE id = :id")
    abstract suspend fun deleteDate(id: String)

    @Insert
    protected abstract suspend fun insertPhones(rows: List<Phone>)

    @Insert
    protected abstract suspend fun insertEmails(rows: List<Email>)

    @Upsert
    abstract suspend fun insertDate(date: ImportantDate)

    @Query("UPDATE phone SET contactKey = NULL WHERE contactKey = :key OR (:key IS NULL AND contactKey IS NOT NULL)")
    protected abstract suspend fun detachPhones(key: String?)

    @Query("UPDATE email SET contactKey = NULL WHERE contactKey = :key OR (:key IS NULL AND contactKey IS NOT NULL)")
    protected abstract suspend fun detachEmails(key: String?)

    @Query("UPDATE important_date SET contactKey = NULL WHERE contactKey = :key OR (:key IS NULL AND contactKey IS NOT NULL)")
    protected abstract suspend fun detachDates(key: String?)

    @Query("UPDATE person SET contactPhoto = NULL WHERE contactPhoto LIKE :key || ':%' OR (:key IS NULL AND contactPhoto IS NOT NULL)")
    protected abstract suspend fun detachPhotos(key: String?)

    @Query("SELECT * FROM person WHERE id = :id")
    abstract suspend fun person(id: String): Person?

    @Query("UPDATE person SET photoPath = :path, contactPhoto = :contactPhoto WHERE id = :id")
    abstract suspend fun setPhoto(id: String, path: String?, contactPhoto: String?)

    @Query("SELECT * FROM phone")
    abstract suspend fun allPhones(): List<Phone>

    @Query("SELECT id, timestamp, direction FROM interaction WHERE source != 'MANUAL'")
    abstract suspend fun imported(): List<ImportedRow>

    @Query("SELECT id FROM import_skip")
    abstract suspend fun skips(): List<String>

    @Upsert
    abstract suspend fun upsert(rows: List<Interaction>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun skip(row: ImportSkip)

    @Query("DELETE FROM import_skip WHERE id = :id")
    abstract suspend fun unskip(id: String)

    @Query("SELECT COUNT(*) FROM interaction WHERE source != 'MANUAL'")
    abstract fun observeImportedCount(): Flow<Int>

    /** Deletes every entry read from the phone; reading again later brings them all back. */
    @Transaction
    open suspend fun deleteImported() {
        deleteImportedRows()
        clearSkips()
    }

    @Query("DELETE FROM interaction WHERE source != 'MANUAL'")
    protected abstract suspend fun deleteImportedRows()

    @Query("DELETE FROM import_skip")
    protected abstract suspend fun clearSkips()

    @Query("SELECT * FROM seen_event")
    abstract suspend fun seen(): List<SeenEventRow>

    @Upsert
    abstract suspend fun upsertSeen(row: SeenEventRow)

    @Query("DELETE FROM seen_event WHERE `key` = :key")
    abstract suspend fun deleteSeen(key: String)

    @Query("SELECT id FROM important_date")
    abstract suspend fun dateIds(): List<String>

    @Query("SELECT * FROM important_date WHERE id = :id")
    abstract suspend fun date(id: String): ImportantDate?
}
