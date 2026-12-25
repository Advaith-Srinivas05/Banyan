package io.github.advaithsrinivas05.banyan.data.backup

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import androidx.test.core.app.ApplicationProvider
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.AutoBackup
import io.github.advaithsrinivas05.banyan.data.BackupOften
import io.github.advaithsrinivas05.banyan.data.PhotoStore
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.PersonDetails
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.testDb
import io.github.advaithsrinivas05.banyan.testSync
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner

/** A folder on the phone, as Android's file picker gives it out. */
class FakeFolder : ContentProvider() {
    val dir = File(ApplicationProvider.getApplicationContext<Context>().filesDir, "picked").apply { mkdirs() }

    private fun file(uri: Uri) = File(dir, DocumentsContract.getDocumentId(uri))

    override fun onCreate() = true

    override fun query(uri: Uri, columns: Array<String>?, where: String?, args: Array<String>?, order: String?): Cursor {
        val files = if (uri.lastPathSegment == "children") dir.listFiles()!!.toList() else listOf(file(uri))
        return MatrixCursor(columns!!).apply {
            files.forEach { f -> addRow(columns.map { if (it == Document.COLUMN_SIZE) f.length() else f.name }) }
        }
    }

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor =
        ParcelFileDescriptor.open(file(uri), ParcelFileDescriptor.parseMode(mode))

    @Suppress("DEPRECATION")
    override fun call(method: String, arg: String?, extras: Bundle?): Bundle {
        val uri = extras!!.getParcelable<Uri>("uri")!!
        if (method == "android:deleteDocument") file(uri).delete()
        if (method != "android:createDocument") return Bundle()
        val made = File(dir, extras.getString(Document.COLUMN_DISPLAY_NAME)!!).apply { createNewFile() }
        return Bundle().apply { putParcelable("uri", DocumentsContract.buildDocumentUriUsingTree(uri, made.name)) }
    }

    override fun getType(uri: Uri) = null

    override fun insert(uri: Uri, values: ContentValues?) = null

    override fun update(uri: Uri, values: ContentValues?, where: String?, args: Array<String>?) = 0

    override fun delete(uri: Uri, where: String?, args: Array<String>?) = 0
}

@RunWith(RobolectricTestRunner::class)
class AutoBackupsTest {
    private val day = 24 * 60 * 60 * 1000L

    @Test
    fun aBackupIsSavedAndOnlyOldBackupsAreDeleted() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val folder = Robolectric.setupContentProvider(FakeFolder::class.java, "folder")
        val old = listOf("Banyan auto 2026-01-01 0900.banyan", "Banyan auto 2026-01-08 0900.banyan")
        val mine = listOf("Banyan 2026-01-01.banyan", "holiday.jpg")
        (old + mine).forEach { File(folder.dir, it).writeText("x") }
        val db = testDb()
        runBlocking { PersonRepository(db.personDao()).save(PersonDetails(Person(firstName = "Asha", isMe = true))) }
        val settings = AppSettings(context)
        settings.setAutoBackup { it.copy(on = true, folder = "content://folder/tree/root", keep = 2) }
        val backups =
            Backups(context, db, PhotoStore(context), settings, testSync(db), BackupPassword(context, PlainKeyFiles()), PlainKeyFiles())

        runBlocking { AutoBackups(context, backups, settings).backUp() }

        val new = folder.dir.list()!!.toSet() - (old + mine).toSet()
        assertEquals((mine + old[1] + new.single()).toSet(), folder.dir.list()!!.toSet())
        val file = File(folder.dir, new.single())
        assertEquals(1, backups.read(file.inputStream()) { _, _ -> error("Not encrypted") }.people)
        assertEquals(file.length() to false, settings.autoBackup.value.run { size to failed })
        db.close()
    }

    @Test
    fun onlyOlderAutomaticBackupsAreDeleted() {
        val names = listOf(
            "Banyan auto 2026-12-20 0900.banyan",
            "Banyan auto 2026-12-22 0900.banyan",
            "Banyan 2026-12-01.banyan",
            "Banyan auto 2026-12-21 0900.banyan",
            "notes.txt"
        )
        assertEquals(listOf("Banyan auto 2026-12-20 0900.banyan"), stale(names, 2))
        assertEquals(emptyList<String>(), stale(names, 5))
    }

    @Test
    fun aBackupIsDueOnceItsTimeHasCome() {
        val weekly = AutoBackup(on = true, often = BackupOften.WEEKLY, folder = "content://tree", last = 0)
        assertFalse(weekly.due(6 * day))
        assertTrue(weekly.due(7 * day))
        assertTrue(weekly.copy(last = null).due(0))
        assertFalse(weekly.copy(folder = null).due(30 * day))
        assertFalse(weekly.copy(on = false).due(30 * day))
    }
}
