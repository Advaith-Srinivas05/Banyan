package io.github.advaithsrinivas05.banyan.ui.settings

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.advaithsrinivas05.banyan.R
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.KindSettings
import io.github.advaithsrinivas05.banyan.data.NotifyKind
import io.github.advaithsrinivas05.banyan.data.NotifyStyle
import io.github.advaithsrinivas05.banyan.data.Sound
import io.github.advaithsrinivas05.banyan.domain.REMINDER_CHOICES
import io.github.advaithsrinivas05.banyan.domain.offsetsLabel
import io.github.advaithsrinivas05.banyan.ui.common.AccentSwitch
import io.github.advaithsrinivas05.banyan.ui.common.BellIcon
import io.github.advaithsrinivas05.banyan.ui.common.BellOffIcon
import io.github.advaithsrinivas05.banyan.ui.common.StarIcon
import io.github.advaithsrinivas05.banyan.ui.common.clockTime
import io.github.advaithsrinivas05.banyan.ui.common.strokeIcon
import io.github.advaithsrinivas05.banyan.ui.person.ChatIcon
import io.github.advaithsrinivas05.banyan.ui.phone.CakeIcon
import io.github.advaithsrinivas05.banyan.ui.phone.RingsIcon
import io.github.advaithsrinivas05.banyan.ui.theme.LocalBrand
import io.github.advaithsrinivas05.banyan.work.Reminders
import java.time.LocalTime
import kotlinx.coroutines.launch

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
            message("Notifications need the Alarms & reminders permission.")
        }
    }
    val alarmPage = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { finish() }
    val askAlarms = { alarmPage.launch(alarmSettings(context)) }
    val askNotify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        when {
            !granted -> {
                pending = null
                message("Allow notifications in Android's settings to get them.")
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
            text = { Text("Notifications go out at the time you set, which needs the Alarms & reminders permission.") },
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

/** The switch for every notification, the usual time, and a row per kind that opens its page with [onOpen]. */
@Composable
internal fun NotificationSettings(viewModel: SettingsViewModel, message: (String) -> Unit, onOpen: (NotifyKind) -> Unit) {
    val on by viewModel.notificationsOn.collectAsStateWithLifecycle()
    val anyOn by viewModel.anyOn.collectAsStateWithLifecycle()
    val kinds by viewModel.kinds.collectAsStateWithLifecycle()
    val time by viewModel.time.collectAsStateWithLifecycle()
    var pickTime by remember { mutableStateOf(false) }
    val reminders = rememberReminderSwitch(viewModel, message)

    if (anyOn && !reminders.canAlarm) {
        SettingsGroup(null) {
            ClickRow("Notifications paused", "Allow alarms so they go out", BellOffIcon, warn = true) {
                reminders.askAlarms()
            }
        }
        Spacer(Modifier.height(12.dp))
    }
    MasterCard(
        on,
        time,
        onSwitch = { reminders.set(it) { v -> setNotificationsOn(v) } },
        onTime = { pickTime = true },
        onTest = { if (!viewModel.sendTest()) message("Notifications aren't allowed. Turn them on in Android's settings.") }
    )
    Spacer(Modifier.height(16.dp))
    SettingsGroup(null) {
        NotifyKind.entries.forEach { k ->
            val s = kinds.getValue(k)
            KindRow(k, s, on, { onOpen(k) }) { reminders.set(it) { v -> setKind(k) { old -> old.copy(on = v) } } }
        }
    }
    if (pickTime) TimeDialog(time, null, { pickTime = false }) { viewModel.change { setReminderTime(it) } }
}

/** The brand-coloured card on top: every notification on or off, the usual time, and a test. */
@Composable
private fun MasterCard(on: Boolean, time: Int, onSwitch: (Boolean) -> Unit, onTime: () -> Unit, onTest: () -> Unit) {
    val brand = LocalBrand.current
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(brand.container).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            Modifier.toggleable(on, role = Role.Switch, onValueChange = onSwitch),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(48.dp).clip(CircleShape).background(brand.content), contentAlignment = Alignment.Center) {
                Icon(if (on) BellIcon else BellOffIcon, null, tint = brand.container)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    if (on) "Notifications on" else "Notifications off",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = brand.content
                )
                Text("Usually at ${timeLabel(time)}", style = MaterialTheme.typography.bodyMedium, color = brand.muted)
            }
            Switch(
                on,
                null,
                colors = SwitchDefaults.colors(
                    checkedTrackColor = brand.accent,
                    checkedThumbColor = brand.onAccent,
                    uncheckedTrackColor = brand.sunken,
                    uncheckedThumbColor = brand.muted,
                    uncheckedBorderColor = brand.muted
                )
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onTime,
                Modifier.weight(1f),
                border = BorderStroke(1.dp, brand.muted),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = brand.content)
            ) { Text("Change time") }
            Button(
                onTest,
                Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = brand.content, contentColor = brand.container)
            ) { Text("Send a test") }
        }
    }
}

/** A kind with what it's set to: tapping opens its page, the switch turns it on or off ([enabled] while notifications are on). */
@Composable
private fun KindRow(kind: NotifyKind, s: KindSettings, enabled: Boolean, onOpen: () -> Unit, onSwitch: (Boolean) -> Unit) = ListItem(
    headlineContent = { Text(kind.title, fontWeight = FontWeight.Medium) },
    supportingContent = { Text(kindSummary(kind, s), maxLines = 1, overflow = TextOverflow.Ellipsis) },
    leadingContent = {
        Box(
            Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center
        ) { Icon(kind.icon, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer) }
    },
    trailingContent = {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            VerticalDivider(Modifier.height(32.dp))
            AccentSwitch(s.on, onSwitch, enabled = enabled)
        }
    },
    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    modifier = Modifier.clickable(onClick = onOpen)
)

/** "On the day and 1 day before", in one line, for a kind's row. */
internal fun kindSummary(kind: NotifyKind, s: KindSettings): String = when {
    !s.on -> "Off"
    kind == NotifyKind.KEEP_IN_TOUCH -> if (s.weekly) "Weekly, on Sundays" else "When each one is due"
    kind == NotifyKind.BACKUP -> s.days.firstOrNull()?.let { "Fails, or ${nudgeLabel(it)} old" } ?: "If a backup fails"
    else -> shortDays(s.days) + if (s.sound == Sound.SILENT && s.days.size == 1) ", quietly" else ""
}

/** The days before a date, short enough for a kind's row: "Day of, 1 day before", "3 times, from 2 weeks". */
internal fun shortDays(days: Set<Int>, full: Boolean = false): String {
    fun word(n: Int) = when (n) {
        0 -> "day of"
        1 -> "1 day"
        7 -> "1 week"
        14 -> "2 weeks"
        else -> "$n days"
    }
    val s = days.sorted()
    return when {
        s.isEmpty() -> "No reminder"
        s == listOf(0) -> "On the day"
        s.size == 1 -> "${word(s[0])} before"
        s.size == 2 -> "${word(s[0])}, ${word(s[1])} before"
        else -> "${s.size} times, from ${word(s.last())}" + if (full) " before" else ""
    }.replaceFirstChar { it.uppercase() }
}

/** The days in full where they fit, as on the Remind me row and drawer. */
private fun remindLabel(days: Set<Int>) = if (days.size <= 2) offsetsLabel(days) else shortDays(days, full = true)

/** How long without a backup before a nudge, and what each is called. */
private val NUDGES = listOf(null, 14, 30, 90)

private fun nudgeLabel(days: Int?) = when (days) {
    null -> "Never"
    14 -> "2 weeks"
    30 -> "1 month"
    90 -> "3 months"
    else -> "$days days"
}

private val NotifyKind.icon get() = when (this) {
    NotifyKind.BIRTHDAYS -> CakeIcon
    NotifyKind.ANNIVERSARIES -> RingsIcon
    NotifyKind.REMEMBRANCE -> CandleIcon
    NotifyKind.OTHER -> StarIcon
    NotifyKind.KEEP_IN_TOUCH -> ChatIcon
    NotifyKind.BACKUP -> SaveIcon
}

/** The words on a kind's own switch. */
private val NotifyKind.words get() = when (this) {
    NotifyKind.BIRTHDAYS -> "Birthday notifications" to "Everyone with a birthday"
    NotifyKind.ANNIVERSARIES -> "Anniversary notifications" to "Weddings and more"
    NotifyKind.REMEMBRANCE -> "Remembrance days" to "Death anniversaries"
    NotifyKind.OTHER -> "Other dates" to "Dates you added yourself"
    NotifyKind.KEEP_IN_TOUCH -> "Keep in touch" to "When it's been too long"
    NotifyKind.BACKUP -> "When a backup fails" to "So you can fix it in time"
}

/** Whether it can come as one each or a daily summary. */
private val NotifyKind.hasStyle get() = this == NotifyKind.BIRTHDAYS || this == NotifyKind.ANNIVERSARIES || this == NotifyKind.KEEP_IN_TOUCH

private val CandleIcon = strokeIcon("Remembrance", "M9 10h6v11H9zM12 10V7.5M12 6c1.2-1.1 1.2-2.3 0-3.5-1.2 1.2-1.2 2.4 0 3.5zM6 21h12")
private val SoundIcon = strokeIcon("Sound", "M4 9h4l5-4v14l-5-4H4zM16.5 8.5a5 5 0 0 1 0 7M19 6a8.5 8.5 0 0 1 0 12")

/** One kind of notification's page: whether and when it comes, how it arrives, and what it looks like. */
@Composable
fun NotifyKindScreen(kind: NotifyKind, onBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val message: (String) -> Unit = { text -> scope.launch { snackbar.showSnackbar(text, withDismissAction = true) } }
    SettingsFrame(kind.title, onBack, snackbar) { KindPage(kind, viewModel, message) }
}

@Composable
private fun KindPage(kind: NotifyKind, viewModel: SettingsViewModel, message: (String) -> Unit) {
    val kinds by viewModel.kinds.collectAsStateWithLifecycle()
    val usual by viewModel.time.collectAsStateWithLifecycle()
    val rememberDeceased by viewModel.rememberDeceased.collectAsStateWithLifecycle()
    val s = kinds.getValue(kind)
    val reminders = rememberReminderSwitch(viewModel, message)
    var pickDays by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf(false) }
    // What Android has, since its settings can change a channel's sound.
    val sound = rememberOnResume(s.sound) { viewModel.channelSound(kind) } ?: s.sound

    SettingsGroup(null) {
        SwitchRow(kind.words.first, kind.words.second, s.on, kind.icon) {
            reminders.set(it) { v -> setKind(kind) { old -> old.copy(on = v) } }
        }
        when (kind) {
            NotifyKind.KEEP_IN_TOUCH -> Unit
            NotifyKind.BACKUP -> MenuRow(
                "Nudge if none for",
                null,
                CalendarIcon,
                s.days.firstOrNull(),
                NUDGES,
                ::nudgeLabel
            ) { d ->
                viewModel.setKind(kind) { it.copy(days = setOfNotNull(d)) }
            }
            else -> ClickRow("Remind me", remindLabel(s.days), CalendarIcon) { pickDays = true }
        }
        if (kind == NotifyKind.BIRTHDAYS) {
            SwitchRow("Passed away too", "Their birthdays as well", rememberDeceased) { viewModel.change { setRememberDeceased(it) } }
        }
    }
    if (kind == NotifyKind.KEEP_IN_TOUCH) {
        SettingsGroup("When") {
            Column(Modifier.selectableGroup()) {
                listOf(false to ("Each person, when due" to null), true to ("A weekly roundup" to "Everyone due, on Sundays"))
                    .forEach { (weekly, words) ->
                        SettingRow(
                            words.first,
                            words.second,
                            modifier = Modifier.selectable(s.weekly == weekly, role = Role.RadioButton) {
                                viewModel.setKind(kind) { it.copy(weekly = weekly) }
                            }
                        ) { RadioButton(s.weekly == weekly, null) }
                    }
            }
        }
    }
    SettingsGroup("How it arrives") {
        ClickRow("Time", if (s.time == null) "Usual time" else "Own time", ClockIcon, trailing = { Value(timeLabel(s.time ?: usual)) }) {
            pickTime = true
        }
        MenuRow("Sound", sound.detail, SoundIcon, sound, Sound.entries, { it.label }, { it.detail }) { viewModel.setSound(kind, it) }
        if (kind.hasStyle && !(kind == NotifyKind.KEEP_IN_TOUCH && s.weekly)) {
            MenuRow("Show as", s.style.detail, BellIcon, s.style, NotifyStyle.entries, { it.label }, { it.detail }) { st ->
                viewModel.setKind(kind) { it.copy(style = st) }
            }
        }
    }
    SettingsGroup("Preview") { NotificationPreview(kind, s) }

    if (pickDays) RemindMeSheet(s.days, { d -> viewModel.setKind(kind) { it.copy(days = d) } }) { pickDays = false }
    if (pickTime) {
        TimeDialog(
            s.time ?: usual,
            { viewModel.setKind(kind) { it.copy(time = null) } }.takeIf { s.time != null },
            { pickTime = false }
        ) { m -> viewModel.setKind(kind) { it.copy(time = m) } }
    }
}

/** The days before a date to remind, ticked straight away; the last one can't be unticked. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RemindMeSheet(days: Set<Int>, onChange: (Set<Int>) -> Unit, onDismiss: () -> Unit) =
    ModalBottomSheet(onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 16.dp)) {
            Text("Remind me", Modifier.padding(horizontal = 24.dp), style = MaterialTheme.typography.headlineSmall)
            Text(
                remindLabel(days),
                Modifier.padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 8.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Box(Modifier.padding(horizontal = 12.dp)) { OffsetChecks(days) { if (it.isNotEmpty()) onChange(it) } }
        }
    }

/** A setting's value on the right of its row. */
@Composable
private fun Value(text: String) =
    Text(text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)

/** A row showing [value] that opens a menu of [choices]. */
@Composable
private fun <T> MenuRow(
    title: String,
    detail: String?,
    icon: ImageVector?,
    value: T,
    choices: List<T>,
    label: (T) -> String,
    sub: (T) -> String? = { null },
    onPick: (T) -> Unit
) = Box {
    var open by remember { mutableStateOf(false) }
    ClickRow(title, detail, icon, trailing = { Value(label(value)) }) { open = true }
    Box(Modifier.align(Alignment.BottomEnd)) {
        DropdownMenu(open, { open = false }) {
            choices.forEach { c ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(label(c))
                            sub(c)?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    },
                    leadingIcon = { RadioButton(c == value, null) },
                    onClick = {
                        open = false
                        onPick(c)
                    }
                )
            }
        }
    }
}

/** The time picker, with "Usual time" when [onUsual] is given. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(minutes: Int, onUsual: (() -> Unit)?, onClose: () -> Unit, onSave: (Int) -> Unit) {
    val context = LocalContext.current
    val state = rememberTimePickerState(minutes / 60, minutes % 60, DateFormat.is24HourFormat(context))
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Time") },
        text = { TimePicker(state) },
        confirmButton = {
            TextButton({
                onSave(state.hour * 60 + state.minute)
                onClose()
            }) { Text("Save") }
        },
        dismissButton = {
            Row {
                onUsual?.let {
                    TextButton({
                        it()
                        onClose()
                    }) { Text("Usual time") }
                }
                TextButton(onClose) { Text("Cancel") }
            }
        }
    )
}

/** A drawn notification of [kind] as [s] has it, with made-up people. */
@Composable
private fun NotificationPreview(kind: NotifyKind, s: KindSettings) {
    val summary = kind.hasStyle && (s.style == NotifyStyle.SUMMARY || (kind == NotifyKind.KEEP_IN_TOUCH && s.weekly))
    val contact = listOf("Call", "WhatsApp", "Message")
    val (title, text, actions) = when (kind) {
        NotifyKind.BIRTHDAYS -> if (summary) {
            Triple("2 birthdays coming up", "Priya turns 30 today, Arjun turns 8 in 3 days", emptyList())
        } else {
            Triple("Priya turns 30 today", "Birthday, Saturday 26 December", contact)
        }
        NotifyKind.ANNIVERSARIES -> if (summary) {
            Triple("2 anniversaries coming up", "Ravi and Anu, 10 years tomorrow, Sam and Lee in a week", emptyList())
        } else {
            Triple("Ravi and Anu, 10 years today", "Wedding anniversary, Saturday 2 January", contact)
        }
        NotifyKind.REMEMBRANCE -> Triple("Remembering Grandpa Rao today", "Passed away, Friday 25 December", emptyList())
        NotifyKind.OTHER -> Triple("Kavya's graduation tomorrow", "Graduation, Sunday 27 December", emptyList())
        NotifyKind.KEEP_IN_TOUCH -> if (summary) {
            Triple("3 people to catch up with", "Arjun, Meera and Sam", emptyList())
        } else {
            Triple("Catch up with Arjun", "Last talked 5 weeks ago", contact + "Log")
        }
        NotifyKind.BACKUP -> Triple("Couldn't save the backup", "Open Backup to check its folder.", emptyList())
    }
    Column(Modifier.fillMaxWidth().padding(16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_stat_banyan), null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
            Text("Banyan, now", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(title, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (actions.isNotEmpty()) {
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                actions.forEach { Text(it, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary) }
            }
        }
    }
}

@Composable
internal fun timeLabel(minutes: Int) = clockTime(LocalContext.current, LocalTime.of(minutes / 60, minutes % 60))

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
