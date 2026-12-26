package io.github.advaithsrinivas05.banyan.data.db

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.withWriteTransaction
import kotlinx.serialization.Serializable

/** Every row of every table. A new table needs a list here and its two functions in [BackupDao]. */
@Serializable
data class Tables(
    val people: List<Person> = emptyList(),
    val phones: List<Phone> = emptyList(),
    val emails: List<Email> = emptyList(),
    val addresses: List<Address> = emptyList(),
    val handles: List<SocialHandle> = emptyList(),
    val dates: List<ImportantDate> = emptyList(),
    val customFields: List<CustomField> = emptyList(),
    val relationships: List<Relationship> = emptyList(),
    val tags: List<Tag> = emptyList(),
    val personTags: List<PersonTag> = emptyList(),
    val groupLinks: List<GroupLink> = emptyList(),
    val interactions: List<Interaction> = emptyList(),
    val nudgeRules: List<NudgeRule> = emptyList(),
    val contactLinks: List<ContactLink> = emptyList(),
    val positions: List<LayoutPosition> = emptyList(),
    val importSkips: List<ImportSkip> = emptyList(),
    val seenEvents: List<SeenEventRow> = emptyList(),
    val orgUnits: List<OrgUnit> = emptyList(),
    val orgRoles: List<OrgRole> = emptyList(),
    val orgMembers: List<OrgMember> = emptyList()
)

/** Replaces every row with [t], or changes nothing if some of it belongs to nobody. */
suspend fun BanyanDatabase.replaceAll(t: Tables) = withWriteTransaction<Unit> {
    // Sub-groups and units can come before their parents.
    usePrepared("PRAGMA defer_foreign_keys = TRUE") { it.step() }
    backupDao().replaceAll(t)
    // Looked for before the commit: one that fails there leaves the transaction open.
    usePrepared("PRAGMA foreign_key_check") { check(!it.step()) { "A row belongs to nobody" } }
}

/** Adds every row of [t] to what is there, or changes nothing if some of it belongs to nobody. */
suspend fun BanyanDatabase.addAll(t: Tables) = withWriteTransaction<Unit> { backupDao().add(t) }

/** Reads, adds to and replaces the whole database. Call these inside a transaction. */
@Dao
abstract class BackupDao {
    suspend fun readAll() = Tables(
        people(),
        phones(),
        emails(),
        addresses(),
        handles(),
        dates(),
        customFields(),
        relationships(),
        tags(),
        personTags(),
        groupLinks(),
        interactions(),
        nudgeRules(),
        contactLinks(),
        positions(),
        importSkips(),
        seenEvents(),
        orgUnits(),
        orgRoles(),
        orgMembers()
    )

    suspend fun replaceAll(t: Tables) {
        // The rest goes with the people and groups it belongs to.
        clearPeople()
        clearTags()
        clearOrgUnits()
        clearImportSkips()
        clearSeenEvents()
        add(t)
    }

    suspend fun add(t: Tables) {
        addPeople(t.people)
        addPhones(t.phones)
        addEmails(t.emails)
        addAddresses(t.addresses)
        addHandles(t.handles)
        addDates(t.dates)
        addCustomFields(t.customFields)
        addRelationships(t.relationships)
        addTags(t.tags)
        addPersonTags(t.personTags)
        addGroupLinks(t.groupLinks)
        addInteractions(t.interactions)
        addNudgeRules(t.nudgeRules)
        addContactLinks(t.contactLinks)
        addPositions(t.positions)
        addImportSkips(t.importSkips)
        addSeenEvents(t.seenEvents)
        addOrgUnits(t.orgUnits)
        addOrgRoles(t.orgRoles)
        addOrgMembers(t.orgMembers)
    }

    @Query("DELETE FROM person")
    protected abstract suspend fun clearPeople()

    @Query("DELETE FROM tag")
    protected abstract suspend fun clearTags()

    @Query("DELETE FROM org_unit")
    protected abstract suspend fun clearOrgUnits()

    @Query("DELETE FROM import_skip")
    protected abstract suspend fun clearImportSkips()

    @Query("DELETE FROM seen_event")
    protected abstract suspend fun clearSeenEvents()

    @Query("SELECT * FROM person")
    protected abstract suspend fun people(): List<Person>

    @Insert
    protected abstract suspend fun addPeople(rows: List<Person>)

    @Query("SELECT * FROM phone")
    protected abstract suspend fun phones(): List<Phone>

    @Insert
    protected abstract suspend fun addPhones(rows: List<Phone>)

    @Query("SELECT * FROM email")
    protected abstract suspend fun emails(): List<Email>

    @Insert
    protected abstract suspend fun addEmails(rows: List<Email>)

    @Query("SELECT * FROM address")
    protected abstract suspend fun addresses(): List<Address>

    @Insert
    protected abstract suspend fun addAddresses(rows: List<Address>)

    @Query("SELECT * FROM social_handle")
    protected abstract suspend fun handles(): List<SocialHandle>

    @Insert
    protected abstract suspend fun addHandles(rows: List<SocialHandle>)

    @Query("SELECT * FROM important_date")
    protected abstract suspend fun dates(): List<ImportantDate>

    @Insert
    protected abstract suspend fun addDates(rows: List<ImportantDate>)

    @Query("SELECT * FROM custom_field")
    protected abstract suspend fun customFields(): List<CustomField>

    @Insert
    protected abstract suspend fun addCustomFields(rows: List<CustomField>)

    @Query("SELECT * FROM relationship")
    protected abstract suspend fun relationships(): List<Relationship>

    @Insert
    protected abstract suspend fun addRelationships(rows: List<Relationship>)

    @Query("SELECT * FROM tag")
    protected abstract suspend fun tags(): List<Tag>

    @Insert
    protected abstract suspend fun addTags(rows: List<Tag>)

    @Query("SELECT * FROM person_tag")
    protected abstract suspend fun personTags(): List<PersonTag>

    @Insert
    protected abstract suspend fun addPersonTags(rows: List<PersonTag>)

    @Query("SELECT * FROM group_link")
    protected abstract suspend fun groupLinks(): List<GroupLink>

    @Insert
    protected abstract suspend fun addGroupLinks(rows: List<GroupLink>)

    @Query("SELECT * FROM interaction")
    protected abstract suspend fun interactions(): List<Interaction>

    @Insert
    protected abstract suspend fun addInteractions(rows: List<Interaction>)

    @Query("SELECT * FROM nudge_rule")
    protected abstract suspend fun nudgeRules(): List<NudgeRule>

    @Insert
    protected abstract suspend fun addNudgeRules(rows: List<NudgeRule>)

    @Query("SELECT * FROM contact_link")
    protected abstract suspend fun contactLinks(): List<ContactLink>

    @Insert
    protected abstract suspend fun addContactLinks(rows: List<ContactLink>)

    @Query("SELECT * FROM layout_position")
    protected abstract suspend fun positions(): List<LayoutPosition>

    @Insert
    protected abstract suspend fun addPositions(rows: List<LayoutPosition>)

    @Query("SELECT * FROM import_skip")
    protected abstract suspend fun importSkips(): List<ImportSkip>

    @Insert
    protected abstract suspend fun addImportSkips(rows: List<ImportSkip>)

    @Query("SELECT * FROM seen_event")
    protected abstract suspend fun seenEvents(): List<SeenEventRow>

    @Insert
    protected abstract suspend fun addSeenEvents(rows: List<SeenEventRow>)

    @Query("SELECT * FROM org_unit")
    protected abstract suspend fun orgUnits(): List<OrgUnit>

    @Insert
    protected abstract suspend fun addOrgUnits(rows: List<OrgUnit>)

    @Query("SELECT * FROM org_role")
    protected abstract suspend fun orgRoles(): List<OrgRole>

    @Insert
    protected abstract suspend fun addOrgRoles(rows: List<OrgRole>)

    @Query("SELECT * FROM org_member")
    protected abstract suspend fun orgMembers(): List<OrgMember>

    @Insert
    protected abstract suspend fun addOrgMembers(rows: List<OrgMember>)
}
