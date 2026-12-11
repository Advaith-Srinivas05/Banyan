package io.github.advaithsrinivas05.banyan.ui.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.NotifyStyle
import io.github.advaithsrinivas05.banyan.domain.REMINDER_CHOICES
import io.github.advaithsrinivas05.banyan.domain.offsetsLabel
import io.github.advaithsrinivas05.banyan.work.Reminders
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private enum class Dialog { OFFSETS, TIME, STYLE, ALARMS }

private fun notificationsAllowed(context: Context) = Build.VERSION.SDK_INT < 33 ||
    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

/**
 * Date and keep-in-touch reminders. Turning either on asks for notifications, then (Android 12 and later) for exact
 * alarms; the switch only turns on once both are allowed.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RemindersSection(viewModel: SettingsViewModel) {
    val context = LocalContext.current
    val dates by viewModel.dates.collectAsStateWithLifecycle()
    val keep by viewModel.keepInTouch.collectAsStateWithLifecycle()
    val offsets by viewModel.offsets.collectAsStateWithLifecycle()
    val rememberDeceased by viewModel.rememberDeceased.collectAsStateWithLifecycle()
    val time by viewModel.time.collectAsStateWithLifecycle()
    val style by viewModel.style.collectAsStateWithLifecycle()
    var dialog by remember { mutableStateOf<Dialog?>(null) }
    // The switch being turned on while permissions are asked for.
    var pending by remember { mutableStateOf<(AppSettings.() -> Unit)?>(null) }
    var canAlarm by remember { mutableStateOf(Reminders.canSchedule(context)) }
    LifecycleResumeEffect(Unit) {
        canAlarm = Reminders.canSchedule(context)
        onPauseOrDispose {}
    }
    val toast = { text: String -> Toast.makeText(context, text, Toast.LENGTH_LONG).show() }
    val finish = {
        val p = pending
        pending = null
        canAlarm = Reminders.canSchedule(context)
        if (canAlarm) {
            viewModel.change(p ?: {})
        } else if (p != null) {
            toast("Reminders need the Alarms & reminders permission.")
        }
    }
    val alarmPage = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { finish() }
    val askAlarms = {
        alarmPage.launch(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, "package:${context.packageName}".toUri()))
    }
    val askNotify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        when {
            !granted -> {
                pending = null
                toast("Allow notifications in system settings to get reminders.")
            }
            Reminders.canSchedule(context) -> finish()
            else -> dialog = Dialog.ALARMS
        }
    }
    val switch = { on: Boolean, apply: AppSettings.(Boolean) -> Unit ->
        if (!on) {
            viewModel.change { apply(false) }
        } else {
            pending = { apply(true) }
            when {
                !notificationsAllowed(context) -> askNotify.launch(Manifest.permission.POST_NOTIFICATIONS)
                !Reminders.canSchedule(context) -> dialog = Dialog.ALARMS
                else -> finish()
            }
        }
    }

    Text(
        "Reminders",
        Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary
    )
    if ((dates || keep) && !canAlarm) {
        ListItem(
            headlineContent = { Text("Reminders paused") },
            supportingContent = { Text("Allow alarms and reminders so they can go out") },
            modifier = Modifier.clickable { askAlarms() }
        )
    }
    SwitchRow("Birthdays and anniversaries", "Notifications for dates coming up", dates) { switch(it) { v -> setDateReminders(v) } }
    if (dates) {
        ListItem(
            headlineContent = { Text("Remind me") },
            supportingContent = { Text(offsetsLabel(offsets)) },
            modifier = Modifier.clickable { dialog = Dialog.OFFSETS }
        )
        SwitchRow("Remember people who have passed away", "Remind me of their birthdays too", rememberDeceased) {
            viewModel.change { setRememberDeceased(it) }
        }
    }
    SwitchRow("Keep-in-touch reminders", "When it's time to catch up with someone", keep) { switch(it) { v -> setKeepInTouchReminders(v) } }
    if (dates || keep) {
        ListItem(
            headlineContent = { Text("Time") },
            supportingContent = { Text(LocalTime.of(time / 60, time % 60).format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))) },
            modifier = Modifier.clickable { dialog = Dialog.TIME }
        )
        ListItem(
            headlineContent = { Text("Style") },
            supportingContent = { Text(style.label) },
            modifier = Modifier.clickable { dialog = Dialog.STYLE }
        )
    }

    val close = { dialog = null }
    when (dialog) {
        Dialog.OFFSETS -> {
            var picked by remember { mutableStateOf(offsets) }
            AlertDialog(
                onDismissRequest = close,
                title = { Text("Remind me") },
                text = { OffsetChecks(picked) { picked = it } },
                confirmButton = {
                    TextButton({
                        viewModel.change { setReminderOffsets(picked) }
                        close()
                    }, enabled = picked.isNotEmpty()) { Text("Save") }
                },
                dismissButton = { TextButton(close) { Text("Cancel") } }
            )
        }
        Dialog.TIME -> {
            val state = rememberTimePickerState(time / 60, time % 60, DateFormat.is24HourFormat(context))
            AlertDialog(
                onDismissRequest = close,
                title = { Text("Time") },
                text = { TimePicker(state) },
                confirmButton = {
                    TextButton({
                        viewModel.change { setReminderTime(state.hour * 60 + state.minute) }
                        close()
                    }) { Text("Save") }
                },
                dismissButton = { TextButton(close) { Text("Cancel") } }
            )
        }
        Dialog.STYLE -> AlertDialog(
            onDismissRequest = close,
            title = { Text("Notification style") },
            text = {
                Column(Modifier.selectableGroup()) {
                    NotifyStyle.entries.forEach { s ->
                        Row(
                            Modifier.fillMaxWidth().selectable(s == style, role = Role.RadioButton) {
                                viewModel.change { setNotifyStyle(s) }
                                close()
                            }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(s == style, null)
                            Column(Modifier.padding(start = 16.dp)) {
                                Text(s.label)
                                Text(
                                    s.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(close) { Text("Cancel") } }
        )
        Dialog.ALARMS -> AlertDialog(
            onDismissRequest = {
                pending = null
                close()
            },
            title = { Text("Allow alarms") },
            text = { Text("Reminders go out at the time you set, which needs the Alarms & reminders permission.") },
            confirmButton = {
                TextButton({
                    close()
                    askAlarms()
                }) { Text("Open settings") }
            },
            dismissButton = {
                TextButton({
                    pending = null
                    close()
                }) { Text("Cancel") }
            }
        )
        null -> Unit
    }
}

@Composable
private fun SwitchRow(title: String, detail: String, on: Boolean, onChange: (Boolean) -> Unit) = ListItem(
    headlineContent = { Text(title) },
    supportingContent = { Text(detail) },
    trailingContent = { Switch(on, null) },
    modifier = Modifier.toggleable(on, role = Role.Switch, onValueChange = onChange)
)

/** A tick per reminder choice: on the day, 1, 3, 7 and 14 days before. */
@Composable
fun OffsetChecks(picked: Set<Int>, onChange: (Set<Int>) -> Unit) = Column {
    REMINDER_CHOICES.forEach { n ->
        Row(
            Modifier.fillMaxWidth().toggleable(n in picked, role = Role.Checkbox) { onChange(if (it) picked + n else picked - n) },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(n in picked, null)
            Text(offsetsLabel(setOf(n)), Modifier.padding(start = 12.dp, top = 12.dp, bottom = 12.dp))
        }
    }
}
