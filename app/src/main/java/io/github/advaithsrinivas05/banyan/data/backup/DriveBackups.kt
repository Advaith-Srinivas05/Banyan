package io.github.advaithsrinivas05.banyan.data.backup

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.DriveTrouble
import java.io.File
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** How many of this phone's backups stay in Drive. */
const val DRIVE_KEEPS = 5

/** Puts backups in the person's Google Drive and gets them back. */
@Singleton
class DriveBackups
@Inject
constructor(
    @ApplicationContext private val context: Context,
    private val settings: AppSettings,
    private val backups: Backups,
    private val password: BackupPassword,
    private val access: DriveAccess
) {
    internal var base = "https://www.googleapis.com"
    private val mutex = Mutex()

    /** The address behind a fresh sign-in's [token]. */
    suspend fun email(token: String): String = runInterruptible(Dispatchers.IO) { DriveApi(token, base).email() }

    /** Saves a backup to Drive, then deletes this phone's oldest ones. */
    suspend fun backUp() = mutex.withLock {
        val state = settings.drive.value
        val account = state.account ?: return@withLock
        withContext(Dispatchers.IO) {
            val file = File(context.cacheDir, "drive-out.banyan")
            try {
                val key = password.key()
                backups.write(file.outputStream(), key)
                drive(account) { it.upload(file, "Banyan ${LocalDate.now()}.banyan", key != null, state.phone) }
                val size = file.length()
                settings.setDrive { it.copy(last = System.currentTimeMillis(), size = size, trouble = null) }
                // The backup is safe by now, so a failed tidy-up is left for next time.
                runCatching {
                    drive(account) { api -> api.list().filter { it.phone == state.phone }.drop(DRIVE_KEEPS).forEach { api.delete(it.id) } }
                }
            } catch (e: DriveProblem) {
                val trouble = when (e) {
                    is DriveProblem.SignInNeeded, is DriveProblem.NotAllowed -> DriveTrouble.SIGN_IN
                    is DriveProblem.Full -> DriveTrouble.FULL
                    is DriveProblem.Refused -> null
                }
                settings.setDrive { it.copy(trouble = trouble) }
                throw e
            } finally {
                file.delete()
            }
        }
    }

    suspend fun list(account: String): List<DriveFile> = drive(account) { it.list() }

    suspend fun download(account: String, id: String, to: File) = drive(account) { it.download(id, to) }

    // A token can be turned down before it runs out, so that gets one more try with a new one.
    private suspend fun <T> drive(account: String, call: (DriveApi) -> T): T {
        val token = access.token(account)
        return try {
            runInterruptible(Dispatchers.IO) { call(DriveApi(token, base)) }
        } catch (_: DriveProblem.SignInNeeded) {
            access.forget(token)
            val fresh = access.token(account)
            runInterruptible(Dispatchers.IO) { call(DriveApi(fresh, base)) }
        }
    }
}
