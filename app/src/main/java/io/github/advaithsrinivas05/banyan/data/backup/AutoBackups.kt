package io.github.advaithsrinivas05.banyan.data.backup

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import androidx.core.net.toUri
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.advaithsrinivas05.banyan.data.AppSettings
import java.io.IOException
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private const val PREFIX = "Banyan auto "
private const val SUFFIX = ".banyan"

/** Of the files in a folder, the automatic backups past the newest [keep]. Names sort by when they were made. */
internal fun stale(names: List<String>, keep: Int) =
    names.filter { it.startsWith(PREFIX) && it.endsWith(SUFFIX) }.sortedDescending().drop(keep)

/** Saves backups into the folder picked for automatic backups, and deletes the oldest past how many to keep. */
@Singleton
class AutoBackups
@Inject
constructor(
    @ApplicationContext private val context: Context,
    private val backups: Backups,
    private val settings: AppSettings
) {
    private val mutex = Mutex()

    suspend fun backUp() = mutex.withLock {
        val s = settings.autoBackup.value
        try {
            val tree = s.folder?.toUri() ?: throw IOException("Pick a folder first.")
            val name = PREFIX + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HHmm")) + SUFFIX
            val doc = withContext(Dispatchers.IO) {
                DocumentsContract.createDocument(context.contentResolver, folder(tree), "application/octet-stream", name)
            } ?: throw IOException("Can't write to that folder.")
            backups.save(doc)
            val size = withContext(Dispatchers.IO) { sizeOf(doc) }
            withContext(Dispatchers.IO) { tidy(tree, s.keep) }
            settings.setAutoBackup { it.copy(last = System.currentTimeMillis(), size = size, failed = false) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            settings.setAutoBackup { it.copy(failed = true) }
            throw e
        }
    }

    /** The folder's name as people know it, such as "Documents/Banyan". */
    fun name(tree: Uri): String = runCatching {
        DocumentsContract.getTreeDocumentId(tree).substringAfter(':').ifEmpty { null }
            ?: context.contentResolver.query(folder(tree), arrayOf(Document.COLUMN_DISPLAY_NAME), null, null, null)
                ?.use { if (it.moveToFirst()) it.getString(0) else null }
    }.getOrNull() ?: "the picked folder"

    private fun folder(tree: Uri) = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))

    private fun sizeOf(doc: Uri): Long = context.contentResolver.query(doc, arrayOf(Document.COLUMN_SIZE), null, null, null)?.use {
        if (it.moveToFirst()) it.getLong(0) else 0
    }
        ?: 0

    private fun tidy(tree: Uri, keep: Int) {
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        val ids = mutableMapOf<String, String>()
        context.contentResolver.query(children, arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME), null, null, null)?.use {
            while (it.moveToNext()) ids[it.getString(1)] = it.getString(0)
        }
        stale(ids.keys.toList(), keep).forEach { name ->
            runCatching {
                DocumentsContract.deleteDocument(
                    context.contentResolver,
                    DocumentsContract.buildDocumentUriUsingTree(tree, ids.getValue(name))
                )
            }
        }
    }
}
