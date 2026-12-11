package io.github.advaithsrinivas05.banyan.ui.phone

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.advaithsrinivas05.banyan.ui.settings.ContactIcon
import io.github.advaithsrinivas05.banyan.ui.settings.LockIcon
import io.github.advaithsrinivas05.banyan.ui.settings.SyncIcon
import io.github.advaithsrinivas05.banyan.ui.theme.accentButtonColors

/**
 * The second setup step. Android's prompt only comes after Allow here. [onAllowed] runs once access is granted;
 * [onDone] finishes setup with contacts left off.
 */
@Composable
fun ContactsOfferScreen(onAllowed: () -> Unit, onDone: () -> Unit) {
    var refused by rememberSaveable { mutableStateOf(false) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { if (it) onAllowed() else refused = true }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.safeDrawingPadding().padding(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Spacer(Modifier.weight(1f))
            Icon(ContactIcon, null, Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
            Text("Find people from your contacts?", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            Text(
                "Pick who to add, and link people you already have so their numbers stay current.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Point(ContactIcon, "Banyan only reads your contacts. It never changes them.")
            Point(LockIcon, "Nothing leaves your phone.")
            Point(SyncIcon, "Turn it off any time in Settings, under Phone.")
            Spacer(Modifier.weight(1f))
            if (refused) {
                Text("Contacts stay off. You can turn them on in Settings, under Phone.", style = MaterialTheme.typography.bodyMedium)
                Button(onDone, Modifier.fillMaxWidth(), colors = accentButtonColors()) { Text("Continue") }
            } else {
                Button({ ask.launch(Manifest.permission.READ_CONTACTS) }, Modifier.fillMaxWidth(), colors = accentButtonColors()) {
                    Text("Allow")
                }
                TextButton({ refused = true }, Modifier.fillMaxWidth()) { Text("Not now") }
            }
        }
    }
}

@Composable
private fun Point(icon: ImageVector, text: String) = Row(verticalAlignment = Alignment.CenterVertically) {
    Icon(icon, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
    Text(text, Modifier.padding(start = 14.dp), style = MaterialTheme.typography.bodyMedium)
}
