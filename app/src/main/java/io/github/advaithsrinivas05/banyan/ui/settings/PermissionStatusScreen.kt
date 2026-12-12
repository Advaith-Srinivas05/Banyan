package io.github.advaithsrinivas05.banyan.ui.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.system.PhoneLogReader
import io.github.advaithsrinivas05.banyan.ui.common.BellIcon
import io.github.advaithsrinivas05.banyan.ui.theme.BarEdge
import io.github.advaithsrinivas05.banyan.ui.theme.pageTopAppBarColors
import io.github.advaithsrinivas05.banyan.work.Reminders
import javax.inject.Inject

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
        "Sync people with your phone's contacts",
        ContactIcon,
        listOf(Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS),
        "Contact sync turns off now."
    ) { setContacts(false) },
    Grant(
        "Calendar",
        "Bring in birthdays from calendars you pick",
        CalendarIcon,
        listOf(Manifest.permission.READ_CALENDAR),
        "Calendar dates stop syncing now."
    ) { setDateSources(emptySet()) },
    Grant(
        "Call log",
        "Show calls in Activity",
        Icons.Default.Call,
        listOf(Manifest.permission.READ_CALL_LOG),
        "Reading calls turns off now. Calls already read stay."
    ) { setCallLog(false) }.takeIf { logsAvailable },
    Grant(
        "Texts",
        "Show who texted and when in Activity",
        TextIcon,
        listOf(Manifest.permission.READ_SMS),
        "Reading texts turns off now. Texts already read stay."
    ) { setTexts(false) }.takeIf { logsAvailable },
    Grant(
        "Notifications",
        "Birthday reminders and keep-in-touch nudges",
        BellIcon,
        listOf(Manifest.permission.POST_NOTIFICATIONS),
        "Reminders turn off now."
    ) {
        setDateReminders(false)
        setKeepInTouchReminders(false)
    }.takeIf { Build.VERSION.SDK_INT >= 33 },
    Grant("Alarms and reminders", "Send reminders at the time you set", ClockIcon, emptyList(), "", Reminders::canSchedule) {}
        .takeIf { Build.VERSION.SDK_INT >= 31 }
)

@HiltViewModel
class PermissionStatusViewModel
@Inject
constructor(
    @ApplicationContext private val context: Context,
    private val settings: AppSettings,
    logs: PhoneLogReader
) : ViewModel() {
    val grants = grants(logs.available)

    /** Turns off what [grant] is for, then hands the permission back: at once from Android 13, else on Android's page. */
    fun remove(grant: Grant) {
        grant.turnOff(settings)
        Reminders.schedule(context, settings)
        if (Build.VERSION.SDK_INT >= 33) context.revokeSelfPermissionsOnKill(grant.permissions) else openAppSettings(context)
    }
}

/** What Android lets Banyan use, with a way to take each one back. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionStatusScreen(onBack: () -> Unit, viewModel: PermissionStatusViewModel = hiltViewModel()) {
    val context = LocalContext.current
    // Bumped on every resume so the rows re-read what Android currently allows.
    var reads by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        reads++
        onPauseOrDispose {}
    }
    val removing = remember { mutableStateListOf<String>() }
    var confirm by remember { mutableStateOf<Grant?>(null) }
    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("Permissions") },
                    navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                    colors = pageTopAppBarColors()
                )
                BarEdge()
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Text(
                "What Android lets Banyan use. Tap an allowed one to take it back.",
                Modifier.padding(start = 4.dp, top = 16.dp, end = 4.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            SettingsGroup(null) {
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
            SettingsGroup(null) {
                ClickRow("Open Android settings for Banyan", "Allow or remove any of these there") { openAppSettings(context) }
            }
        }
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

private fun alarmSettings(context: Context) = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, "package:${context.packageName}".toUri())
