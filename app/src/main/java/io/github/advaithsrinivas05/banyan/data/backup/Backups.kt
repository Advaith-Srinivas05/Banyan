package io.github.advaithsrinivas05.banyan.data.backup

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.room3.withReadTransaction
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.advaithsrinivas05.banyan.BuildConfig
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.PhotoStore
import io.github.advaithsrinivas05.banyan.data.db.BanyanDatabase
import io.github.advaithsrinivas05.banyan.data.db.Tables
import io.github.advaithsrinivas05.banyan.data.db.addAll
import io.github.advaithsrinivas05.banyan.data.db.replaceAll
import io.github.advaithsrinivas05.banyan.data.repo.PhoneSync
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipException
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext

private const val JSON = "backup.json"
private const val PHOTOS = "photos/"
private val photoName = Regex("[A-Za-z0-9-]{1,64}\\.jpg")
private const val MAX_JSON = 100 * 1024 * 1024
private const val MAX_PHOTO = 10 * 1024 * 1024
private const val MAX_FAMILY = 50 * 1024 * 1024
private const val UNDO_MS = 7 * 24 * 60 * 60 * 1000L

private fun undoFile(context: Context) = File(context.noBackupFilesDir, "undo.banyan")

private fun undoKey(context: Context) = File(context.noBackupFilesDir, "undo.key")

/** Deletes the copy kept for undoing a restore or import once its week is over. */
fun dropOldUndo(context: Context, now: Long = System.currentTimeMillis()) {
    val file = undoFile(context)
    if (file.exists() && now - file.lastModified() >= UNDO_MS) {
        file.delete()
        undoKey(context).delete()
    }
}

/** A backup that has been read and checked, ready to restore. Its [photos] wait in the cache, by name. */
class OpenedBackup(val backup: Backup, internal val photos: Map<String, File>) {
    val people get() = backup.tables.people.size
    val groups get() = backup.tables.tags.size
    val photoCount get() = backup.tables.people.count { it.photoPath in photos }
}

/** Saves everything in Banyan to one file, and replaces everything from one. */
@Singleton
class Backups
@Inject
constructor(
    @ApplicationContext private val context: Context,
    private val db: BanyanDatabase,
    private val photos: PhotoStore,
    private val settings: AppSettings,
    private val sync: PhoneSync,
    private val password: BackupPassword,
    private val keys: KeyFiles
) {
    private val staging = File(context.cacheDir, "restore")
    private val undo = MutableStateFlow(undoEnds())

    /** When the copy from before the last restore or import is deleted, in millis; null if there is none. */
    val undoUntil: StateFlow<Long?> = undo

    private fun undoEnds() = undoFile(context).takeIf { it.exists() }?.let { it.lastModified() + UNDO_MS }

    /** Saves a backup to [uri], a new document. */
    suspend fun save(uri: Uri) {
        writeTo(uri) { write(it, password.key()) }
        settings.setLastBackup(System.currentTimeMillis())
    }

    /** Writes to the new document [uri], and deletes it again if that fails part way. */
    suspend fun writeTo(uri: Uri, write: suspend (OutputStream) -> Unit) = withContext(Dispatchers.IO) {
        try {
            val out = context.contentResolver.openOutputStream(uri, "wt") ?: throw IOException("Can't write there")
            out.use { write(it) }
        } catch (e: Exception) {
            runCatching { DocumentsContract.deleteDocument(context.contentResolver, uri) }
            throw e
        }
    }

    /** Every row as of now. */
    suspend fun tables(): Tables = db.withReadTransaction { db.backupDao().readAll() }

    /** Writes a backup to [out], encrypted if there is a [key], and closes it. */
    internal suspend fun write(out: OutputStream, key: BackupKey?, undo: Boolean = false) {
        val tables = tables()
        ZipOutputStream((if (key == null) out else SealedOutput(out, key)).buffered()).use { zip ->
            val people = tables.people.map { p ->
                val file = p.photoPath?.let(::File)?.takeIf { photoName.matches(it.name) }
                // One deleted since the rows were read is left out.
                val bytes = file?.let { f -> runCatching { f.readBytes() }.getOrNull() } ?: return@map p.copy(photoPath = null)
                zip.putNextEntry(ZipEntry(PHOTOS + file.name))
                zip.write(bytes)
                p.copy(photoPath = file.name)
            }
            val backup = Backup(
                appVersion = BuildConfig.VERSION_NAME,
                madeAt = System.currentTimeMillis(),
                settings = settings.forBackup(undo),
                tables = tables.copy(people = people)
            )
            // Last, so a file that was cut off has no JSON and is refused.
            zip.putNextEntry(ZipEntry(JSON))
            zip.write(backupJson.encodeToString(Backup.serializer(), backup).toByteArray())
        }
    }

    /** Reads and checks the backup at [uri] without changing anything. Throws a [BackupProblem] if it can't be used. */
    suspend fun open(uri: Uri, password: String? = null): OpenedBackup = withContext(Dispatchers.IO) {
        val input = context.contentResolver.openInputStream(uri) ?: throw IOException("Can't read that file")
        read(input) { salt, rounds ->
            // Only the undo copy has no rounds, and it never leaves the phone.
            if (rounds == 0) throw BackupProblem.Damaged()
            BackupKey.from(password ?: throw BackupProblem.NeedsPassword(), salt, rounds)
        }
    }

    /** Reads a backup from [source] and closes it; [keyFor] is asked only if it is encrypted. */
    internal fun read(source: InputStream, keyFor: (ByteArray, Int) -> BackupKey): OpenedBackup {
        close()
        try {
            return BufferedInputStream(source).use { input ->
                input.mark(SEALED_MARK.size)
                // One byte at a time, as a file still coming from a cloud can give fewer than asked for.
                val start = generateSequence { input.read().takeIf { it >= 0 } }.take(SEALED_MARK.size).map { it.toChar() }.joinToString("")
                input.reset()
                when {
                    start == SEALED_MARK.decodeToString() -> unzip(SealedInput(input, keyFor))
                    start.startsWith("PK") -> unzip(input)
                    else -> throw BackupProblem.NotABackup()
                }
            }
        } catch (e: Exception) {
            close()
            // A SerializationException is an IllegalArgumentException.
            throw if (e is ZipException || e is EOFException || e is IllegalArgumentException) BackupProblem.Damaged(e) else e
        }
    }

    private fun unzip(input: InputStream): OpenedBackup {
        val found = HashMap<String, File>()
        val zip = ZipInputStream(input)
        while (true) {
            val entry = zip.nextEntry ?: break
            val photo = entry.name.removePrefix(PHOTOS)
            when {
                entry.name == JSON -> {
                    val backup = parse(zip.readCapped(MAX_JSON).decodeToString())
                    // To the end, so every encrypted piece is checked.
                    val rest = ByteArray(8192)
                    do {
                        val n = input.read(rest)
                    } while (n >= 0)
                    return OpenedBackup(backup, found)
                }
                // Anything else in the zip is ignored, so no entry can name a place outside the staging folder.
                entry.name.startsWith(PHOTOS) && photoName.matches(photo) -> {
                    val file = File(staging.apply { mkdirs() }, photo)
                    file.writeBytes(zip.readCapped(MAX_PHOTO))
                    found[photo] = file
                }
            }
        }
        throw if (found.isEmpty()) BackupProblem.NotABackup() else BackupProblem.Damaged()
    }

    private fun parse(json: String): Backup {
        // Looked at first: a newer format may not decode as this one.
        val format = Regex("\"format\"\\s*:\\s*(\\d+)").find(json)?.groupValues?.get(1)?.toIntOrNull()
        if (format != null && format > FORMAT) throw BackupProblem.TooNew()
        return backupJson.decodeFromString(Backup.serializer(), json).also { it.check() }
    }

    private fun InputStream.readCapped(max: Int, problem: () -> BackupProblem = { BackupProblem.Damaged() }): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(64 * 1024)
        while (true) {
            val n = read(buffer)
            if (n < 0) return out.toByteArray()
            if (out.size() + n > max) throw problem()
            out.write(buffer, 0, n)
        }
    }

    /** Deletes photos waiting for a restore that isn't going ahead. */
    fun close() {
        staging.deleteRecursively()
    }

    /**
     * Replaces everything with [opened], first keeping what is here now for a week. Switches that were on stay on if
     * [allowed].
     */
    suspend fun restore(opened: OpenedBackup, allowed: (WasOn) -> Boolean = { false }) = withContext(Dispatchers.IO + NonCancellable) {
        sync.paused {
            // Before setup there is nothing to go back to.
            if (tables().people.isNotEmpty()) keepUndo()
            replace(opened, undo = false, allowed)
        }
        undo.value = undoEnds()
    }

    /** Reads the family tree at [uri], a GEDCOM file, without changing anything. Throws a [BackupProblem] if it can't be used. */
    suspend fun openFamily(uri: Uri): FamilyImport = withContext(Dispatchers.IO) {
        val input = context.contentResolver.openInputStream(uri) ?: throw IOException("Can't read that file")
        readGedcom(input.use { it.readCapped(MAX_FAMILY) { BackupProblem.TooBig() } }, tables())
    }

    /** Adds [new] rows to what is here, first keeping a copy from before for a week. */
    suspend fun add(new: Tables) = withContext(Dispatchers.IO + NonCancellable) {
        sync.paused {
            keepUndo()
            db.addAll(new)
        }
        undo.value = undoEnds()
    }

    private suspend fun keepUndo() {
        val key = BackupKey.random()
        val new = File(context.noBackupFilesDir, "undo.new")
        try {
            write(new.outputStream(), key, undo = true)
            undoFile(context).delete()
            keys.write(undoKey(context), key)
            if (!new.renameTo(undoFile(context))) throw IOException("Couldn't keep a copy of the current data")
        } finally {
            new.delete()
        }
    }

    /** Puts back what was here before the last restore or import, with everything that was on. */
    suspend fun undoRestore() = withContext(Dispatchers.IO + NonCancellable) {
        val opened = read(undoFile(context).inputStream()) { _, _ -> keys.read(undoKey(context)) }
        sync.paused { replace(opened, undo = true) }
        undoFile(context).delete()
        undoKey(context).delete()
        undo.value = null
    }

    private suspend fun replace(opened: OpenedBackup, undo: Boolean, allowed: (WasOn) -> Boolean = { false }) {
        val offered = settings.contactsOffered.value
        val moved = HashMap<String, String>()
        try {
            opened.photos.forEach { (name, file) -> moved[name] = photos.take(file) }
            val t = opened.backup.tables
            val synced = t.contactLinks.groupBy({ it.personId }, { it.lastSynced }).mapValues { it.value.min() }
            val people = t.people.map { p ->
                // No newer than its last sync, so the phone's contact wins and a restore never changes it.
                val updated = if (undo) p.updatedAt else minOf(p.updatedAt, synced[p.id] ?: p.updatedAt)
                p.copy(photoPath = moved[p.photoPath], updatedAt = updated)
            }
            // Set first, so first-run setup doesn't flash its next page once there is a profile.
            settings.setContactsOffered(true)
            db.replaceAll(t.copy(people = people))
        } catch (e: Exception) {
            settings.setContactsOffered(offered)
            moved.values.forEach(photos::delete)
            throw e
        } finally {
            close()
        }
        photos.keepOnly(moved.values.toSet())
        settings.take(opened.backup.settings, undo, allowed)
    }
}
