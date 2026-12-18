package io.github.advaithsrinivas05.banyan.ui.settings

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Shortcuts for testing, opened from a row only debug builds show. */
@Composable
internal fun DebugSettings(viewModel: SettingsViewModel, onMessage: (String) -> Unit) {
    var confirmSample by remember { mutableStateOf(false) }
    Spacer(Modifier.height(16.dp))
    SettingsGroup(null) {
        ClickRow("Replace data with sample family", "Deletes everyone, then adds the sample") { confirmSample = true }
        ClickRow("Add test relatives", "About 34 relatives around your family") { viewModel.growFamily() }
        ClickRow("Send today's reminders now", "Dates and keep in touch, even if sent today") { viewModel.runNow() }
        ClickRow("Read the phone now", "Contacts, calls, texts and calendars") { viewModel.readPhone { onMessage(readMessage(it)) } }
        ClickRow("Show first-run setup again", "Next time the app opens") {
            viewModel.showOfferAgain()
            onMessage("Themes and permissions show next time Banyan opens")
        }
    }
    if (confirmSample) {
        AlertDialog(
            onDismissRequest = { confirmSample = false },
            title = { Text("Replace all data?") },
            text = { Text("Everyone you added, their photos and your own tags will be deleted, then a sample family is added.") },
            confirmButton = {
                TextButton({
                    confirmSample = false
                    viewModel.loadSample()
                }) { Text("Replace") }
            },
            dismissButton = { TextButton({ confirmSample = false }) { Text("Cancel") } }
        )
    }
}
