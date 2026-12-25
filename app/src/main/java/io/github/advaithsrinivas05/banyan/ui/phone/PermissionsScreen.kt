package io.github.advaithsrinivas05.banyan.ui.phone

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.NotifyKind
import io.github.advaithsrinivas05.banyan.data.repo.PhoneSync
import io.github.advaithsrinivas05.banyan.data.system.PhoneLogReader
import io.github.advaithsrinivas05.banyan.ui.common.AccentSwitch
import io.github.advaithsrinivas05.banyan.ui.common.BellIcon
import io.github.advaithsrinivas05.banyan.ui.settings.CalendarIcon
import io.github.advaithsrinivas05.banyan.ui.settings.ContactIcon
import io.github.advaithsrinivas05.banyan.ui.settings.LockIcon
import io.github.advaithsrinivas05.banyan.ui.settings.SettingRow
import io.github.advaithsrinivas05.banyan.ui.settings.SettingsGroup
import io.github.advaithsrinivas05.banyan.ui.settings.TextIcon
import io.github.advaithsrinivas05.banyan.ui.theme.accentButtonColors
import io.github.advaithsrinivas05.banyan.work.Reminders
import javax.inject.Inject
import kotlinx.coroutines.launch

/** One thing Banyan can read, as a row on the setup screen. */
private data class Access(val permission: String, val title: String, val detail: String, val icon: ImageVector)

private enum class Ask { OFF, ON, GRANTED, REFUSED }

private val LOG_PERMISSIONS = setOf(Manifest.permission.READ_CALL_LOG, Manifest.permission.READ_SMS)

private val ACCESS = listOf(
    Access(
        Manifest.permission.READ_CONTACTS,
        "Contacts",
        "Add people from your contacts, and keep linked people's numbers up to date.",
        ContactIcon
    ),
    Access(Manifest.permission.READ_CALENDAR, "Calendar", "Bring birthdays and anniversaries in from calendars you pick.", CalendarIcon),
    Access(
        Manifest.permission.READ_CALL_LOG,
        "Call log",
        "Calls show up on each person's Activity. Only the number, time and length.",
        Icons.Default.Call
    ),
    Access(Manifest.permission.READ_SMS, "Texts", "Who texted and when, so you know when you last talked. Never the message.", TextIcon),
    Access(Manifest.permission.POST_NOTIFICATIONS, "Notifications", "Birthday reminders, and a nudge when it's been a while.", BellIcon)
)

@HiltViewModel
class PermissionsViewModel
@Inject
constructor(
    @ApplicationContext private val context: Context,
    private val settings: AppSettings,
    private val sync: PhoneSync,
    logs: PhoneLogReader
) : ViewModel() {
    val logsAvailable = logs.available

    /** Turns on what each granted permission is for. */
    fun granted(permission: String) {
        when (permission) {
            Manifest.permission.READ_CONTACTS -> settings.setContacts(true)
            Manifest.permission.READ_CALL_LOG -> settings.setCallLog(true)
            Manifest.permission.READ_SMS -> settings.setTexts(true)
            Manifest.permission.POST_NOTIFICATIONS -> {
                settings.setNotificationsOn(true)
                settings.setKinds(settings.kinds.value.mapValues { (k, v) -> if (k == NotifyKind.BACKUP) v else v.copy(on = true) })
                Reminders.schedule(context, settings)
            }
        }
    }

    fun canAlarm() = Reminders.canSchedule(context)

    fun finish() {
        settings.setContactsOffered(true)
        viewModelScope.launch { sync.run() }
    }
}

/**
 * The last setup step: everything Banyan can read, all off. Android only asks for what was turned on, and a refusal
 * just turns the row back off, so nothing is asked twice. [onDone] gets whether contacts were allowed.
 */
@Composable
fun PermissionsScreen(onDone: (contacts: Boolean) -> Unit, viewModel: PermissionsViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val rows = remember {
        ACCESS.filter {
            (viewModel.logsAvailable || it.permission !in LOG_PERMISSIONS) &&
                (Build.VERSION.SDK_INT >= 33 || it.permission != Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    val state = remember { mutableStateMapOf<String, Ask>() }
    fun stateOf(p: String) = state[p] ?: Ask.OFF
    fun done() {
        viewModel.finish()
        onDone(stateOf(Manifest.permission.READ_CONTACTS) == Ask.GRANTED)
    }
    // Reminders also need exact alarms (Android 12 and later), which is a settings page, not a prompt.
    val alarms = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (viewModel.canAlarm()) {
            viewModel.granted(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            state[Manifest.permission.POST_NOTIFICATIONS] = Ask.REFUSED
        }
        if (state.values.none { it == Ask.REFUSED }) done()
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        result.forEach { (p, ok) ->
            state[p] = if (ok) Ask.GRANTED else Ask.REFUSED
            if (ok && p != Manifest.permission.POST_NOTIFICATIONS) viewModel.granted(p)
        }
        val notify = result[Manifest.permission.POST_NOTIFICATIONS] == true
        when {
            notify && !viewModel.canAlarm() -> alarms.launch(alarmIntent(context))
            notify -> viewModel.granted(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (!(notify && !viewModel.canAlarm()) && state.values.none { it == Ask.REFUSED }) done()
    }
    val pending = rows.filter { stateOf(it.permission) == Ask.ON }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.safeDrawingPadding().padding(16.dp)) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "What Banyan can read",
                    Modifier.padding(start = 4.dp, top = 12.dp),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "Turn on what you want. Android asks once for each one you turn on.",
                    Modifier.padding(horizontal = 4.dp),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SettingsGroup(null) {
                    rows.forEach { a ->
                        val s = stateOf(a.permission)
                        val on = s == Ask.ON || s == Ask.GRANTED
                        SettingRow(
                            a.title,
                            if (s == Ask.REFUSED) "Not allowed. You can turn it on later in Settings." else a.detail,
                            a.icon,
                            warn = s == Ask.REFUSED,
                            modifier = Modifier.toggleable(on, enabled = s != Ask.GRANTED, role = Role.Switch) {
                                state[a.permission] = if (it) Ask.ON else Ask.OFF
                            }
                        ) { AccentSwitch(on, enabled = s != Ask.GRANTED) }
                    }
                }
                Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(LockIcon, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "Nothing leaves your phone. Change these any time in Settings.",
                        Modifier.padding(start = 8.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Button(
                { if (pending.isEmpty()) done() else ask.launch(pending.map { it.permission }.toTypedArray()) },
                Modifier.fillMaxWidth().padding(top = 8.dp),
                colors = accentButtonColors()
            ) { Text(if (pending.isEmpty()) "Continue" else "Allow ${pending.size} and continue") }
        }
    }
}

private fun alarmIntent(context: Context) = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, "package:${context.packageName}".toUri())
