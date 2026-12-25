package io.github.advaithsrinivas05.banyan.ui.settings

import android.text.format.Formatter
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import io.github.advaithsrinivas05.banyan.data.AutoBackup
import io.github.advaithsrinivas05.banyan.data.BackupOften
import io.github.advaithsrinivas05.banyan.data.backup.FamilyImport
import io.github.advaithsrinivas05.banyan.ui.common.AccentSwitch
import io.github.advaithsrinivas05.banyan.ui.common.clockTime
import io.github.advaithsrinivas05.banyan.ui.common.strokeIcon
import io.github.advaithsrinivas05.banyan.ui.lock.AppLock
import io.github.advaithsrinivas05.banyan.ui.theme.accentButtonColors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

// Arrows point down into the phone and up out of it.
val SaveIcon = strokeIcon("Save", "M12 3v12M7 10l5 5l5-5M4 20h16")
internal val OpenIcon = strokeIcon("Restore", "M12 15V3M7 8l5-5l5 5M4 20h16")
private val UndoIcon = strokeIcon("Undo", "M9 7L4 12l5 5M4 12h10a6 6 0 0 1 6 6")
private val TableIcon = strokeIcon("Spreadsheet", "M4 5h16v14H4zM4 10h16M4 14.5h16M10 5v14")
private val FamilyIcon = strokeIcon("Family tree", "M9 3h6v5H9zM3 16h6v5H3zM15 16h6v5h-6zM12 8v4M6 16v-4h12v4")
private val FolderIcon = strokeIcon("Folder", "M3 6h6l2 2h10v11H3z")
private val FileIcon = strokeIcon("Backup", "M6 3h8l5 5v13H6zM14 3v5h5")

private const val MIN_PASSWORD = 8

/** "19 Dec 2026". */
internal fun dayOf(at: Long, pattern: String = "d MMM yyyy"): String =
    Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern(pattern))

private enum class Ask { NEW_PASSWORD, PASSWORD_OFF, UNDO }

/** Automatic backups and the password, then saving, exporting, restoring and importing. */
@Composable
internal fun BackupPage(snackbar: SnackbarHostState, onOpen: (NavKey) -> Unit, viewModel: BackupViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val last by viewModel.lastBackup.collectAsStateWithLifecycle()
    val protected by viewModel.passwordOn.collectAsStateWithLifecycle()
    val undoUntil by viewModel.undoUntil.collectAsStateWithLifecycle()
    val restored by viewModel.restored.collectAsStateWithLifecycle()
    val auto by viewModel.autoBackup.collectAsStateWithLifecycle()
    var ask by remember { mutableStateOf<Ask?>(null) }
    var drawer by remember { mutableStateOf(false) }
    val folder = remember(auto.folder) { viewModel.folderName(auto) }
    val pickTree =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { tree -> tree?.let(viewModel::pickFolder) }

    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        uri?.let(viewModel::save)
    }
    val vcf = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/x-vcard")) { uri ->
        uri?.let(viewModel::exportContacts)
    }
    val csv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri?.let(viewModel::exportSpreadsheet)
    }
    val ged = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        uri?.let(viewModel::exportFamily)
    }
    val pickFamily = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let(viewModel::openFamily) }
    val pick = rememberBackupPicker(viewModel)
    val saveNow = { save.launch("Banyan ${LocalDate.now()}.banyan") }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { m ->
            val result = snackbar.showSnackbar(m.text, if (m.saveAgain) "Save a backup" else null, withDismissAction = true)
            if (result == SnackbarResult.ActionPerformed) saveNow()
        }
    }
    LaunchedEffect(restored) {
        restored?.let {
            viewModel.restoredShown()
            onOpen(it)
        }
    }

    // Whoever holds an unlocked phone mustn't be able to leave future backups open unnoticed.
    val asOwner = { then: () -> Unit ->
        if (activity != null && AppLock.available(context)) AppLock.ask(activity, "Confirm it's you", then) else then()
    }

    SettingsGroup("Keep it safe", first = true) {
        ClickRow(
            "Automatic backups",
            when {
                !auto.on -> "Off"
                auto.failed -> "Couldn't save last time"
                else -> "${auto.often.label} to $folder"
            },
            FolderIcon,
            warn = auto.on && auto.failed
        ) { drawer = true }
        SettingRow(
            "Password",
            if (protected) "On for every new backup" else "Anyone can open backups",
            LockIcon,
            modifier = Modifier.clickable(onClickLabel = if (protected) "Change password" else "Set a password") {
                if (protected) asOwner { ask = Ask.NEW_PASSWORD } else ask = Ask.NEW_PASSWORD
            }
        ) {
            AccentSwitch(
                protected,
                { ask = if (it) Ask.NEW_PASSWORD else Ask.PASSWORD_OFF },
                Modifier.semantics { contentDescription = "Password" }
            )
        }
    }
    SettingsGroup("Export") {
        ClickRow(
            "Save a backup",
            last?.let {
                "Everything, as one file. Last ${dayOf(it, "d MMM")}."
            } ?: "Everything, as one file",
            SaveIcon,
            onClick = saveNow
        )
        ClickRow("Contacts", "A .vcf file for contacts apps", ContactIcon) { vcf.launch("Banyan contacts ${LocalDate.now()}.vcf") }
        ClickRow("Spreadsheet", "A .csv file, one row per person", TableIcon) { csv.launch("Banyan people ${LocalDate.now()}.csv") }
        ClickRow("Family tree", "A .ged file for genealogy apps", FamilyIcon) { ged.launch("Banyan family ${LocalDate.now()}.ged") }
    }
    Text(
        "Exported files aren't password protected.",
        Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    SettingsGroup("Import") {
        ClickRow("Restore a backup", "Replaces what's in Banyan now", OpenIcon, onClick = pick)
        ClickRow("Family tree", "Adds the people in a .ged file", FamilyIcon) { pickFamily.launch(arrayOf("*/*")) }
        undoUntil?.let { until -> ClickRow("Undo last restore or import", "Until ${dayOf(until)}", UndoIcon) { ask = Ask.UNDO } }
    }
    if (drawer) {
        AutoBackupSheet(auto, folder, viewModel::changeAuto, { pickTree.launch(null) }, viewModel::backUpNow) {
            drawer =
                false
        }
    }

    val close = { ask = null }
    when (ask) {
        Ask.NEW_PASSWORD -> PasswordSheet(changing = protected, onDismiss = close) {
            close()
            viewModel.setPassword(it)
        }
        Ask.PASSWORD_OFF -> Confirm(
            "Turn off the password?",
            "New backups can be opened by anyone with the file. Older backups still need the old password.",
            "Turn off",
            close
        ) { asOwner(viewModel::clearPassword) }
        Ask.UNDO -> Confirm(
            "Undo the last restore or import?",
            "Banyan goes back to how it was before it. Changes you made since then are lost.",
            "Undo",
            close,
            viewModel::undoRestore
        )
        null -> Unit
    }
    RestoreDialogs(viewModel)
}

@Composable
private fun Confirm(title: String, text: String, action: String, onDismiss: () -> Unit, onConfirm: () -> Unit) = AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = { Text(text) },
    confirmButton = {
        TextButton({
            onDismiss()
            onConfirm()
        }) { Text(action) }
    },
    dismissButton = { TextButton(onDismiss) { Text("Cancel") } }
)

/** Opens Android's file picker for a backup. Any type is shown, since phones don't know what a .banyan file is. */
@Composable
fun rememberBackupPicker(viewModel: BackupViewModel): () -> Unit {
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let { viewModel.open(it) } }
    return { pick.launch(arrayOf("*/*")) }
}

/** The password, question and progress that follow picking a backup. */
@Composable
fun RestoreDialogs(viewModel: BackupViewModel) {
    val step by viewModel.step.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    when (val s = step) {
        is RestoreStep.Password -> OpenPasswordDialog(s.wrong, viewModel::cancelRestore) { viewModel.open(s.uri, it) }
        is RestoreStep.Confirm -> RestoreDialog(
            madeAt = s.opened.backup.madeAt,
            holds = "${people(s.opened.people)}, ${count(s.opened.groups, "group")}, ${count(s.opened.photoCount, "photo")}",
            peopleNow = s.peopleNow,
            onCancel = viewModel::cancelRestore
        ) { viewModel.restore(s.opened) }
        is RestoreStep.AddFamily -> FamilyDialog(s.found, viewModel::cancelRestore) { viewModel.addFamily(s.found) }
        null -> Unit
    }
    busy?.let { doing ->
        AlertDialog(
            onDismissRequest = {},
            confirmButton = {},
            properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
            text = {
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(28.dp))
                    Text(doing, style = MaterialTheme.typography.bodyLarge)
                }
            }
        )
    }
}

internal fun people(n: Int) = count(n, "person", "people")

@Composable
internal fun OpenPasswordDialog(wrong: Boolean, onCancel: () -> Unit, onOpen: (String) -> Unit) {
    var typed by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("Enter the password") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("This backup was saved with one.")
                PasswordField(
                    typed,
                    { typed = it },
                    "Password",
                    "That password doesn't open this file.".takeIf { wrong && typed.isEmpty() },
                    onDone = { if (typed.isNotEmpty()) onOpen(typed) }
                )
            }
        },
        confirmButton = { TextButton({ onOpen(typed) }, enabled = typed.isNotEmpty()) { Text("Open") } },
        dismissButton = { TextButton(onCancel) { Text("Cancel") } }
    )
}

/** [peopleNow] is 0 before setup, when there is nothing to replace or undo. */
@Composable
internal fun RestoreDialog(madeAt: Long, holds: String, peopleNow: Int, onCancel: () -> Unit, onRestore: () -> Unit) = AlertDialog(
    onDismissRequest = onCancel,
    title = { Text("Restore this backup?") },
    text = {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Surface(
                Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(Modifier.padding(16.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
                    Icon(FileIcon, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(
                            "${dayOf(
                                madeAt
                            )}, ${clockTime(
                                LocalContext.current,
                                Instant.ofEpochMilli(madeAt).atZone(ZoneId.systemDefault()).toLocalTime()
                            )}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(holds, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            if (peopleNow > 0) {
                val now = if (peopleNow == 1) "person" else "$peopleNow people"
                Text("It replaces the $now in Banyan now. You can undo it for 7 days.")
            }
        }
    },
    confirmButton = { TextButton(onRestore) { Text("Restore") } },
    dismissButton = { TextButton(onCancel) { Text("Cancel") } }
)

@Composable
internal fun FamilyDialog(found: FamilyImport, onCancel: () -> Unit, onAdd: () -> Unit) = AlertDialog(
    onDismissRequest = onCancel,
    title = { Text("Add this family tree?") },
    text = {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("It adds ${people(found.add.people.size)} and ${count(found.add.relationships.size, "family link")}.")
            if (found.matched.isNotEmpty()) {
                val names = found.matched.take(5).map { listOfNotNull(it.firstName, it.lastName).joinToString(" ") }
                val more = found.matched.size - names.size
                val all = if (more > 0) names + "$more more" else names
                val list = if (all.size == 1) all[0] else all.dropLast(1).joinToString(", ") + " and " + all.last()
                Text("Already in Banyan, so their details stay as they are: $list.")
            }
            Text("You can undo it for 7 days.")
        }
    },
    confirmButton = { TextButton(onAdd) { Text("Add") } },
    dismissButton = { TextButton(onCancel) { Text("Cancel") } }
)

@Composable
private fun PasswordField(
    value: String,
    onValue: (String) -> Unit,
    label: String,
    error: String?,
    last: Boolean = true,
    onDone: () -> Unit = {}
) = OutlinedTextField(
    value,
    onValue,
    Modifier.fillMaxWidth(),
    label = { Text(label) },
    isError = error != null,
    supportingText = error?.let { { Text(it) } },
    singleLine = true,
    visualTransformation = PasswordVisualTransformation(),
    keyboardOptions = KeyboardOptions(
        autoCorrectEnabled = false,
        keyboardType = KeyboardType.Password,
        imeAction = if (last) ImeAction.Done else ImeAction.Next
    ),
    keyboardActions = if (last) KeyboardActions(onDone = { onDone() }) else KeyboardActions.Default
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PasswordSheet(changing: Boolean, onDismiss: () -> Unit, onSet: (String) -> Unit) =
    ModalBottomSheet(onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        NewPassword(changing, onDismiss, onSet)
    }

/** Typed twice, since it can't be recovered. Not saved over a restart, so it never lands in the saved state. */
@Composable
internal fun NewPassword(changing: Boolean, onDismiss: () -> Unit, onSet: (String) -> Unit) {
    var first by remember { mutableStateOf("") }
    var second by remember { mutableStateOf("") }
    val ready = first.length >= MIN_PASSWORD && first == second
    Column(
        Modifier.verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .imePadding()
            .padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            if (changing) "Change password" else "Set a password",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            "Banyan can't recover it. If you lose both this phone and the password, your backups can't be opened.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        PasswordField(first, { first = it }, "Password, at least $MIN_PASSWORD characters", null, last = false)
        PasswordField(
            second,
            { second = it },
            "Same password again",
            "These don't match".takeIf { second.length >= first.length && second != first }
        ) { if (ready) onSet(first) }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.End), Alignment.CenterVertically) {
            TextButton(onDismiss) { Text("Cancel") }
            Button({ onSet(first) }, enabled = ready, colors = accentButtonColors()) { Text(if (changing) "Change" else "Turn on") }
        }
    }
}

/** Automatic backups: on or off, how often, the folder and how many to keep, and one now. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AutoBackupSheet(
    auto: AutoBackup,
    folder: String?,
    onChange: ((AutoBackup) -> AutoBackup) -> Unit,
    onPickFolder: () -> Unit,
    onBackUpNow: () -> Unit,
    onDismiss: () -> Unit
) = ModalBottomSheet(onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
    Column(Modifier.navigationBarsPadding().padding(bottom = 16.dp)) {
        Text("Automatic backups", Modifier.padding(horizontal = 24.dp), style = MaterialTheme.typography.headlineSmall)
        Text(
            when {
                auto.failed -> "Couldn't save. Pick a folder again."
                auto.last != null -> "Last one ${dayOf(auto.last)}, ${Formatter.formatShortFileSize(LocalContext.current, auto.size)}"
                else -> "None yet"
            },
            Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
            color = if (auto.failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
        )
        SwitchRow("Back up by itself", null, auto.on, FolderIcon) { on ->
            if (on && auto.folder == null) onPickFolder() else onChange { it.copy(on = on) }
        }
        Text(
            "How often",
            Modifier.padding(start = 24.dp, top = 8.dp, bottom = 8.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
            BackupOften.entries.forEachIndexed { i, o ->
                SegmentedButton(
                    auto.often == o,
                    { onChange { it.copy(often = o) } },
                    SegmentedButtonDefaults.itemShape(i, BackupOften.entries.size)
                ) { Text(o.label) }
            }
        }
        ClickRow("Folder", folder ?: "None picked", trailing = {
            Text(
                "Change",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }, onClick = onPickFolder)
        SettingRow("Keep the last", "Older ones are deleted") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton({
                    onChange { it.copy(keep = (it.keep - 1).coerceAtLeast(1)) }
                }, enabled = auto.keep > 1) { Text("−", style = MaterialTheme.typography.titleLarge) }
                Text(
                    "${auto.keep}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                IconButton({
                    onChange { it.copy(keep = (it.keep + 1).coerceAtMost(MAX_KEEP)) }
                }, enabled = auto.keep < MAX_KEEP) { Text("+", style = MaterialTheme.typography.titleLarge) }
            }
        }
        Button(
            onBackUpNow,
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp).height(48.dp),
            enabled = auto.folder != null,
            colors = accentButtonColors()
        ) { Text("Back up now") }
    }
}

private const val MAX_KEEP = 30
