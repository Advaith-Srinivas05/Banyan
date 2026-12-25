package io.github.advaithsrinivas05.banyan.ui.person

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.advaithsrinivas05.banyan.ui.common.AccentSwitch

/** The one switch for whether [name] stays in step with their phone contact; turning it back on asks first. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SyncSheet(name: String, on: Boolean, onDismiss: () -> Unit, onChange: (Boolean) -> Unit) {
    var asking by remember { mutableStateOf(false) }
    ModalBottomSheet(onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.navigationBarsPadding().padding(horizontal = 24.dp).padding(bottom = 16.dp)) {
            Text("Sync with Contacts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Row(
                Modifier
                    .fillMaxWidth()
                    .toggleable(on, role = Role.Switch) { if (it) asking = true else onChange(false) }
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Keep in step with the phone", style = MaterialTheme.typography.bodyLarge)
                    Text(name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                AccentSwitch(on)
            }
            Text(
                "Edits here change the phone contact, and edits on the phone come back here. Name, numbers, emails, " +
                    "addresses, dates, notes and photo.",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                "Turn it off to keep Banyan's copy separate. Nothing is deleted on either side.",
                Modifier.padding(top = 8.dp),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
    if (asking) {
        AlertDialog(
            onDismissRequest = { asking = false },
            title = { Text("Sync again?") },
            text = {
                Text("Numbers, emails and addresses from both sides are kept. For the name, birthday and notes, the phone's version wins.")
            },
            confirmButton = {
                TextButton({
                    asking = false
                    onChange(true)
                }) { Text("Sync") }
            },
            dismissButton = { TextButton({ asking = false }) { Text("Cancel") } }
        )
    }
}
