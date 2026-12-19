package io.github.advaithsrinivas05.banyan.data.backup

import android.app.job.JobScheduler
import android.content.Context
import android.net.Uri
import androidx.room3.Room
import androidx.test.core.app.ApplicationProvider
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.DriveOften
import io.github.advaithsrinivas05.banyan.data.DriveSettings
import io.github.advaithsrinivas05.banyan.data.DriveTrouble
import io.github.advaithsrinivas05.banyan.data.PhotoStore
import io.github.advaithsrinivas05.banyan.data.db.BanyanDatabase
import io.github.advaithsrinivas05.banyan.data.db.FAMILY_TAG_ID
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.SeedFamilyTag
import io.github.advaithsrinivas05.banyan.data.db.Tables
import io.github.advaithsrinivas05.banyan.data.db.Tag
import io.github.advaithsrinivas05.banyan.testSync
import io.github.advaithsrinivas05.banyan.work.DriveJob
import java.io.File
import java.io.IOException
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Hands out [tokens] in turn, moving to the next when one is forgotten. */
private class FakeAccess(context: Context, private val tokens: List<String>) : DriveAccess(context) {
    var forgotten = 0

    override suspend fun token(account: String) = tokens[forgotten.coerceAtMost(tokens.lastIndex)]

    override suspend fun forget(token: String) {
        forgotten++
    }
}

private const val DAY = 24 * 60 * 60 * 1000L

@RunWith(RobolectricTestRunner::class)
class DriveBackupsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val db = Room.inMemoryDatabaseBuilder(context, BanyanDatabase::class.java).addCallback(SeedFamilyTag).build()
    private val settings = AppSettings(context)
    private val password = BackupPassword(context, PlainKeyFiles())
    private val backups = Backups(context, db, PhotoStore(context), settings, testSync(db), password, PlainKeyFiles())
    private val server = FakeDrive()

    private fun drive(vararg tokens: String) =
        DriveBackups(context, settings, backups, password, FakeAccess(context, tokens.asList())).apply { base = server.base }

    private fun saved() = server.files.filter { it.props["banyan"] == "backup" }

    private fun put(name: String) = runBlocking {
        val tables =
            Tables(people = listOf(Person("me", name, isMe = true)), tags = listOf(Tag(FAMILY_TAG_ID, "Family", 1, isSystem = true)))
        backups.restore(OpenedBackup(Backup(tables = tables), emptyMap()))
    }

    @Before fun setUp() {
        put("Asha")
        settings.setDrive { it.copy(account = "asha@example.com") }
    }

    @After fun close() {
        server.close()
        db.close()
    }

    @Test
    fun aBackupGoesToTheBanyanFolderAndComesBack() = runBlocking {
        val drive = drive("good")
        assertEquals("asha@example.com", drive.email("good"))
        drive.backUp()

        val folder = server.files.single { it.props["banyan"] == "folder" }
        assertEquals("Banyan", folder.name)
        assertTrue("\"parents\":[\"${folder.id}\"]" in saved().single().about.toString())
        assertEquals(saved().single().bytes.size.toLong(), settings.drive.value.size)
        assertNotNull(settings.drive.value.last)
        assertFalse(File(context.cacheDir, "drive-out.banyan").exists())
        assertEquals("Kept over a restart", settings.drive.value, AppSettings(context).drive.value)

        put("Someone else")
        val file = File(context.cacheDir, "in")
        val listed = drive.list("asha@example.com").single()
        assertFalse(listed.locked)
        drive.download("asha@example.com", listed.id, file)
        backups.restore(backups.open(Uri.fromFile(file)))
        assertEquals("Asha", backups.tables().people.single().firstName)
        assertEquals("A restore leaves Drive on", "asha@example.com", settings.drive.value.account)
    }

    @Test
    fun onlyThisPhonesOldestAreDeleted() = runBlocking {
        val other = server.add("""{"name":"x","appProperties":{"banyan":"backup","locked":"1","phone":"other"}}""")
        val drive = drive("good")
        repeat(DRIVE_KEEPS + 2) { drive.backUp() }
        assertEquals(1, server.files.count { it.props["banyan"] == "folder" })
        val mine = saved() - other
        assertTrue(other in saved())
        assertEquals("The newest stay", (4..8).map { "id$it" }, mine.map { it.id })
        val listed = drive.list("asha@example.com")
        assertEquals(DRIVE_KEEPS + 1, listed.size)
        assertEquals("Newest first", "id8", listed.first().id)
        assertTrue(listed.last().locked)
    }

    @Test
    fun aPasswordLocksDriveBackupsToo() = runBlocking {
        password.set("banyan tree")
        drive("good").backUp()
        assertEquals("1", saved().single().props["locked"])
        val file = File(context.cacheDir, "in").apply { writeBytes(saved().single().bytes) }
        assertThrows(BackupProblem.NeedsPassword::class.java) { runBlocking { backups.open(Uri.fromFile(file)) } }
        Unit
    }

    @Test
    fun anOldTokenIsSwappedForANewOne() = runBlocking {
        drive("old", "good").backUp()
        assertEquals(1, saved().size)
        assertNull(settings.drive.value.trouble)
    }

    @Test
    fun aSignInThatEndedStopsBackupsAndSaysSo() {
        assertThrows(DriveProblem.SignInNeeded::class.java) { runBlocking { drive("old").backUp() } }
        assertEquals(DriveTrouble.SIGN_IN, settings.drive.value.trouble)
        assertFalse(settings.drive.value.due(Long.MAX_VALUE))
    }

    @Test
    fun aFullDriveSaysSoAndIsTriedAgain() {
        server.refuse = 403 to "storageQuotaExceeded"
        assertThrows(DriveProblem.Full::class.java) { runBlocking { drive("good").backUp() } }
        assertEquals(DriveTrouble.FULL, settings.drive.value.trouble)
        assertTrue(settings.drive.value.due(2 * DAY))
        server.refuse = null
        runBlocking { drive("good").backUp() }
        assertNull(settings.drive.value.trouble)
    }

    @Test
    fun aPassingProblemLeavesNoWarning() {
        server.refuse = 503 to "backendError"
        assertThrows(DriveProblem.Refused::class.java) { runBlocking { drive("good").backUp() } }
        assertNull(settings.drive.value.trouble)
        server.close()
        assertThrows(IOException::class.java) { runBlocking { drive("good").backUp() } }
        assertNull(settings.drive.value.last)
    }

    @Test
    fun backupsAreDueWhenPicked() {
        val on = DriveSettings("a", since = 10 * DAY)
        assertFalse("The first waits a day", on.due(10 * DAY + 1))
        assertTrue(on.due(11 * DAY))
        val weekly = on.copy(last = 20 * DAY)
        assertFalse(weekly.due(26 * DAY))
        assertTrue(weekly.due(27 * DAY - DAY / 4))
        assertTrue(weekly.copy(often = DriveOften.DAILY).due(21 * DAY - DAY / 4))
        assertFalse(weekly.copy(often = DriveOften.MONTHLY).due(49 * DAY))
        assertFalse(weekly.copy(often = DriveOften.NEVER).due(999 * DAY))
        assertFalse(weekly.copy(account = null).due(999 * DAY))
    }

    @Test
    fun theDailyCheckFollowsTheSettings() {
        val jobs = context.getSystemService(JobScheduler::class.java)
        DriveJob.schedule(context, settings)
        val first = jobs.allPendingJobs.single()
        assertTrue(first.isPeriodic && first.isPersisted)
        settings.setDrive { it.copy(mobileData = true) }
        DriveJob.schedule(context, settings)
        assertFalse(first.requiredNetwork == jobs.allPendingJobs.single().requiredNetwork)
        settings.setDrive { it.copy(often = DriveOften.NEVER) }
        DriveJob.schedule(context, settings)
        assertEquals(0, jobs.allPendingJobs.size)
    }
}
