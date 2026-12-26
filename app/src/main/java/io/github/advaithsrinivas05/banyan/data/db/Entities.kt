package io.github.advaithsrinivas05.banyan.data.db

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import io.github.advaithsrinivas05.banyan.domain.DateType
import io.github.advaithsrinivas05.banyan.domain.Direction
import io.github.advaithsrinivas05.banyan.domain.FamilyLink
import io.github.advaithsrinivas05.banyan.domain.RelationStatus
import io.github.advaithsrinivas05.banyan.domain.RelationType
import io.github.advaithsrinivas05.banyan.domain.Sex
import java.util.UUID
import kotlinx.serialization.Serializable

// These are also the lists in a backup file, so renaming or removing a field needs a new backup format.

fun newId(): String = UUID.randomUUID().toString()

/** The fixed id of the one built-in tag, so it matches across devices and backups. */
const val FAMILY_TAG_ID = "family"

@Serializable
@Entity(tableName = "person")
data class Person(
    @PrimaryKey val id: String = newId(),
    val firstName: String? = null,
    val lastName: String? = null,
    val nicknames: String? = null,
    val photoPath: String? = null,
    val notes: String? = null,
    val isMe: Boolean = false,
    val isDeceased: Boolean = false,
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
    val sex: Sex? = null,
    // "<lookupKey>:<photo id>" while the photo is a synced copy of a linked contact's; null for one set in Banyan.
    val contactPhoto: String? = null,
    @ColumnInfo(defaultValue = "0") val starred: Boolean = false
)

// Rows with a contactKey are a synced copy of that linked phone contact; null means the row belongs to Banyan.

private const val PERSON_FK = "personId"

@Serializable
@Entity(
    tableName = "phone",
    foreignKeys = [ForeignKey(Person::class, ["id"], [PERSON_FK], onDelete = ForeignKey.CASCADE)],
    indices = [Index(PERSON_FK)]
)
data class Phone(
    @PrimaryKey val id: String = newId(),
    val personId: String,
    val number: String,
    val label: String? = null,
    val contactKey: String? = null
)

@Serializable
@Entity(
    tableName = "email",
    foreignKeys = [ForeignKey(Person::class, ["id"], [PERSON_FK], onDelete = ForeignKey.CASCADE)],
    indices = [Index(PERSON_FK)]
)
data class Email(
    @PrimaryKey val id: String = newId(),
    val personId: String,
    val address: String,
    val label: String? = null,
    val contactKey: String? = null
)

@Serializable
@Entity(
    tableName = "address",
    foreignKeys = [ForeignKey(Person::class, ["id"], [PERSON_FK], onDelete = ForeignKey.CASCADE)],
    indices = [Index(PERSON_FK)]
)
data class Address(
    @PrimaryKey val id: String = newId(),
    val personId: String,
    val value: String,
    val label: String? = null,
    val contactKey: String? = null
)

@Serializable
@Entity(
    tableName = "social_handle",
    foreignKeys = [ForeignKey(Person::class, ["id"], [PERSON_FK], onDelete = ForeignKey.CASCADE)],
    indices = [Index(PERSON_FK)]
)
data class SocialHandle(
    @PrimaryKey val id: String = newId(),
    val personId: String,
    val platform: String,
    val handle: String,
    val url: String? = null
)

/**
 * A yearly date; [year] is optional. [reminderEnabled] and [reminderOffsets]
 * (comma-separated days before) are null when the global default applies. [calendar] is the one it's added to, null for
 * the usual one; see [io.github.advaithsrinivas05.banyan.domain.SendDate.pinned].
 */
@Serializable
@Entity(
    tableName = "important_date",
    foreignKeys = [ForeignKey(Person::class, ["id"], [PERSON_FK], onDelete = ForeignKey.CASCADE)],
    indices = [Index(PERSON_FK)]
)
data class ImportantDate(
    @PrimaryKey val id: String = newId(),
    val personId: String,
    val type: DateType,
    val label: String? = null,
    val day: Int,
    val month: Int,
    val year: Int? = null,
    val reminderEnabled: Boolean? = null,
    val reminderOffsets: String? = null,
    val contactKey: String? = null,
    val calendar: String? = null
)

@Serializable
@Entity(
    tableName = "custom_field",
    foreignKeys = [ForeignKey(Person::class, ["id"], [PERSON_FK], onDelete = ForeignKey.CASCADE)],
    indices = [Index(PERSON_FK)]
)
data class CustomField(@PrimaryKey val id: String = newId(), val personId: String, val label: String, val value: String)

/** "personA is [type] of personB", stored in canonical form (see [io.github.advaithsrinivas05.banyan.domain.Link]). Dates are ISO-8601, possibly partial ("2001", "2001-05"). */
@Serializable
@Entity(
    tableName = "relationship",
    foreignKeys = [
        ForeignKey(Person::class, ["id"], ["personA"], onDelete = ForeignKey.CASCADE),
        ForeignKey(Person::class, ["id"], ["personB"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("personA"), Index("personB")]
)
data class Relationship(
    @PrimaryKey val id: String = newId(),
    val personA: String,
    val personB: String,
    val type: RelationType,
    val status: RelationStatus? = null,
    val startDate: String? = null,
    val endDate: String? = null
)

fun Relationship.asFamilyLink() = FamilyLink(personA, personB, type, ex = status == RelationStatus.EX || status == RelationStatus.DIVORCED)

/** Colour is ARGB. Deleting a tag deletes its sub-tags. [everyoneKnows] means its members all know each other. */
@Serializable
@Entity(
    tableName = "tag",
    foreignKeys = [ForeignKey(Tag::class, ["id"], ["parentTagId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("parentTagId")]
)
data class Tag(
    @PrimaryKey val id: String = newId(),
    val name: String,
    val color: Int,
    val parentTagId: String? = null,
    val isSystem: Boolean = false,
    // On by default; single pairs can still be marked as not knowing each other.
    @ColumnInfo(defaultValue = "1") val everyoneKnows: Boolean = true
)

/** [personId] knows everyone in the tag, its sub-tags included. */
@Serializable
@Entity(
    tableName = "group_link",
    primaryKeys = [PERSON_FK, "tagId"],
    foreignKeys = [
        ForeignKey(Person::class, ["id"], [PERSON_FK], onDelete = ForeignKey.CASCADE),
        ForeignKey(Tag::class, ["id"], ["tagId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("tagId")]
)
data class GroupLink(val personId: String, val tagId: String)

@Serializable
@Entity(
    tableName = "person_tag",
    primaryKeys = [PERSON_FK, "tagId"],
    foreignKeys = [
        ForeignKey(Person::class, ["id"], [PERSON_FK], onDelete = ForeignKey.CASCADE),
        ForeignKey(Tag::class, ["id"], ["tagId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("tagId")]
)
data class PersonTag(val personId: String, val tagId: String, val detail: String? = null)

enum class InteractionType { CALL, SMS, MEET, MESSAGE, OTHER, NOTE }

enum class InteractionSource { MANUAL, CALL_LOG, SMS_LOG }

/**
 * [timeKnown] is false for a catch-up logged with a date only; its timestamp is then noon that day. Entries read from
 * the phone carry a [direction], and calls their length in [durationSec] (0 when nobody answered). [way] is what an
 * OTHER one was, in your words. A catch-up with several people is one entry each, all with the same [sharedId].
 */
@Serializable
@Entity(
    tableName = "interaction",
    foreignKeys = [ForeignKey(Person::class, ["id"], [PERSON_FK], onDelete = ForeignKey.CASCADE)],
    indices = [Index(PERSON_FK, "timestamp"), Index("sharedId")]
)
data class Interaction(
    @PrimaryKey val id: String = newId(),
    val personId: String,
    val type: InteractionType,
    val timestamp: Long,
    val source: InteractionSource = InteractionSource.MANUAL,
    val note: String? = null,
    @ColumnInfo(defaultValue = "1") val timeKnown: Boolean = true,
    val direction: Direction? = null,
    val durationSec: Int? = null,
    val way: String? = null,
    val sharedId: String? = null
)

/** Whether this counts as having talked: notes don't, nor calls nobody answered. Matches [InteractionDao.observeLastContacts]. */
val Interaction.talked get() = type != InteractionType.NOTE && !(type == InteractionType.CALL && durationSec == 0)

/** An entry read from the phone that was deleted in Banyan, so reading the phone again doesn't bring it back. */
@Serializable
@Entity(tableName = "import_skip")
data class ImportSkip(@PrimaryKey val id: String)

/**
 * A calendar event or contact birthday already dealt with: matched to [dateId], or skipped when that is null. A shared
 * anniversary also has the second partner's copy in [partnerDateId].
 */
@Serializable
@Entity(tableName = "seen_event")
data class SeenEventRow(
    @PrimaryKey val key: String,
    val source: String,
    val title: String,
    val fingerprint: String,
    val dateId: String?,
    val partnerDateId: String? = null
)

/**
 * Targets exactly one of [personId] or [tagId]; a person rule overrides tag rules. A person rule with a null
 * [intervalDays] follows their groups (it only holds a snooze); [enabled] false on a person means never. [since] is when
 * the rule was set, and [snoozedUntil] keeps a person on the overdue list but out of reminders until then.
 */
@Serializable
@Entity(
    tableName = "nudge_rule",
    foreignKeys = [
        ForeignKey(Person::class, ["id"], [PERSON_FK], onDelete = ForeignKey.CASCADE),
        ForeignKey(Tag::class, ["id"], ["tagId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index(PERSON_FK, unique = true), Index("tagId", unique = true)]
)
data class NudgeRule(
    @PrimaryKey val id: String = newId(),
    val personId: String? = null,
    val tagId: String? = null,
    val intervalDays: Int?,
    val enabled: Boolean = true,
    @ColumnInfo(defaultValue = "0") val since: Long = 0,
    val snoozedUntil: Long? = null
)

@Serializable
@Entity(
    tableName = "contact_link",
    primaryKeys = [PERSON_FK, "lookupKey"],
    foreignKeys = [ForeignKey(Person::class, ["id"], [PERSON_FK], onDelete = ForeignKey.CASCADE)]
)
data class ContactLink(
    val personId: String,
    val lookupKey: String,
    // When the two last agreed, in millis; an edit on either side after this is what sync acts on.
    @ColumnInfo(defaultValue = "0") val lastSynced: Long = 0,
    // Off: neither side changes the other, and Banyan's copy is its own until sync is turned on again.
    @ColumnInfo(defaultValue = "1") val sync: Boolean = true
)

/**
 * An organisation, or a part of one inside [parentId]. [kind] is what it's called, such as "Department" or "Team"; any
 * kind can go inside any other. Deleting a unit deletes the ones inside it.
 */
@Serializable
@Entity(
    tableName = "org_unit",
    foreignKeys = [ForeignKey(OrgUnit::class, ["id"], ["parentId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("parentId")]
)
data class OrgUnit(@PrimaryKey val id: String = newId(), val name: String, val kind: String, val color: Int, val parentId: String? = null)

/** A role in the organisation [orgId], such as "Line manager". A lower [position] is more senior. */
@Serializable
@Entity(
    tableName = "org_role",
    foreignKeys = [ForeignKey(OrgUnit::class, ["id"], ["orgId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("orgId")]
)
data class OrgRole(@PrimaryKey val id: String = newId(), val orgId: String, val name: String, val position: Int)

/** Someone in a unit. [title] is their job in their own words; [reportsTo] is null to go by the roles. */
@Serializable
@Entity(
    tableName = "org_member",
    primaryKeys = ["unitId", PERSON_FK],
    foreignKeys = [
        ForeignKey(OrgUnit::class, ["id"], ["unitId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(Person::class, ["id"], [PERSON_FK], onDelete = ForeignKey.CASCADE),
        ForeignKey(OrgRole::class, ["id"], ["roleId"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(Person::class, ["id"], ["reportsTo"], onDelete = ForeignKey.SET_NULL)
    ],
    indices = [Index(PERSON_FK), Index("roleId"), Index("reportsTo")]
)
data class OrgMember(
    val unitId: String,
    val personId: String,
    val roleId: String? = null,
    val title: String? = null,
    val reportsTo: String? = null
)

/** Where a person was dragged to in one view; so far only the tree's small trees. */
@Serializable
@Entity(
    tableName = "layout_position",
    primaryKeys = [PERSON_FK, "viewId"],
    foreignKeys = [ForeignKey(Person::class, ["id"], [PERSON_FK], onDelete = ForeignKey.CASCADE)]
)
data class LayoutPosition(val personId: String, val viewId: String, val x: Float, val y: Float)
