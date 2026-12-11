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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.NotifyStyle
import io.github.advaithsrinivas05.banyan.domain.REMINDER_CHOICES
import io.github.advaithsrinivas05.banyan.domain.offsetsLabel
import io.github.advaithsrinivas05.banyan.ui.common.BellIcon
import io.github.advaithsrinivas05.banyan.ui.common.BellOffIcon
import io.github.advaithsrinivas05.banyan.ui.theme.BarEdge
import io.github.advaithsrinivas05.banyan.ui.theme.pageTopAppBarColors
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
internal fun RemindersCard(viewModel: SettingsViewModel, onOptions: () -> Unit) {
    val context = LocalContext.current
    val dates by viewModel.dates.collectAsStateWithLifecycle()
    val keep by viewModel.keepInTouch.collectAsStateWithLifecycle()
    val offsets by viewModel.offsets.collectAsStateWithLifecycle()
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

    SettingsGroup("REMINDERS") {
        if ((dates || keep) && !canAlarm) {
            ClickRow("Reminders paused", "Allow alarms and reminders so they can go out", BellOffIcon, warn = true) { askAlarms() }
        }
        SwitchRow(
            "Birthdays and anniversaries",
            if (dates) offsetsLabel(offsets) else "Notifications for dates coming up",
            dates,
            CalendarIcon
        ) { switch(it) { v -> setDateReminders(v) } }
        SwitchRow("Keep in touch", "When it's time to catch up", keep, ClockIcon) { switch(it) { v -> setKeepInTouchReminders(v) } }
        if (dates || keep) {
            ClickRow("Time and style", "${timeLabel(time)}, ${style.label.lowercase()}", BellIcon, onClick = onOptions)
        }
    }

    val close = { dialog = null }
    when (dialog) {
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
        else -> Unit
    }
}

private fun timeLabel(minutes: Int) = LocalTime.of(minutes / 60, minutes % 60).format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))

/** When reminders go out, how they look, and the date-reminder details: kept off the main page to keep it short. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderOptionsScreen(onBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val dates by viewModel.dates.collectAsStateWithLifecycle()
    val offsets by viewModel.offsets.collectAsStateWithLifecycle()
    val rememberDeceased by viewModel.rememberDeceased.collectAsStateWithLifecycle()
    val time by viewModel.time.collectAsStateWithLifecycle()
    val style by viewModel.style.collectAsStateWithLifecycle()
    var dialog by remember { mutableStateOf<Dialog?>(null) }
    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("Time and style") },
                    navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                    colors = pageTopAppBarColors()
                )
                BarEdge()
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            SettingsGroup("ALL REMINDERS") {
                ClickRow("Time", timeLabel(time), ClockIcon) { dialog = Dialog.TIME }
                ClickRow("Style", style.label + ". " + style.detail, BellIcon) { dialog = Dialog.STYLE }
            }
            if (dates) {
                SettingsGroup("BIRTHDAYS AND ANNIVERSARIES") {
                    ClickRow("Remind me", offsetsLabel(offsets), CalendarIcon) { dialog = Dialog.OFFSETS }
                    SwitchRow("Remember people who have passed away", "Remind me of their birthdays too", rememberDeceased) {
                        viewModel.change { setRememberDeceased(it) }
                    }
                }
            }
        }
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
        else -> Unit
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
