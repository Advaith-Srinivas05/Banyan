package io.github.advaithsrinivas05.banyan.ui.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.auth.api.identity.AuthorizationResult
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.DriveSettings
import io.github.advaithsrinivas05.banyan.data.DriveTrouble
import io.github.advaithsrinivas05.banyan.data.backup.BackupPassword
import io.github.advaithsrinivas05.banyan.data.backup.BackupProblem
import io.github.advaithsrinivas05.banyan.data.backup.Backups
import io.github.advaithsrinivas05.banyan.data.backup.DriveAccess
import io.github.advaithsrinivas05.banyan.data.backup.DriveBackups
import io.github.advaithsrinivas05.banyan.data.backup.DriveFile
import io.github.advaithsrinivas05.banyan.data.backup.DriveProblem
import io.github.advaithsrinivas05.banyan.data.backup.FamilyImport
import io.github.advaithsrinivas05.banyan.data.backup.OpenedBackup
import io.github.advaithsrinivas05.banyan.data.backup.WasOn
import io.github.advaithsrinivas05.banyan.data.backup.nowOn
import io.github.advaithsrinivas05.banyan.data.backup.writeCsv
import io.github.advaithsrinivas05.banyan.data.backup.writeGedcom
import io.github.advaithsrinivas05.banyan.data.backup.writeVCards
import io.github.advaithsrinivas05.banyan.data.repo.PhoneSync
import io.github.advaithsrinivas05.banyan.ui.nav.RestoredRoute
import io.github.advaithsrinivas05.banyan.work.DriveJob
import io.github.advaithsrinivas05.banyan.work.Reminders
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Where a restore or import has got to, once a file is picked. */
sealed interface RestoreStep {
    /** [uri] is encrypted; [wrong] after a password that didn't open it. */
    data class Password(val uri: Uri, val wrong: Boolean = false) : RestoreStep

    /** Ready to replace the [peopleNow] people in Banyan. */
    class Confirm(val opened: OpenedBackup, val peopleNow: Int) : RestoreStep

    /** Ready to add what a family tree file holds. */
    class AddFamily(val found: FamilyImport) : RestoreStep

    /** Pick one of the backups in [account]'s Drive. */
    class PickDrive(val account: String, val files: List<DriveFile>) : RestoreStep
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
    private val drive: DriveBackups,
    private val access: DriveAccess,
    private val sync: PhoneSync
) : ViewModel() {
    val lastBackup = settings.lastBackup
    val passwordOn = password.isOn
    val undoUntil = backups.undoUntil
    val driveSettings = settings.drive

    /** Google's page for picking an account and allowing Banyan to use its Drive. */
    private val pages = Channel<IntentSender>(Channel.BUFFERED)
    val signInPages = pages.receiveAsFlow()

    /** What to do with the account once signed in. */
    private var signedInTo: (suspend (String) -> Unit)? = null
    private val fromDrive = File(context.cacheDir, "drive-in.banyan")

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
                said.send(BackupMessage((e as? BackupProblem ?: e as? DriveProblem)?.message ?: failed))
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

    fun exportFamily(uri: Uri) = export(uri) { writeGedcom(backups.tables(), it) }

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
    fun open(uri: Uri, typed: String? = null) = work("Opening the backup", "Couldn't open that file.") { read(uri, typed) }

    private suspend fun read(uri: Uri, typed: String? = null) {
        step.value = null
        step.value = try {
            val opened = backups.open(uri, typed)
            RestoreStep.Confirm(opened, backups.tables().people.size)
        } catch (_: BackupProblem.NeedsPassword) {
            RestoreStep.Password(uri)
        } catch (_: BackupProblem.WrongPassword) {
            RestoreStep.Password(uri, wrong = true)
        }
        // Once opened, what it holds has been copied out.
        if (step.value is RestoreStep.Confirm) fromDrive.delete()
    }

    fun cancelRestore() {
        step.value = null
        backups.close()
        fromDrive.delete()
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
        WasOn.CALENDARS, WasOn.APP_LOCK, WasOn.DRIVE, WasOn.ADD_DATES -> true
    }

    /** Reads the family tree at [uri], then asks whether to add it. */
    fun openFamily(uri: Uri) = work("Opening the family tree", "Couldn't open that file.") {
        val found = backups.openFamily(uri)
        if (found.isEmpty) {
            said.send(BackupMessage("Everyone in that file is already in Banyan"))
        } else {
            step.value =
                RestoreStep.AddFamily(found)
        }
    }

    fun addFamily(found: FamilyImport) {
        step.value = null
        work("Adding the family tree", "Couldn't add the family tree. Nothing was changed.") {
            backups.add(found.add)
            val added = if (found.add.people.isEmpty()) "Missing links and dates added" else "Added ${people(found.add.people.size)}"
            // The tree only draws people it can reach from you.
            said.send(BackupMessage(if (found.matched.isEmpty()) "$added. Link one of them to you to see them in your tree." else added))
        }
    }

    fun restoredShown() {
        restored.value = null
    }

    fun undoRestore() = work("Undoing", "Couldn't undo it. Nothing was changed.") {
        backups.undoRestore()
        Reminders.schedule(context, settings)
        said.send(BackupMessage("Undone"))
    }

    private fun signIn(then: suspend (String) -> Unit) = work("Signing in to Google", SIGN_IN_FAILED) {
        signedInTo = then
        val answer = access.ask()
        val page = answer.pendingIntent
        if (answer.hasResolution() && page != null) pages.send(page.intentSender) else finishSignIn(answer)
    }

    /** What Google's page gave back, null if it was left without an answer. */
    fun signedIn(data: Intent?) {
        if (data != null) work("Signing in to Google", SIGN_IN_FAILED) { finishSignIn(access.answer(data)) }
    }

    private suspend fun finishSignIn(answer: AuthorizationResult) {
        val then = signedInTo ?: return
        signedInTo = null
        then(drive.email(access.token(answer)))
    }

    /** Turns Drive backup on, or signs in again if Google stopped accepting the last one. */
    fun turnOnDrive() = signIn { account ->
        changeDrive {
            if (it.account ==
                account
            ) {
                it.copy(trouble = null)
            } else {
                DriveSettings(account, it.often, it.mobileData, System.currentTimeMillis(), phone = it.phone)
            }
        }
        said.send(BackupMessage("Signed in as $account"))
    }

    fun turnOffDrive() {
        changeDrive { it.copy(account = null, trouble = null) }
        viewModelScope.launch { said.send(BackupMessage("Backups already in Drive stay there")) }
    }

    fun changeDrive(change: (DriveSettings) -> DriveSettings) {
        settings.setDrive(change)
        DriveJob.schedule(context, settings)
    }

    fun backUpToDrive() = work("Backing up to Google Drive", "Couldn't reach Google Drive. Check your connection.") {
        drive.backUp()
        said.send(BackupMessage("Backed up to Google Drive"))
    }

    /** Lists the backups in Drive, signing in first if need be. */
    fun pickFromDrive() {
        val account = driveSettings.value.run { account.takeIf { trouble != DriveTrouble.SIGN_IN } } ?: return signIn(::listDrive)
        work("Looking in Google Drive", "Couldn't reach Google Drive. Check your connection.") { listDrive(account) }
    }

    private suspend fun listDrive(account: String) {
        step.value = RestoreStep.PickDrive(account, drive.list(account))
    }

    fun openFromDrive(account: String, file: DriveFile) = work("Getting the backup", "Couldn't get the backup. Check your connection.") {
        step.value = null
        drive.download(account, file.id, fromDrive)
        read(Uri.fromFile(fromDrive))
    }

    private companion object {
        const val SIGN_IN_FAILED = "Couldn't sign in to Google."
    }
}
