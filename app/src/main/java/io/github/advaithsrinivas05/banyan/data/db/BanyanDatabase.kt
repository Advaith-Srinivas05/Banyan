package io.github.advaithsrinivas05.banyan.data.db

import androidx.room3.AutoMigration
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

@Database(
    entities = [
        Person::class, Phone::class, Email::class, Address::class, SocialHandle::class,
        ImportantDate::class, CustomField::class, Relationship::class, Tag::class, PersonTag::class,
        Interaction::class, NudgeRule::class, ContactLink::class, LayoutPosition::class
    ],
    version = 3,
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3)]
)
abstract class BanyanDatabase : RoomDatabase() {
    abstract fun personDao(): PersonDao

    abstract fun relationshipDao(): RelationshipDao

    abstract fun tagDao(): TagDao

    abstract fun interactionDao(): InteractionDao

    abstract fun nudgeRuleDao(): NudgeRuleDao

    abstract fun contactLinkDao(): ContactLinkDao

    abstract fun layoutPositionDao(): LayoutPositionDao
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
