package io.github.advaithsrinivas05.banyan.ui.person

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.domain.whatsAppUrl
import io.github.advaithsrinivas05.banyan.ui.common.Avatar
import io.github.advaithsrinivas05.banyan.ui.common.dial
import io.github.advaithsrinivas05.banyan.ui.common.displayName
import io.github.advaithsrinivas05.banyan.ui.common.message
import io.github.advaithsrinivas05.banyan.ui.common.strokeIcon
import io.github.advaithsrinivas05.banyan.ui.theme.accentButtonColors
import io.github.advaithsrinivas05.banyan.ui.touch.LogViewModel
import io.github.advaithsrinivas05.banyan.ui.touch.talkedLabel
import javax.inject.Inject
import kotlinx.coroutines.launch

val ChatIcon = strokeIcon("WhatsApp", "M20 12a8 8 0 0 1-11.5 7.2L4 20l1-4.2A8 8 0 1 1 20 12z")
private val ActivityIcon = strokeIcon("Activity", "M3 12a9 9 0 1 0 2.6-6.4L3 8M3 3v5h5M12 7v5l3 2")

/** A second button under Profile in the peek sheet. */
class PeekAction(val icon: ImageVector, val label: String, val run: () -> Unit)

/**
 * The top of a person's peek sheet: photo and name on the left, Profile and an optional [action] on the right, and a
 * row of contact buttons: Call, SMS and WhatsApp (greyed, to add a number, when someone has no [phone]) and Activity, which
 * [onActivity] opens. You get the first three only, and only with a number. [more] goes underneath.
 */
@Composable
fun PersonPeek(
    person: Person,
    subtitle: String?,
    phone: String?,
    onProfile: () -> Unit,
    onActivity: () -> Unit,
    action: PeekAction? = null,
    color: Color = MaterialTheme.colorScheme.secondary,
    more: @Composable ColumnScope.() -> Unit = {}
) {
    val context = LocalContext.current
    val log: LogViewModel = hiltViewModel()
    val last by log.last.collectAsStateWithLifecycle()
    val numbers: AddNumberViewModel = hiltViewModel()
    var adding by remember { mutableStateOf<Reach?>(null) }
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
            val buttons = buildList<@Composable RowScope.() -> Unit> {
                Reach.entries.forEach { r ->
                    val intent = phone?.let(r.intent)
                    when {
                        intent != null -> add { Contact(r.icon, r.label) { context.open(intent) } }
                        !person.isMe -> add { MissingNumber(r.icon, r.label) { adding = r } }
                    }
                }
                if (!person.isMe) add { Contact(ActivityIcon, "Activity", onActivity) }
            }
            // Four labels don't fit across at large text sizes, so they wrap to two per row.
            val perRow = if (LocalDensity.current.fontScale > 1.3f) 2 else 4
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                buttons.chunked(perRow).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { row.forEach { it() } }
                }
            }
        }
        more()
    }
    adding?.let { r ->
        AddNumberSheet(person, r, { adding = null }) { number ->
            numbers.add(person.id, number)
            adding = null
            r.intent(number)?.let(context::open)
        }
    }
}

/** The contact buttons, and what Save does in the add-number sheet when the person has no number yet. */
private enum class Reach(val label: String, val save: String, val icon: ImageVector, val intent: (String) -> Intent?) {
    CALL("Call", "Save and call", Icons.Default.Call, ::dial),
    SMS("SMS", "Save and text", Icons.AutoMirrored.Filled.Send, ::message),
    WHATSAPP("WhatsApp", "Save and open WhatsApp", ChatIcon, { n -> whatsAppUrl(n)?.let { Intent(Intent.ACTION_VIEW, it.toUri()) } })
}

private val ButtonShape = RoundedCornerShape(16.dp)

/** A contact button for someone with no number: a dashed outline and a + badge. Tapping it adds one. */
@Composable
private fun RowScope.MissingNumber(icon: ImageVector, label: String, onClick: () -> Unit) {
    val outline = MaterialTheme.colorScheme.outline
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        Modifier
            .weight(1f)
            .heightIn(min = 60.dp)
            .clip(ButtonShape)
            .drawBehind {
                val w = 1.dp.toPx()
                val dash = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))
                drawRoundRect(
                    outline,
                    Offset(w / 2, w / 2),
                    Size(size.width - w, size.height - w),
                    CornerRadius(16.dp.toPx()),
                    Stroke(w, pathEffect = dash)
                )
            }
            .clickable(onClickLabel = "Add a number", role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Box {
                Icon(icon, null, Modifier.size(20.dp), tint = muted)
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .offset(8.dp, (-5).dp)
                        .size(13.dp)
                        .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Add, null, Modifier.size(10.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
                }
            }
            Text(label, color = muted, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}

/** Asks for [person]'s number, typed or picked from contacts, then [onSave]s it so the tapped [reach] can run. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddNumberSheet(person: Person, reach: Reach, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    val context = LocalContext.current
    var number by rememberSaveable { mutableStateOf("") }
    // Picking a phone row grants read access to that row alone, so no contacts permission is needed.
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        result.data?.data?.let { uri -> context.contactNumber(uri)?.let { number = it } }
    }
    val name = person.firstName ?: person.nicknames ?: person.lastName.orEmpty()
    val typed = number.trim()
    ModalBottomSheet(onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Add $name's number", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                number,
                { number = it },
                Modifier.fillMaxWidth(),
                label = { Text("Phone number") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
            )
            OutlinedButton({
                try {
                    pick.launch(Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI))
                } catch (_: ActivityNotFoundException) {
                    // No contacts app on the phone; the number can still be typed.
                }
            }) {
                Icon(Icons.Default.Person, null, Modifier.size(18.dp))
                Text("Pick from contacts", Modifier.padding(start = 6.dp))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                TextButton(onDismiss) { Text("Cancel") }
                Button(
                    { onSave(typed) },
                    enabled = typed.any(Char::isDigit) && reach.intent(typed) != null,
                    colors = accentButtonColors()
                ) { Text(reach.save) }
            }
        }
    }
}

private fun Context.contactNumber(uri: Uri): String? = try {
    contentResolver.query(uri, arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER), null, null, null)?.use {
        if (it.moveToFirst()) it.getString(0) else null
    }
} catch (_: SecurityException) {
    null
}

@HiltViewModel
class AddNumberViewModel
@Inject
constructor(private val people: PersonRepository) : ViewModel() {
    fun add(personId: String, number: String) {
        viewModelScope.launch { people.addPhone(personId, number) }
    }
}

@Composable
private fun RowScope.Contact(icon: ImageVector, label: String, onClick: () -> Unit) = FilledTonalButton(
    onClick,
    Modifier.weight(1f).heightIn(min = 60.dp),
    shape = ButtonShape,
    contentPadding = PaddingValues(4.dp)
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, null, Modifier.size(20.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}
