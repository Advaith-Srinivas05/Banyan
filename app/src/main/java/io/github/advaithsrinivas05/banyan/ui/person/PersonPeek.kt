package io.github.advaithsrinivas05.banyan.ui.person

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.domain.whatsAppUrl
import io.github.advaithsrinivas05.banyan.ui.common.Avatar
import io.github.advaithsrinivas05.banyan.ui.common.displayName
import io.github.advaithsrinivas05.banyan.ui.common.strokeIcon
import io.github.advaithsrinivas05.banyan.ui.theme.accentButtonColors
import io.github.advaithsrinivas05.banyan.ui.touch.LogIcon
import io.github.advaithsrinivas05.banyan.ui.touch.LogSheet
import io.github.advaithsrinivas05.banyan.ui.touch.LogViewModel
import io.github.advaithsrinivas05.banyan.ui.touch.talkedLabel

val ChatIcon = strokeIcon("WhatsApp", "M20 12a8 8 0 0 1-11.5 7.2L4 20l1-4.2A8 8 0 1 1 20 12z")

/** A second button under Profile in the peek sheet. */
class PeekAction(val icon: ImageVector, val label: String, val run: () -> Unit)

/**
 * The top of a person's peek sheet: photo and name on the left, Profile and an optional [action] on the right, and a
 * row of contact buttons (Call, SMS and WhatsApp when they have a [phone], and Log for anyone but you). [more] goes
 * underneath.
 */
@Composable
fun PersonPeek(
    person: Person,
    subtitle: String?,
    phone: String?,
    onProfile: () -> Unit,
    action: PeekAction? = null,
    color: Color = MaterialTheme.colorScheme.secondary,
    more: @Composable ColumnScope.() -> Unit = {}
) {
    val context = LocalContext.current
    val log: LogViewModel = hiltViewModel()
    val last by log.last.collectAsStateWithLifecycle()
    var logging by remember { mutableStateOf(false) }
    val talked = if (person.isMe) null else talkedLabel(last[person.id])
    Column(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Avatar(person, 64.dp, color = color)
            Column(Modifier.weight(1f)) {
                Text(person.displayName, style = MaterialTheme.typography.titleLarge)
                listOfNotNull(subtitle, talked).forEach {
                    Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val shape = Modifier.size(140.dp, 36.dp)
                val pad = PaddingValues(horizontal = 12.dp)
                Button(onProfile, shape, colors = accentButtonColors(), contentPadding = pad) {
                    Icon(Icons.Default.Person, null, Modifier.size(18.dp))
                    Text("Profile", Modifier.padding(start = 6.dp))
                }
                action?.let { a ->
                    OutlinedButton(a.run, shape, contentPadding = pad) {
                        Icon(a.icon, null, Modifier.size(18.dp))
                        Text(a.label, Modifier.padding(start = 6.dp))
                    }
                }
            }
        }
        if (phone != null || !person.isMe) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (phone != null) {
                    Contact(Icons.Default.Call, "Call") { context.open(Intent(Intent.ACTION_DIAL, "tel:$phone".toUri())) }
                    Contact(Icons.AutoMirrored.Filled.Send, "SMS") { context.open(Intent(Intent.ACTION_SENDTO, "smsto:$phone".toUri())) }
                    whatsAppUrl(phone)?.let { url ->
                        Contact(ChatIcon, "WhatsApp") { context.open(Intent(Intent.ACTION_VIEW, url.toUri())) }
                    }
                }
                if (!person.isMe) Contact(LogIcon, "Log") { logging = true }
            }
        }
        more()
    }
    if (logging) LogSheet(person, { logging = false }, viewModel = log)
}

@Composable
private fun RowScope.Contact(icon: ImageVector, label: String, onClick: () -> Unit) = FilledTonalButton(
    onClick,
    Modifier.weight(1f).height(60.dp),
    shape = RoundedCornerShape(16.dp),
    contentPadding = PaddingValues(4.dp)
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, null, Modifier.size(20.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}
