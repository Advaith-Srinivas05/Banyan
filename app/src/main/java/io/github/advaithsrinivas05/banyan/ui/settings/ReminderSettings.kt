package io.github.advaithsrinivas05.banyan.ui.settings

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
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
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.NotifyStyle
import io.github.advaithsrinivas05.banyan.domain.REMINDER_CHOICES
import io.github.advaithsrinivas05.banyan.domain.offsetsLabel
import io.github.advaithsrinivas05.banyan.ui.common.BellIcon
import io.github.advaithsrinivas05.banyan.ui.common.BellOffIcon
import io.github.advaithsrinivas05.banyan.work.Reminders
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

internal fun notificationsAllowed(context: Context) = Build.VERSION.SDK_INT < 33 ||
    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

/** Turns reminders on and off with [set]. [askAlarms] opens Android's page for exact alarms, which [canAlarm] needs. */
internal class ReminderSwitch(
    val canAlarm: Boolean,
    val askAlarms: () -> Unit,
    val set: (on: Boolean, apply: AppSettings.(Boolean) -> Unit) -> Unit
)

/**
 * Turning a reminder on asks for notifications, then (Android 12 and later) for exact alarms; it only turns on once both
 * are allowed.
 */
@Composable
internal fun rememberReminderSwitch(viewModel: SettingsViewModel, message: (String) -> Unit): ReminderSwitch {
    val context = LocalContext.current
    var explain by remember { mutableStateOf(false) }
    // The switch being turned on while permissions are asked for.
    var pending by remember { mutableStateOf<(AppSettings.() -> Unit)?>(null) }
    var canAlarm by remember { mutableStateOf(Reminders.canSchedule(context)) }
    LifecycleResumeEffect(Unit) {
        canAlarm = Reminders.canSchedule(context)
        onPauseOrDispose {}
    }
    val finish = {
        val p = pending
        pending = null
        canAlarm = Reminders.canSchedule(context)
        if (canAlarm) {
            viewModel.change(p ?: {})
        } else if (p != null) {
            message("Reminders need the Alarms & reminders permission.")
        }
    }
    val alarmPage = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { finish() }
    val askAlarms = { alarmPage.launch(alarmSettings(context)) }
    val askNotify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        when {
            !granted -> {
                pending = null
                message("Allow notifications in system settings to get reminders.")
            }
            Reminders.canSchedule(context) -> finish()
            else -> explain = true
        }
    }
    val switch = { on: Boolean, apply: AppSettings.(Boolean) -> Unit ->
        if (!on) {
            viewModel.change { apply(false) }
        } else {
            pending = { apply(true) }
            when {
                !notificationsAllowed(context) -> askNotify.launch(Manifest.permission.POST_NOTIFICATIONS)
                !Reminders.canSchedule(context) -> explain = true
                else -> finish()
            }
        }
    }
    if (explain) {
        val cancel = {
            pending = null
            explain = false
        }
        AlertDialog(
            onDismissRequest = cancel,
            title = { Text("Allow alarms") },
            text = { Text("Reminders go out at the time you set, which needs the Alarms & reminders permission.") },
            confirmButton = {
                TextButton({
                    explain = false
                    askAlarms()
                }) { Text("Open settings") }
            },
            dismissButton = { TextButton(cancel) { Text("Cancel") } }
        )
    }
    return ReminderSwitch(canAlarm, askAlarms, switch)
}

/** Date and keep-in-touch reminders, when they go out and how they look. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReminderSettings(viewModel: SettingsViewModel, message: (String) -> Unit) {
    val context = LocalContext.current
    val dates by viewModel.dates.collectAsStateWithLifecycle()
    val keep by viewModel.keepInTouch.collectAsStateWithLifecycle()
    val offsets by viewModel.offsets.collectAsStateWithLifecycle()
    val time by viewModel.time.collectAsStateWithLifecycle()
    val style by viewModel.style.collectAsStateWithLifecycle()
    val rememberDeceased by viewModel.rememberDeceased.collectAsStateWithLifecycle()
    var pickTime by remember { mutableStateOf(false) }
    val reminders = rememberReminderSwitch(viewModel, message)

    if ((dates || keep) && !reminders.canAlarm) {
        Spacer(Modifier.height(16.dp))
        SettingsGroup(null) {
            ClickRow("Reminders paused", "Allow alarms and reminders so they can go out", BellOffIcon, warn = true) {
                reminders.askAlarms()
            }
        }
    }
    SettingsGroup("Dates") {
        SwitchRow("Birthdays and anniversaries", "Notifications for dates coming up", dates, CalendarIcon) {
            reminders.set(it) { v -> setDateReminders(v) }
        }
        if (dates) {
            OffsetChips(offsets) { picked ->
                if (picked.isEmpty()) {
                    message("Keep at least one, or turn the switch off")
                } else {
                    viewModel.change { setReminderOffsets(picked) }
                }
            }
            SwitchRow("People who have passed away", "Remind me of their birthdays too", rememberDeceased) {
                viewModel.change { setRememberDeceased(it) }
            }
        }
    }
    SettingsGroup("Catching up") {
        SwitchRow("Keep in touch", "When it's time to catch up", keep, ClockIcon) {
            reminders.set(it) { v -> setKeepInTouchReminders(v) }
        }
    }
    if (dates || keep) {
        SettingsGroup("All reminders") {
            ClickRow("Time", null, BellIcon, trailing = {
                Text(
                    timeLabel(time),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }) { pickTime = true }
            Column(Modifier.selectableGroup()) {
                NotifyStyle.entries.forEach { s ->
                    SettingRow(
                        s.label,
                        s.detail,
                        modifier = Modifier.selectable(s == style, role = Role.RadioButton) { viewModel.change { setNotifyStyle(s) } }
                    ) { RadioButton(s == style, null) }
                }
            }
        }
    }

    if (pickTime) {
        val close = { pickTime = false }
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
}

internal fun timeLabel(minutes: Int): String =
    LocalTime.of(minutes / 60, minutes % 60).format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))

/** The reminder choices as chips, lined up under their switch's words. */
@Composable
private fun OffsetChips(picked: Set<Int>, onChange: (Set<Int>) -> Unit) =
    FlowRow(Modifier.padding(start = 54.dp, end = 16.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        REMINDER_CHOICES.forEach { n ->
            val on = n in picked
            val tick: (@Composable () -> Unit)? =
                if (on) ({ Icon(Icons.Default.Check, null, Modifier.size(FilterChipDefaults.IconSize)) }) else null
            FilterChip(on, { onChange(if (on) picked - n else picked + n) }, { Text(offsetsLabel(setOf(n))) }, leadingIcon = tick)
        }
    }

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
