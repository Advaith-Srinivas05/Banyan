package io.github.advaithsrinivas05.banyan

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.advaithsrinivas05.banyan.data.db.FAMILY_TAG_ID
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.Phone
import io.github.advaithsrinivas05.banyan.data.db.Tables
import io.github.advaithsrinivas05.banyan.data.db.Tag
import io.github.advaithsrinivas05.banyan.data.db.openDatabase
import io.github.advaithsrinivas05.banyan.data.db.replaceAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EncryptedDatabaseTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    // Other tests expect a new install.
    @After
    fun deleteDatabase() {
        context.deleteDatabase("banyan.db")
    }

    @Test
    fun databaseFileIsEncryptedAndReopens() = runBlocking {
        context.deleteDatabase("banyan.db")
        openDatabase(context).apply { tagDao().observeAll().first() }.close()

        val header = context.getDatabasePath("banyan.db").readBytes().copyOf(16).decodeToString()
        assertFalse("Database is plaintext", header.startsWith("SQLite format 3"))

        val db = openDatabase(context)
        assertEquals(FAMILY_TAG_ID, db.tagDao().observeAll().first().single().id)
        db.close()
    }

    @Test
    fun replacingEverythingWorksOrChangesNothing() = runBlocking {
        context.deleteDatabase("banyan.db")
        val db = openDatabase(context)
        val good = Tables(
            people = listOf(Person("me", "Asha", isMe = true)),
            tags = listOf(Tag("sub", "College", 5, "top"), Tag("top", "Friends", 7), Tag(FAMILY_TAG_ID, "Family", 1, isSystem = true))
        )
        // Twice, with one in between that the database refuses, so a refusal must leave it usable.
        db.replaceAll(good)
        val refused = runCatching { db.replaceAll(good.copy(phones = listOf(Phone("x", "nobody", "1")))) }
        assertTrue(refused.isFailure)
        assertEquals(good, db.backupDao().readAll())
        db.replaceAll(good)
        assertEquals(good, db.backupDao().readAll())
        db.close()
    }
}
