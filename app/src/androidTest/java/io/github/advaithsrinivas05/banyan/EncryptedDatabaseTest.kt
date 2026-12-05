package io.github.advaithsrinivas05.banyan

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.advaithsrinivas05.banyan.data.db.FAMILY_TAG_ID
import io.github.advaithsrinivas05.banyan.data.db.openDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EncryptedDatabaseTest {
    @Test
    fun databaseFileIsEncryptedAndReopens() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        context.deleteDatabase("banyan.db")
        openDatabase(context).apply { tagDao().observeAll().first() }.close()

        val header = context.getDatabasePath("banyan.db").readBytes().copyOf(16).decodeToString()
        assertFalse("Database is plaintext", header.startsWith("SQLite format 3"))

        val db = openDatabase(context)
        assertEquals(FAMILY_TAG_ID, db.tagDao().observeAll().first().single().id)
        db.close()
    }
}
