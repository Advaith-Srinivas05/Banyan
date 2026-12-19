package io.github.advaithsrinivas05.banyan.ui.settings

import android.Manifest
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.backup.BackupPassword
import io.github.advaithsrinivas05.banyan.data.backup.BackupProblem
import io.github.advaithsrinivas05.banyan.data.backup.Backups
import io.github.advaithsrinivas05.banyan.data.backup.OpenedBackup
import io.github.advaithsrinivas05.banyan.data.backup.WasOn
import io.github.advaithsrinivas05.banyan.data.backup.nowOn
import io.github.advaithsrinivas05.banyan.data.backup.writeCsv
import io.github.advaithsrinivas05.banyan.data.backup.writeVCards
import io.github.advaithsrinivas05.banyan.data.repo.PhoneSync
import io.github.advaithsrinivas05.banyan.ui.nav.RestoredRoute
import io.github.advaithsrinivas05.banyan.work.Reminders
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Where a restore has got to, once a file is picked. */
sealed interface RestoreStep {
    /** [uri] is encrypted; [wrong] after a password that didn't open it. */
    data class Password(val uri: Uri, val wrong: Boolean = false) : RestoreStep

    /** Ready to replace the [peopleNow] people in Banyan. */
    class Confirm(val opened: OpenedBackup, val peopleNow: Int) : RestoreStep
}

/** Something to say; [saveAgain] offers to save a backup, since older ones aren't covered by what changed. */
class BackupMessage(val text: String, val saveAgain: Boolean = false)

@HiltViewModel
class BackupViewModel
@Inject
constructor(
    @ApplicationContext private val context: Context,
    private val settings: AppSettings,
    private val backups: Backups,
    private val password: BackupPassword,
    private val sync: PhoneSync
) : ViewModel() {
    val lastBackup = settings.lastBackup
    val passwordOn = password.isOn
    val undoUntil = backups.undoUntil

    /** What is being done now, for the dialog that keeps the app still meanwhile. */
    val busy = MutableStateFlow<String?>(null)
    val step = MutableStateFlow<RestoreStep?>(null)

    /** The page to show after a restore, until [restoredShown]. */
    val restored = MutableStateFlow<RestoredRoute?>(null)

    private val said = Channel<BackupMessage>(Channel.BUFFERED)
    val messages = said.receiveAsFlow()

    private fun work(doing: String, failed: String, block: suspend () -> Unit) {
        if (busy.value != null) return
        busy.value = doing
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                said.send(BackupMessage((e as? BackupProblem)?.message ?: failed))
            } finally {
                busy.value = null
            }
        }
    }

    fun save(uri: Uri) = work("Saving the backup", "Couldn't save the backup there. Try another place.") {
        backups.save(uri)
        said.send(BackupMessage("Backup saved"))
    }

    fun exportContacts(uri: Uri) = export(uri) { writeVCards(backups.tables(), it) }

    fun exportSpreadsheet(uri: Uri) = export(uri) { writeCsv(backups.tables(), it) }

    private fun export(uri: Uri, write: suspend (Appendable) -> Unit) =
        work("Exporting", "Couldn't save the file there. Try another place.") {
            backups.writeTo(uri) { out -> out.bufferedWriter().use { write(it) } }
            said.send(BackupMessage("File saved"))
        }

    fun setPassword(new: String) = work("Setting the password", "Couldn't set the password. Try again.") {
        val changed = password.isOn.value
        withContext(Dispatchers.IO) { password.set(new) }
        said.send(
            BackupMessage(if (changed) "Older backups still need the old password" else "New backups need the password", saveAgain = true)
        )
    }

    fun clearPassword() {
        password.clear()
        viewModelScope.launch { said.send(BackupMessage("Older backups still need the old password", saveAgain = true)) }
    }

    /** Reads the backup at [uri], then asks for its password or whether to go ahead. */
    fun open(uri: Uri, typed: String? = null) = work("Opening the backup", "Couldn't open that file.") {
        step.value = null
        step.value = try {
            val opened = backups.open(uri, typed)
            RestoreStep.Confirm(opened, backups.tables().people.size)
        } catch (_: BackupProblem.NeedsPassword) {
            RestoreStep.Password(uri)
        } catch (_: BackupProblem.WrongPassword) {
            RestoreStep.Password(uri, wrong = true)
        }
    }

    fun cancelRestore() {
        step.value = null
        backups.close()
    }

    fun restore(opened: OpenedBackup) {
        step.value = null
        work("Restoring", "Couldn't restore the backup. Nothing was changed.") {
            backups.restore(opened, ::allowed)
            Reminders.schedule(context, settings)
            // Brings linked people up to date with the phone.
            viewModelScope.launch { sync.run() }
            val on = opened.backup.settings.on - settings.nowOn()
            restored.value = RestoredRoute(opened.people, opened.groups, opened.photoCount, on)
        }
    }

    private fun allowed(w: WasOn) = when (w) {
        WasOn.DATE_REMINDERS, WasOn.KEEP_IN_TOUCH -> notificationsAllowed(context) && Reminders.canSchedule(context)
        WasOn.CONTACTS -> hasPermission(context, Manifest.permission.READ_CONTACTS)
        WasOn.CALL_LOG -> hasPermission(context, Manifest.permission.READ_CALL_LOG)
        WasOn.TEXTS -> hasPermission(context, Manifest.permission.READ_SMS)
        WasOn.CALENDARS, WasOn.APP_LOCK -> true
    }

    fun restoredShown() {
        restored.value = null
    }

    fun undoRestore() = work("Undoing the restore", "Couldn't undo the restore. Nothing was changed.") {
        backups.undoRestore()
        Reminders.schedule(context, settings)
        said.send(BackupMessage("Restore undone"))
    }
}
