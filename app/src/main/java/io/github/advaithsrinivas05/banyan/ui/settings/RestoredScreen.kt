package io.github.advaithsrinivas05.banyan.ui.settings

import android.Manifest
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import io.github.advaithsrinivas05.banyan.data.backup.WasOn
import io.github.advaithsrinivas05.banyan.ui.common.BellIcon
import io.github.advaithsrinivas05.banyan.ui.nav.AddDatesRoute
import io.github.advaithsrinivas05.banyan.ui.nav.CalendarsRoute
import io.github.advaithsrinivas05.banyan.ui.nav.RestoredRoute
import io.github.advaithsrinivas05.banyan.ui.nav.SettingsPageRoute
import io.github.advaithsrinivas05.banyan.ui.phone.AddToCalendarIcon
import io.github.advaithsrinivas05.banyan.ui.theme.BarEdge
import io.github.advaithsrinivas05.banyan.ui.theme.accentButtonColors
import io.github.advaithsrinivas05.banyan.ui.theme.pageTopAppBarColors
import kotlinx.coroutines.launch

/** What a restore brought back, and switches for what was on in the backup but needs this phone's permission. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RestoredScreen(
    route: RestoredRoute,
    onBack: () -> Unit,
    onDone: () -> Unit,
    onOpen: (NavKey) -> Unit,
    settings: SettingsViewModel = hiltViewModel(),
    phone: PhoneSettingsViewModel = hiltViewModel()
) {
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val message: (String) -> Unit = { text -> scope.launch { snackbar.showSnackbar(text, withDismissAction = true) } }
    val on = route.on.filter { settings.logsAvailable || (it != WasOn.CALL_LOG && it != WasOn.TEXTS) }
    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("Backup restored") },
                    navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                    colors = pageTopAppBarColors()
                )
                BarEdge()
            }
        },
        bottomBar = {
            Button(
                onDone,
                Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 16.dp).height(52.dp),
                colors = accentButtonColors()
            ) { Text("Done") }
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Row(Modifier.padding(16.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
                Box(
                    Modifier.size(48.dp).background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Default.Check, null, tint = MaterialTheme.colorScheme.onSecondaryContainer) }
                Text(
                    "${people(route.people)}, ${count(route.groups, "group")} and ${count(route.photos, "photo")} are back.",
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            if (on.isNotEmpty()) {
                SettingsGroup("Turn these on again") { WereOn(on, settings, phone, message, onOpen) }
                Text(
                    "They were on in this backup. Android asks again on a new phone.",
                    Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun WereOn(
    on: List<WasOn>,
    settings: SettingsViewModel,
    phone: PhoneSettingsViewModel,
    message: (String) -> Unit,
    onOpen: (NavKey) -> Unit
) {
    if (WasOn.DATE_REMINDERS in on || WasOn.KEEP_IN_TOUCH in on) {
        val dates by settings.dates.collectAsStateWithLifecycle()
        val keep by settings.keepInTouch.collectAsStateWithLifecycle()
        val reminders = rememberReminderSwitch(settings, message)
        val kinds = listOfNotNull("birthdays".takeIf { WasOn.DATE_REMINDERS in on }, "keep in touch".takeIf { WasOn.KEEP_IN_TOUCH in on })
        SwitchRow("Reminders", sentence(kinds), dates || keep, BellIcon) {
            reminders.set(it) { v ->
                if (WasOn.DATE_REMINDERS in on) setDateReminders(v)
                if (WasOn.KEEP_IN_TOUCH in on) setKeepInTouchReminders(v)
            }
        }
    }
    if (WasOn.CONTACTS in on) {
        val contacts by phone.contacts.collectAsStateWithLifecycle()
        PermissionSwitch(
            "Phone contacts",
            "Keeps linked people up to date",
            ContactIcon,
            Manifest.permission.READ_CONTACTS,
            contacts,
            phone::setContacts
        )
    }
    if (WasOn.CALL_LOG in on) {
        val calls by phone.callLog.collectAsStateWithLifecycle()
        PermissionSwitch("Read call log", "Calls show up in Activity", Icons.Default.Call, Manifest.permission.READ_CALL_LOG, calls) {
            phone.setReading(calls = true, on = it) { r -> message(readMessage(r)) }
        }
    }
    if (WasOn.TEXTS in on) {
        val texts by phone.texts.collectAsStateWithLifecycle()
        PermissionSwitch("Read texts", "Who and when, never the words", TextIcon, Manifest.permission.READ_SMS, texts) {
            phone.setReading(calls = false, on = it) { r -> message(readMessage(r)) }
        }
    }
    if (WasOn.CALENDARS in on) {
        val names by phone.calendarNames.collectAsStateWithLifecycle()
        LifecycleResumeEffect(Unit) {
            phone.refresh()
            onPauseOrDispose {}
        }
        ClickRow("Read dates from calendars", names ?: "Pick your calendars again", CalendarIcon) { onOpen(CalendarsRoute) }
    }
    if (WasOn.ADD_DATES in on) {
        val addsTo by phone.addsTo.collectAsStateWithLifecycle()
        LifecycleResumeEffect(Unit) {
            phone.refresh()
            onPauseOrDispose {}
        }
        ClickRow("Add dates to a calendar", addsTo ?: "Pick your calendar again", AddToCalendarIcon) { onOpen(AddDatesRoute) }
    }
    if (WasOn.DRIVE in on) {
        val drive by settings.drive.collectAsStateWithLifecycle()
        ClickRow("Google Drive backup", drive.account ?: "Sign in again", CloudIcon) { onOpen(SettingsPageRoute(SettingsPage.BACKUP)) }
    }
    if (WasOn.APP_LOCK in on) AppLockRow(settings, message)
}
