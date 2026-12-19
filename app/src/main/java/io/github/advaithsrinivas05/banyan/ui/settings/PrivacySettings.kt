package io.github.advaithsrinivas05.banyan.ui.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.ui.common.BellIcon
import io.github.advaithsrinivas05.banyan.ui.lock.AppLock
import io.github.advaithsrinivas05.banyan.work.Reminders

/**
 * One kind of access Android gives Banyan. [permissions] empty means it isn't a runtime permission (exact alarms),
 * so it's checked with [allowedNow] and changed on Android's own page. [stops] says what turns off without it.
 */
class Grant(
    val title: String,
    val usedFor: String,
    val icon: ImageVector,
    val permissions: List<String>,
    val stops: String,
    val allowedNow: ((Context) -> Boolean)? = null,
    val turnOff: AppSettings.() -> Unit
) {
    fun allowed(context: Context) = allowedNow?.invoke(context) ?: permissions.any { hasPermission(context, it) }
}

/** Everything Banyan can be allowed on this phone and build. */
fun grants(logsAvailable: Boolean): List<Grant> = listOfNotNull(
    Grant(
        "Contacts",
        "Sync people with your phone",
        ContactIcon,
        listOf(Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS),
        "Contact sync turns off now."
    ) { setContacts(false) },
    Grant(
        "Calendar",
        "Dates from and to your calendars",
        CalendarIcon,
        listOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR),
        "Calendar dates stop syncing now."
    ) {
        setDateSources(emptySet())
        setSending { it.copy(on = false) }
    },
    Grant(
        "Call log",
        "Calls in Activity",
        Icons.Default.Call,
        listOf(Manifest.permission.READ_CALL_LOG),
        "Reading calls turns off now. Calls already read stay."
    ) { setCallLog(false) }.takeIf { logsAvailable },
    Grant(
        "Texts",
        "Who texted and when",
        TextIcon,
        listOf(Manifest.permission.READ_SMS),
        "Reading texts turns off now. Texts already read stay."
    ) { setTexts(false) }.takeIf { logsAvailable },
    Grant(
        "Notifications",
        "Birthdays and catch-ups",
        BellIcon,
        listOf(Manifest.permission.POST_NOTIFICATIONS),
        "Reminders turn off now."
    ) {
        setDateReminders(false)
        setKeepInTouchReminders(false)
    }.takeIf { Build.VERSION.SDK_INT >= 33 },
    Grant("Alarms and reminders", "Reminders on time", ClockIcon, emptyList(), "", Reminders::canSchedule) {}
        .takeIf { Build.VERSION.SDK_INT >= 31 }
)

/** App lock, then what Android lets Banyan use, with a way to take each one back. */
@Composable
internal fun PrivacySettings(viewModel: SettingsViewModel, message: (String) -> Unit) {
    val context = LocalContext.current
    // Bumped on every resume so the rows re-read what Android currently allows.
    var reads by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        reads++
        onPauseOrDispose {}
    }
    val removing = remember { mutableStateListOf<String>() }
    var confirm by remember { mutableStateOf<Grant?>(null) }
    val lock by viewModel.appLock.collectAsStateWithLifecycle()
    SettingsGroup("App lock") {
        AppLockRow(viewModel, message)
        if (lock) {
            val names by viewModel.widgetNames.collectAsStateWithLifecycle()
            SwitchRow(
                "Show names on widgets",
                if (names) "Anyone can see them on your home screen" else "Only dates and how many are due a call",
                names,
                onChange = viewModel::setWidgetNames
            )
        }
    }
    SettingsGroup("What Android lets Banyan use") {
        viewModel.grants.forEach { g ->
            val allowed = remember(reads) { g.allowed(context) }
            val pending = g.title in removing && allowed
            val status = when {
                pending -> "Removed when you leave Banyan"
                allowed -> "Allowed"
                else -> "Not allowed"
            }
            SettingRow(
                g.title,
                g.usedFor,
                g.icon,
                modifier = Modifier.clickable(enabled = allowed && !pending) {
                    if (g.permissions.isEmpty()) context.startActivity(alarmSettings(context)) else confirm = g
                }
            ) {
                Text(
                    status,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (allowed && !pending) FontWeight.SemiBold else null,
                    color = if (allowed && !pending) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
    Text(
        "Tap an allowed one to take it back.",
        Modifier.padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 12.dp),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    SettingsGroup(null) {
        ClickRow("Open Android settings for Banyan", "Allow or remove any of these there") { openAppSettings(context) }
    }
    confirm?.let { g ->
        val later = Build.VERSION.SDK_INT >= 33
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text("Remove ${g.title.lowercase()} access?") },
            text = {
                val how = if (later) {
                    "Android takes the permission back once you leave Banyan."
                } else {
                    "Android settings opens so you can take it back."
                }
                Text("${g.stops} $how")
            },
            confirmButton = {
                TextButton({
                    viewModel.remove(g)
                    if (later) removing += g.title
                    confirm = null
                }) { Text("Remove") }
            },
            dismissButton = { TextButton({ confirm = null }) { Text("Cancel") } }
        )
    }
}

/** The app lock's switch, which asks for the phone's unlock both ways. */
@Composable
internal fun AppLockRow(viewModel: SettingsViewModel, message: (String) -> Unit) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val lock by viewModel.appLock.collectAsStateWithLifecycle()
    SwitchRow(
        "App lock",
        if (lock) "Asks again after a minute away. Hidden in recent apps." else "Fingerprint or screen lock",
        lock,
        LockIcon
    ) { on ->
        when {
            activity == null -> Unit
            !AppLock.available(context) -> message("Set a screen lock on your phone first")
            // Asked both ways, so nobody holding the phone can turn it off unnoticed.
            else -> AppLock.ask(activity) {
                AppLock.unlocked = true
                viewModel.setAppLock(on)
            }
        }
    }
}

/** Android's page for letting Banyan set exact alarms. */
internal fun alarmSettings(context: Context) =
    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, "package:${context.packageName}".toUri())
