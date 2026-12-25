package io.github.advaithsrinivas05.banyan.data.db

import androidx.room3.AutoMigration
import androidx.room3.Database
import androidx.room3.DeleteColumn
import androidx.room3.RoomDatabase
import androidx.room3.migration.AutoMigrationSpec
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

@Database(
    entities = [
        Person::class, Phone::class, Email::class, Address::class, SocialHandle::class,
        ImportantDate::class, CustomField::class, Relationship::class, Tag::class, PersonTag::class,
        Interaction::class, NudgeRule::class, ContactLink::class, LayoutPosition::class, GroupLink::class,
        ImportSkip::class, SeenEventRow::class
    ],
    version = 13,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4, spec = To4::class),
        AutoMigration(from = 4, to = 5, spec = To5::class),
        AutoMigration(from = 5, to = 6, spec = To6::class),
        AutoMigration(from = 6, to = 7),
        AutoMigration(from = 7, to = 8),
        AutoMigration(from = 8, to = 9),
        AutoMigration(from = 9, to = 10),
        AutoMigration(from = 10, to = 11),
        AutoMigration(from = 11, to = 12),
        AutoMigration(from = 12, to = 13)
    ]
)
abstract class BanyanDatabase : RoomDatabase() {
    abstract fun personDao(): PersonDao

    abstract fun relationshipDao(): RelationshipDao

    abstract fun tagDao(): TagDao

    abstract fun interactionDao(): InteractionDao

    abstract fun nudgeRuleDao(): NudgeRuleDao

    abstract fun contactLinkDao(): ContactLinkDao

    abstract fun layoutPositionDao(): LayoutPositionDao

    abstract fun phoneSyncDao(): PhoneSyncDao

    abstract fun backupDao(): BackupDao
}

/** Creates the built-in Family tag when the database is first created. */
object SeedFamilyTag : RoomDatabase.Callback() {
    override suspend fun onCreate(connection: SQLiteConnection) {
        connection.execSQL(
            "INSERT INTO tag (id, name, color, parentTagId, isSystem) " +
                "VALUES ('$FAMILY_TAG_ID', 'Family', ${0xFF8D6E63.toInt()}, NULL, 1)"
        )
    }
}

/** Friend, colleague, classmate, introducer and custom links all become KNOWS; existing sub-groups become everyone-knows. */
@DeleteColumn(tableName = "relationship", columnName = "customLabel")
class To4 : AutoMigrationSpec {
    override suspend fun onPostMigrate(connection: SQLiteConnection) {
        val old = "('FRIEND', 'COLLEAGUE', 'CLASSMATE', 'INTRODUCER', 'INTRODUCED_BY', 'CUSTOM')"
        // KNOWS is symmetric, so the smaller id goes first. SQLite reads the old values on the right of SET.
        connection.execSQL("UPDATE relationship SET personA = personB, personB = personA WHERE type IN $old AND personA > personB")
        connection.execSQL("UPDATE relationship SET type = 'KNOWS', status = NULL WHERE type IN $old")
        connection.execSQL(
            "DELETE FROM relationship WHERE type = 'KNOWS' AND id NOT IN " +
                "(SELECT MIN(id) FROM relationship WHERE type = 'KNOWS' GROUP BY personA, personB)"
        )
        connection.execSQL("UPDATE tag SET everyoneKnows = 1 WHERE parentTagId IS NOT NULL")
        // The groups map no longer has hand-placed bubbles.
        connection.execSQL("DELETE FROM layout_position WHERE viewId = 'groups'")
    }
}

/** Every group becomes everyone-knows; pairs who don't know each other are marked NOT_KNOWS from now on. */
class To5 : AutoMigrationSpec {
    override suspend fun onPostMigrate(connection: SQLiteConnection) {
        connection.execSQL("UPDATE tag SET everyoneKnows = 1")
    }
}

/** Group order and the per-person main group are gone: the map no longer ranks groups. */
@DeleteColumn(tableName = "tag", columnName = "priority")
@DeleteColumn(tableName = "person", columnName = "mainGroupId")
class To6 : AutoMigrationSpec
