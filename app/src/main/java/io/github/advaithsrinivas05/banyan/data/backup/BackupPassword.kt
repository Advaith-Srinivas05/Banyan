package io.github.advaithsrinivas05.banyan.data.backup

import android.content.Context
import android.util.AtomicFile
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.advaithsrinivas05.banyan.data.db.DatabaseKey
import java.io.File
import java.nio.ByteBuffer
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Keeps keys in files only this app on this phone can read. Open because unit tests have no Keystore. */
open class KeyFiles
@Inject
constructor() {
    protected open fun wrap(key: ByteArray) = DatabaseKey.wrap(key)

    protected open fun unwrap(blob: ByteArray) = DatabaseKey.unwrap(blob)

    fun write(file: File, key: BackupKey) {
        val plain = ByteBuffer.allocate(4 + key.salt.size + key.bytes.size).putInt(key.rounds).put(key.salt).put(key.bytes).array()
        val blob = wrap(plain)
        val atomic = AtomicFile(file)
        val out = atomic.startWrite()
        try {
            out.write(blob)
            atomic.finishWrite(out)
        } catch (e: Exception) {
            atomic.failWrite(out)
            throw e
        }
    }

    fun read(file: File): BackupKey {
        val plain = ByteBuffer.wrap(unwrap(AtomicFile(file).readFully()))
        val rounds = plain.getInt()
        return BackupKey(ByteArray(16).also { plain.get(it) }, rounds, ByteArray(32).also { plain.get(it) })
    }
}

/** The optional password for new backups. Only the key made from it is kept, so saving never asks. */
@Singleton
class BackupPassword
@Inject
constructor(@ApplicationContext context: Context, private val keys: KeyFiles) {
    private val file = File(context.noBackupFilesDir, "backup.key")
    private val on = MutableStateFlow(file.exists())

    val isOn: StateFlow<Boolean> = on

    /** Slow, so call it off the main thread. */
    fun set(password: String) {
        keys.write(file, BackupKey.from(password))
        on.value = true
    }

    fun clear() {
        AtomicFile(file).delete()
        on.value = false
    }

    /** The key to save with, or null without a password. Fails, rather than saving openly, if the key can't be read. */
    fun key(): BackupKey? = if (on.value) keys.read(file) else null
}
