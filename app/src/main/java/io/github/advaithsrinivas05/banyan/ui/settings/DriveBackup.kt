package io.github.advaithsrinivas05.banyan.ui.settings

import android.text.format.Formatter
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.advaithsrinivas05.banyan.data.DriveOften
import io.github.advaithsrinivas05.banyan.data.DriveSettings
import io.github.advaithsrinivas05.banyan.data.DriveTrouble
import io.github.advaithsrinivas05.banyan.data.backup.DRIVE_KEEPS
import io.github.advaithsrinivas05.banyan.data.backup.DriveFile
import io.github.advaithsrinivas05.banyan.ui.common.strokeIcon

internal val CloudIcon = strokeIcon("Google Drive", "M7 19a5 5 0 0 1-.6-9.96A6 6 0 0 1 18 10a4.5 4.5 0 0 1-.5 9z")
private val WifiIcon = strokeIcon("Mobile data", "M2 9a15 15 0 0 1 20 0M5.5 12.5a10 10 0 0 1 13 0M9 16a5 5 0 0 1 6 0M12 19.5h.01")

private const val WHEN = "d MMM yyyy, HH:mm"

/** Backing up to Google Drive, off until it's turned on, and restoring from there. */
@Composable
internal fun DriveGroup(
    drive: DriveSettings,
    onSwitch: (Boolean) -> Unit,
    onBackUp: () -> Unit,
    onChange: ((DriveSettings) -> DriveSettings) -> Unit,
    onRestore: () -> Unit
) {
    val context = LocalContext.current
    var picking by remember { mutableStateOf(false) }
    SettingsGroup("Google Drive") {
        SwitchRow("Back up to Google Drive", drive.account ?: "Off", drive.account != null, CloudIcon, onChange = onSwitch)
        if (drive.account != null) {
            if (drive.trouble == DriveTrouble.SIGN_IN) {
                ClickRow(drive.trouble.label, "Backups have stopped until you do", warn = true) { onSwitch(true) }
            }
            val last = drive.last?.let { "Last backup ${dayOf(it, WHEN)}, ${Formatter.formatShortFileSize(context, drive.size)}" }
            val full = drive.trouble?.takeIf { it == DriveTrouble.FULL }?.label
            ClickRow("Back up now", full ?: last ?: "Nothing backed up yet", OpenIcon, warn = full != null, onClick = onBackUp)
            ClickRow("How often", drive.often.label, ClockIcon) { picking = true }
            if (drive.often != DriveOften.NEVER) {
                SwitchRow(
                    "Use mobile data",
                    if (drive.mobileData) "Wi-Fi or mobile data" else "Off. Waits for Wi-Fi.",
                    drive.mobileData,
                    WifiIcon
                ) { on -> onChange { it.copy(mobileData = on) } }
            }
        }
        ClickRow("Restore from Google Drive", "Replaces what's in Banyan now", SaveIcon, onClick = onRestore)
    }
    Text(
        "Backups go in a Banyan folder in your Drive. Set a password below, or anyone who gets into your Google account can open them.",
        Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    if (picking) {
        PickSheet(
            "How often",
            DriveOften.entries.map { PickOption(it, it.label) },
            drive.often,
            { picking = false },
            "Drive keeps this phone's last $DRIVE_KEEPS backups. Older ones are deleted."
        ) { often -> onChange { it.copy(often = often) } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RowsSheet(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) =
    ModalBottomSheet(onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 8.dp).padding(bottom = 16.dp)) {
            Text(
                title,
                Modifier.padding(horizontal = 16.dp),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            content()
        }
    }

/** The backups in [account]'s Drive, newest first; a tap picks one. */
@Composable
internal fun DriveFilesSheet(account: String, files: List<DriveFile>, onDismiss: () -> Unit, onPick: (DriveFile) -> Unit) =
    RowsSheet("Restore from Google Drive", onDismiss) { DriveFiles(account, files, onPick) }

@Composable
internal fun DriveFiles(account: String, files: List<DriveFile>, onPick: (DriveFile) -> Unit) {
    val context = LocalContext.current
    Text(
        if (files.isEmpty()) "No Banyan backups in $account." else account,
        Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    files.forEach { f ->
        val size = Formatter.formatShortFileSize(context, f.size)
        ListItem(
            headlineContent = { Text(dayOf(f.madeAt, WHEN)) },
            supportingContent = { Text(if (f.locked) "$size, needs a password" else size) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            modifier = Modifier.clickable { onPick(f) }
        )
    }
}

/** Where the backup to restore is, asked before setup. */
@Composable
fun RestoreFromSheet(onDrive: () -> Unit, onFile: () -> Unit, onDismiss: () -> Unit) = RowsSheet("Restore a backup", onDismiss) {
    ClickRow("From Google Drive", "Sign in to find your backups", CloudIcon) {
        onDismiss()
        onDrive()
    }
    ClickRow("From a file", "A .banyan file on this phone", OpenIcon) {
        onDismiss()
        onFile()
    }
}
