package io.github.advaithsrinivas05.banyan.data.backup

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.KindSettings
import io.github.advaithsrinivas05.banyan.data.NotifyKind
import io.github.advaithsrinivas05.banyan.data.NotifyStyle
import io.github.advaithsrinivas05.banyan.data.PhotoStore
import io.github.advaithsrinivas05.banyan.data.ThemeColors
import io.github.advaithsrinivas05.banyan.data.ThemeMode
import io.github.advaithsrinivas05.banyan.data.db.Address
import io.github.advaithsrinivas05.banyan.data.db.BanyanDatabase
import io.github.advaithsrinivas05.banyan.data.db.ContactLink
import io.github.advaithsrinivas05.banyan.data.db.CustomField
import io.github.advaithsrinivas05.banyan.data.db.Email
import io.github.advaithsrinivas05.banyan.data.db.FAMILY_TAG_ID
import io.github.advaithsrinivas05.banyan.data.db.GroupLink
import io.github.advaithsrinivas05.banyan.data.db.ImportSkip
import io.github.advaithsrinivas05.banyan.data.db.ImportantDate
import io.github.advaithsrinivas05.banyan.data.db.Interaction
import io.github.advaithsrinivas05.banyan.data.db.InteractionSource
import io.github.advaithsrinivas05.banyan.data.db.InteractionType
import io.github.advaithsrinivas05.banyan.data.db.LayoutPosition
import io.github.advaithsrinivas05.banyan.data.db.NudgeRule
import io.github.advaithsrinivas05.banyan.data.db.OrgMember
import io.github.advaithsrinivas05.banyan.data.db.OrgRole
import io.github.advaithsrinivas05.banyan.data.db.OrgUnit
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.PersonTag
import io.github.advaithsrinivas05.banyan.data.db.Phone
import io.github.advaithsrinivas05.banyan.data.db.Relationship
import io.github.advaithsrinivas05.banyan.data.db.SeenEventRow
import io.github.advaithsrinivas05.banyan.data.db.SocialHandle
import io.github.advaithsrinivas05.banyan.data.db.Tables
import io.github.advaithsrinivas05.banyan.data.db.Tag
import io.github.advaithsrinivas05.banyan.domain.DateType
import io.github.advaithsrinivas05.banyan.domain.Direction
import io.github.advaithsrinivas05.banyan.domain.RelationStatus
import io.github.advaithsrinivas05.banyan.domain.RelationType
import io.github.advaithsrinivas05.banyan.domain.Sex
import io.github.advaithsrinivas05.banyan.domain.SyncWay
import io.github.advaithsrinivas05.banyan.domain.syncWay
import io.github.advaithsrinivas05.banyan.testDb
import io.github.advaithsrinivas05.banyan.testSync
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

/** Stands in for the Keystore, which the JVM doesn't have. */
internal class PlainKeyFiles : KeyFiles() {
    override fun wrap(key: ByteArray) = key

    override fun unwrap(blob: ByteArray) = blob
}

@RunWith(RobolectricTestRunner::class)
class BackupsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val db = testDb()
    private val settings = AppSettings(context)
    private val photoDir = File(context.filesDir, "photos").apply { mkdirs() }
    private val password = BackupPassword(context, PlainKeyFiles())
    private val backups = Backups(context, db, PhotoStore(context), settings, testSync(db), password, PlainKeyFiles())
    private val noKey = { _: ByteArray, _: Int -> error("Not encrypted") }

    @After fun close() = db.close()

    private fun photo(bytes: String) = File(photoDir, "$bytes.jpg").apply { writeText(bytes) }

    /** Every table, with every field set somewhere and a sub-group listed before its parent. */
    private fun full() = Tables(
        people = listOf(
            Person("me", "Asha", "Rao", "Ash", photo("face").path, "Likes\n\"tea\", 茶", true, false, 1, 2, Sex.FEMALE, "k:1", true),
            Person("dad", firstName = "Ravi", isDeceased = true)
        ),
        phones = listOf(Phone("ph", "me", "+91 98450", "Mobile", "k")),
        emails = listOf(Email("em", "me", "a@b.c", "Home", "k")),
        addresses = listOf(Address("ad", "me", "1 Main St", "Home", "k")),
        handles = listOf(SocialHandle("so", "me", "Signal", "@asha", "https://x")),
        dates = listOf(ImportantDate("da", "me", DateType.BIRTHDAY, "B", 29, 2, 1996, true, "0,7", "k", "acc/cal")),
        customFields = listOf(CustomField("cf", "me", "Shoe", "7")),
        relationships = listOf(Relationship("re", "dad", "me", RelationType.PARENT, RelationStatus.CURRENT, "2001", "2005-05")),
        tags = listOf(
            Tag("sub", "College", 5, "top", false, false),
            Tag("top", "Friends", -7),
            Tag(FAMILY_TAG_ID, "Family", 1, isSystem = true)
        ),
        personTags = listOf(PersonTag("me", "sub", "Batch of 14")),
        groupLinks = listOf(GroupLink("dad", "top")),
        interactions = listOf(
            Interaction(
                "in", "dad", InteractionType.CALL, 9, InteractionSource.CALL_LOG, "n", false, Direction.entries.first(), 12, "Flowers", "sh"
            )
        ),
        nudgeRules = listOf(NudgeRule("nu", "dad", null, 30, false, 4, 5)),
        contactLinks = listOf(ContactLink("me", "k", 8, false)),
        positions = listOf(LayoutPosition("me", "tree", 1.5f, -2f)),
        importSkips = listOf(ImportSkip("skip")),
        seenEvents = listOf(SeenEventRow("ev", "cal:1", "T", "f", "da", "dx")),
        orgUnits = listOf(OrgUnit("dep", "Sales", "Department", 3, "org"), OrgUnit("org", "Acme", "Company", 2)),
        orgRoles = listOf(OrgRole("ro", "org", "Head", 0)),
        orgMembers = listOf(OrgMember("dep", "me", "ro", "Seller", "dad"))
    )

    private fun write(key: BackupKey? = null) =
        ByteArrayOutputStream().also { runBlocking { backups.write(it, key, undo = false) } }.toByteArray()

    private fun restore(t: Tables) = runBlocking { backups.restore(OpenedBackup(Backup(tables = t), emptyMap())) }

    private fun tables() = runBlocking { backups.tables() }

    /** Photo paths differ between phones, so they are compared by what is in them. */
    private fun Tables.comparable() = copy(people = people.map { p -> p.copy(photoPath = p.photoPath?.let { File(it).readText() }) }).run {
        copy(people = people.sortedBy { it.id }, tags = tags.sortedBy { it.id }, orgUnits = orgUnits.sortedBy { it.id })
    }

    /** Puts [t] in as if it had been typed in, photos and all. */
    private fun fill(t: Tables = full()) = runBlocking {
        val staged = t.people.mapNotNull { it.photoPath }.associate { path ->
            val copy = File(context.cacheDir, File(path).name)
            File(path).copyTo(copy, overwrite = true)
            File(path).name to copy
        }
        val named = t.copy(people = t.people.map { p -> p.copy(photoPath = p.photoPath?.let { File(it).name }) })
        backups.restore(OpenedBackup(Backup(tables = named), staged))
    }

    private fun zip(vararg entries: Pair<String, String>) = ByteArrayOutputStream().also { out ->
        ZipOutputStream(out).use { z ->
            entries.forEach { (name, text) ->
                z.putNextEntry(ZipEntry(name))
                z.write(text.toByteArray())
            }
        }
    }.toByteArray()

    private fun json(t: Tables, format: Int = 1) = backupJson.encodeToString(Backup.serializer(), Backup(format = format, tables = t))

    private val small = Tables(
        people = listOf(Person("me", "Asha", isMe = true)),
        tags = listOf(Tag(FAMILY_TAG_ID, "Family", 1, isSystem = true))
    )

    @Test
    fun theTestDataCoversEveryTable() {
        val schema = File("schemas/${BanyanDatabase::class.java.name}").listFiles()!!.maxBy { it.nameWithoutExtension.toInt() }
        val entities = Json.parseToJsonElement(schema.readText()).jsonObject["database"]!!.jsonObject["entities"]!!.jsonArray
        val lists = backupJson.encodeToJsonElement(Tables.serializer(), full()).jsonObject
        assertEquals(entities.size, lists.size)
        lists.forEach { (name, rows) -> assertTrue("$name is empty", rows.jsonArray.isNotEmpty()) }
    }

    @Test
    fun restoringGivesBackIdenticalData() {
        val before = full().comparable()
        fill()
        assertEquals(before, tables().comparable())
        listOf(null, BackupKey.random()).forEach { key ->
            val file = write(key)
            restore(small)
            assertEquals(0, photoDir.list()!!.size)
            val opened = backups.read(file.inputStream()) { _, _ -> key!! }
            assertEquals(listOf(2, 3, 1), listOf(opened.people, opened.groups, opened.photoCount))
            runBlocking { backups.restore(opened) }
            assertEquals(before, tables().comparable())
            assertEquals(1, photoDir.list()!!.size)
        }
    }

    @Test
    fun settingsComeBackButWhatNeedsPermissionStaysOff() {
        fill()
        settings.setThemeMode(ThemeMode.BLACK)
        settings.setThemeColors(ThemeColors.FOREST)
        settings.setReminderTime(75)
        settings.setHiddenGroups(setOf("top"))
        settings.setNotificationsOn(true)
        settings.setKind(NotifyKind.BIRTHDAYS) { it.copy(on = true) }
        settings.setContacts(true)
        settings.setAppLock(true)
        settings.setDateSources(setOf("cal:1"))
        settings.setUnlinked(setOf("dad"))
        val file = write()
        assertFalse("cal:1 belongs to one phone", "dateSources" in json(small))

        settings.setThemeMode(ThemeMode.LIGHT)
        settings.setThemeColors(ThemeColors.BERRY)
        settings.setReminderTime(1)
        settings.setUnlinked(emptySet())
        val opened = backups.read(file.inputStream(), noKey)
        runBlocking { backups.restore(opened) }

        assertEquals(ThemeMode.BLACK, settings.themeMode.value)
        assertEquals(ThemeColors.FOREST, settings.themeColors.value)
        assertEquals(75, settings.reminderTime.value)
        assertEquals(setOf("top"), settings.hiddenGroups.value)
        assertEquals(setOf(WasOn.DATE_REMINDERS, WasOn.CONTACTS, WasOn.CALENDARS, WasOn.APP_LOCK), opened.backup.settings.on)
        assertEquals(setOf("dad"), settings.unlinked.value)
        assertFalse(settings.notificationsOn.value)
        assertTrue("Kinds come back, behind the switch for all", settings.kind(NotifyKind.BIRTHDAYS).on)
        assertFalse(settings.contacts.value)
        assertEquals(emptySet<String>(), settings.dateSources.value)
        assertTrue("A restore mustn't turn the lock off", settings.appLock.value)
    }

    @Test
    fun whatThisPhoneAllowsStaysOn() {
        fill()
        settings.setContacts(true)
        settings.setTexts(true)
        settings.setDateSources(setOf("cal:1"))
        val opened = backups.read(write().inputStream(), noKey)
        settings.setCallLog(true)
        settings.setDateSources(setOf("cal:2"))
        runBlocking { backups.restore(opened) { it != WasOn.TEXTS } }
        assertEquals("Texts aren't allowed, and calls were off in the backup", setOf(WasOn.CONTACTS, WasOn.CALENDARS), settings.nowOn())
        assertEquals("This phone's own picks", setOf("cal:2"), settings.dateSources.value)
    }

    @Test
    fun aRestoredEditNeverGoesToThePhoneContact() {
        val edited = small.copy(
            people = listOf(Person("me", "Asha", isMe = true, updatedAt = 50)),
            contactLinks = listOf(ContactLink("me", "k", 20))
        )
        restore(edited)
        val t = tables()
        val way = syncWay(true, t.people.single().updatedAt, contactUpdated = 10, t.contactLinks.single().lastSynced)
        assertEquals(SyncWay.PULL, way)
    }

    @Test
    fun undoPutsBackTheDataPhotosAndSwitches() {
        fill()
        settings.setCallLog(true)
        settings.setDateSources(setOf("cal:1"))
        val before = tables().comparable()
        restore(small)
        assertFalse(settings.callLog.value)
        assertNotNull(backups.undoUntil.value)

        runBlocking { backups.undoRestore() }
        assertEquals(before, tables().comparable())
        assertTrue(settings.callLog.value)
        assertEquals(setOf("cal:1"), settings.dateSources.value)
        assertNull(backups.undoUntil.value)
    }

    @Test
    fun anImportAddsToWhatIsHereAndCanBeUndone() {
        fill()
        val before = tables().comparable()
        val uri = Uri.parse("content://test/family")
        val file = "0 HEAD\n0 @1@ INDI\n1 NAME Asha /Rao/\n0 @2@ INDI\n1 NAME Lata /Rao/\n0 @3@ FAM\n1 WIFE @2@\n1 CHIL @1@\n0 TRLR"
        shadowOf(context.contentResolver).registerInputStream(uri, file.byteInputStream())
        runBlocking { backups.add(backups.openFamily(uri).add) }

        val after = tables()
        val lata = after.people.single { it.firstName == "Lata" }
        assertEquals(before.people.size + 1, after.people.size)
        assertTrue(after.relationships.any { it.personA == lata.id && it.personB == "me" && it.type == RelationType.PARENT })
        assertTrue(PersonTag(lata.id, FAMILY_TAG_ID) in after.personTags)

        runBlocking { backups.undoRestore() }
        assertEquals(before, tables().comparable())
    }

    @Test
    fun theUndoCopyGoesAfterAWeek() {
        fill()
        restore(small)
        val file = File(context.noBackupFilesDir, "undo.banyan")
        val day = 24 * 60 * 60 * 1000L
        dropOldUndo(context, file.lastModified() + 6 * day)
        assertTrue(file.exists())
        dropOldUndo(context, file.lastModified() + 7 * day)
        assertFalse(file.exists())
        assertFalse(File(context.noBackupFilesDir, "undo.key").exists())
    }

    @Test
    fun nothingIsKeptForUndoBeforeSetup() {
        restore(small)
        assertNull(backups.undoUntil.value)
        assertTrue(settings.contactsOffered.value)
    }

    @Test
    fun aRestoreThatFailsChangesNothing() {
        fill()
        val before = tables().comparable()
        // Belongs to nobody, so the database refuses it.
        val broken = small.copy(phones = listOf(Phone("x", "nobody", "1")))
        assertThrows(IllegalStateException::class.java) { restore(broken) }
        assertEquals(before, tables().comparable())
        // And the database still takes a good one.
        restore(small)
        assertEquals(small.comparable(), tables().comparable())
    }

    @Test
    fun badFilesAreRefused() {
        fill()
        val before = tables().comparable()
        val file = write()

        fun refuses(problem: Class<out BackupProblem>, bytes: ByteArray) {
            assertThrows(problem) { backups.read(bytes.inputStream(), noKey) }
        }
        refuses(BackupProblem.NotABackup::class.java, "hello there".toByteArray())
        refuses(BackupProblem.NotABackup::class.java, ByteArray(0))
        refuses(BackupProblem.NotABackup::class.java, zip("other.txt" to "x"))
        refuses(BackupProblem.Damaged::class.java, file.copyOf(file.size / 2))
        refuses(BackupProblem.Damaged::class.java, zip("photos/a.jpg" to "x"))
        refuses(BackupProblem.Damaged::class.java, zip("backup.json" to "{\"format\":1"))
        refuses(BackupProblem.TooNew::class.java, zip("backup.json" to json(small, format = 2)))
        // Values that would crash the app once stored.
        val bad = listOf(
            small.copy(people = emptyList()),
            small.copy(tags = emptyList()),
            small.copy(tags = small.tags + Tag("a", "A", 1, "b") + Tag("b", "B", 1, "a")),
            small.copy(orgUnits = listOf(OrgUnit("a", "A", "Team", 1, "b"), OrgUnit("b", "B", "Team", 1, "a"))),
            small.copy(dates = listOf(ImportantDate("d", "me", DateType.BIRTHDAY, day = 31, month = 2)))
        )
        bad.forEach { refuses(BackupProblem.Damaged::class.java, zip("backup.json" to json(it))) }
        assertEquals(before, tables().comparable())
    }

    @Test
    fun entriesNamedToEscapeTheFolderAreIgnored() {
        val opened = backups.read(
            zip("photos/../../evil.jpg" to "x", "../evil.jpg" to "x", "backup.json" to json(small)).inputStream(),
            noKey
        )
        assertEquals(0, opened.photos.size)
        assertFalse(File(context.cacheDir, "evil.jpg").exists())
        assertFalse(File(context.cacheDir.parentFile, "evil.jpg").exists())
    }

    @Test
    fun anEncryptedFileAsksForItsPassword() {
        fill()
        val file = write(BackupKey.from("banyan tree", rounds = 1000))
        val uri = Uri.parse("content://test/backup")

        fun open(password: String?) = runBlocking {
            shadowOf(context.contentResolver).registerInputStream(uri, file.inputStream())
            backups.open(uri, password)
        }
        assertThrows(BackupProblem.NeedsPassword::class.java) { open(null) }
        assertThrows(BackupProblem.WrongPassword::class.java) { open("banyan tre") }
        assertEquals(2, open("banyan tree").people)
    }

    @Test
    fun thePasswordIsUsedUntilItIsTurnedOff() {
        assertNull(password.key())
        fill()
        fun saved() = ByteArrayOutputStream().also { out ->
            val uri = Uri.parse("content://test/${System.nanoTime()}")
            shadowOf(context.contentResolver).registerOutputStream(uri, out)
            runBlocking { backups.save(uri) }
        }.toByteArray()
        password.set("banyan tree")
        val key = BackupPassword(context, PlainKeyFiles()).key()!!
        val locked = saved()
        assertThrows("Saved with the password", IllegalStateException::class.java) { backups.read(locked.inputStream(), noKey) }
        backups.read(locked.inputStream()) { salt, rounds -> BackupKey.from("banyan tree", salt, rounds) }
        assertTrue(BackupKey.from("banyan tree", key.salt, key.rounds).bytes.contentEquals(key.bytes))
        password.clear()
        backups.read(saved().inputStream(), noKey)
        assertNull(BackupPassword(context, PlainKeyFiles()).key())
    }

    @Test
    fun oldBackupsTurnIntoKinds() {
        val old = backupJson.decodeFromString(
            BackupSettings.serializer(),
            """{"on":["DATE_REMINDERS"],"reminderOffsets":[7],"notifyStyle":"SUMMARY"}"""
        )
        assertEquals(KindSettings(true, setOf(7), style = NotifyStyle.SUMMARY), old.allKinds[NotifyKind.BIRTHDAYS])
        assertFalse(old.allKinds.getValue(NotifyKind.KEEP_IN_TOUCH).on)
        assertFalse(old.allKinds.getValue(NotifyKind.BACKUP).on)
    }
}
