package io.github.advaithsrinivas05.banyan.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room3.Room
import androidx.test.core.app.ApplicationProvider
import io.github.advaithsrinivas05.banyan.data.db.BanyanDatabase
import io.github.advaithsrinivas05.banyan.data.db.Interaction
import io.github.advaithsrinivas05.banyan.data.db.InteractionType
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

// Builds an old database from its exported schema, then lets Room migrate and validate it on open.
@RunWith(RobolectricTestRunner::class)
class MigrationTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun create(version: Int, name: String, rows: List<String>) {
        val schema = JSONObject(File("schemas/${BanyanDatabase::class.qualifiedName}/$version.json").readText()).getJSONObject("database")
        SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(name).apply { parentFile?.mkdirs() }, null).use { db ->
            val entities = schema.getJSONArray("entities")
            for (i in 0 until entities.length()) {
                val e = entities.getJSONObject(i)
                val table = e.getString("tableName")
                db.execSQL(e.getString("createSql").replace("\${TABLE_NAME}", table))
                val indices = e.optJSONArray("indices") ?: continue
                for (j in 0 until indices.length()) {
                    db.execSQL(
                        indices.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}", table)
                    )
                }
            }
            val setup = schema.getJSONArray("setupQueries")
            for (i in 0 until setup.length()) db.execSQL(setup.getString(i))
            rows.forEach(db::execSQL)
            db.version = version
        }
    }

    @Test
    fun fourToFiveMakesEveryGroupEveryoneKnows() = runBlocking {
        create(
            4,
            "v4.db",
            listOf(
                "INSERT INTO tag (id, name, color, isSystem, everyoneKnows, priority) VALUES ('work', 'Work', 0, 0, 0, 0)",
                "INSERT INTO tag (id, name, color, isSystem, everyoneKnows, priority) VALUES ('gym', 'Gym', 0, 0, 1, 0)"
            )
        )
        val db = Room.databaseBuilder(context, BanyanDatabase::class.java, "v4.db").build()
        try {
            assertEquals(listOf(true, true), db.tagDao().observeAll().first().map { it.everyoneKnows })
        } finally {
            db.close()
        }
    }

    @Test
    fun fiveToSixKeepsGroupsAndPeople() = runBlocking {
        create(
            5,
            "v5.db",
            listOf(
                "INSERT INTO tag (id, name, color, isSystem, everyoneKnows, priority) VALUES ('work', 'Work', 0, 0, 1, 3)",
                "INSERT INTO person (id, isMe, isDeceased, createdAt, updatedAt, mainGroupId) VALUES ('p', 0, 0, 0, 0, 'work')"
            )
        )
        val db = Room.databaseBuilder(context, BanyanDatabase::class.java, "v5.db").build()
        try {
            assertEquals(listOf("Work"), db.tagDao().observeAll().first().map { it.name })
            assertEquals(listOf("p"), db.personDao().observeAll().first().map { it.id })
        } finally {
            db.close()
        }
    }

    @Test
    fun sixToSevenKeepsPhonesAsBanyansOwn() = runBlocking {
        create(
            6,
            "v6.db",
            listOf(
                "INSERT INTO person (id, firstName, isMe, isDeceased, createdAt, updatedAt) VALUES ('a', 'Asha', 0, 0, 0, 0)",
                "INSERT INTO phone (id, personId, number) VALUES ('p', 'a', '123456789')"
            )
        )
        val db = Room.databaseBuilder(context, BanyanDatabase::class.java, "v6.db").build()
        try {
            assertEquals(listOf(null), db.phoneSyncDao().phonesOf("a").map { it.contactKey })
        } finally {
            db.close()
        }
    }

    @Test
    fun sevenToEightStartsEveryoneUnstarred() = runBlocking {
        val asha = "INSERT INTO person (id, firstName, isMe, isDeceased, createdAt, updatedAt) VALUES ('a', 'Asha', 0, 0, 0, 0)"
        create(7, "v7.db", listOf(asha))
        val db = Room.databaseBuilder(context, BanyanDatabase::class.java, "v7.db").build()
        try {
            assertEquals(listOf(false), db.personDao().observeAll().first().map { it.starred })
        } finally {
            db.close()
        }
    }

    @Test
    fun eightToNineStartsLinksUnsynced() = runBlocking {
        create(
            8,
            "v8.db",
            listOf(
                "INSERT INTO person (id, isMe, isDeceased, createdAt, updatedAt, starred) VALUES ('a', 0, 0, 0, 0, 1)",
                "INSERT INTO contact_link (personId, lookupKey) VALUES ('a', 'k')"
            )
        )
        val db = Room.databaseBuilder(context, BanyanDatabase::class.java, "v8.db").build()
        try {
            assertEquals(listOf(0L), db.contactLinkDao().all().map { it.lastSynced })
        } finally {
            db.close()
        }
    }

    @Test
    fun nineToTenStartsLinksSyncedAndAddressesAsBanyansOwn() = runBlocking {
        create(
            9,
            "v9.db",
            listOf(
                "INSERT INTO person (id, isMe, isDeceased, createdAt, updatedAt, starred) VALUES ('a', 0, 0, 0, 0, 0)",
                "INSERT INTO contact_link (personId, lookupKey, lastSynced) VALUES ('a', 'k', 5)",
                "INSERT INTO address (id, personId, value) VALUES ('x', 'a', '1 Main St')"
            )
        )
        val db = Room.databaseBuilder(context, BanyanDatabase::class.java, "v9.db").build()
        try {
            assertEquals(listOf(true), db.contactLinkDao().all().map { it.sync })
            assertEquals(listOf(null), db.personDao().observeDetails("a").first()!!.addresses.map { it.contactKey })
        } finally {
            db.close()
        }
    }

    @Test
    fun elevenToTwelveKeepsDatesWithTheUsualCalendar() = runBlocking {
        create(
            11,
            "v11.db",
            listOf(
                "INSERT INTO person (id, isMe, isDeceased, createdAt, updatedAt, starred) VALUES ('a', 0, 0, 0, 0, 0)",
                "INSERT INTO important_date (id, personId, type, day, month, year) VALUES ('d', 'a', 'BIRTHDAY', 14, 3, 1994)"
            )
        )
        val db = Room.databaseBuilder(context, BanyanDatabase::class.java, "v11.db").build()
        try {
            val date = db.personDao().observeDetails("a").first()!!.dates.single()
            assertEquals(1994 to null, date.year to date.calendar)
        } finally {
            db.close()
        }
    }

    @Test
    fun twelveToThirteenKeepsCatchUpsSharedWithNobody() = runBlocking {
        create(
            12,
            "v12.db",
            listOf(
                "INSERT INTO person (id, isMe, isDeceased, createdAt, updatedAt, starred) VALUES ('a', 0, 0, 0, 0, 0)",
                "INSERT INTO interaction (id, personId, type, timestamp, source) VALUES ('i', 'a', 'NOTE', 5, 'MANUAL')"
            )
        )
        val db = Room.databaseBuilder(context, BanyanDatabase::class.java, "v12.db").build()
        try {
            assertEquals(Interaction("i", "a", InteractionType.NOTE, 5), db.interactionDao().observeFor("a").first().single())
        } finally {
            db.close()
        }
    }
}
