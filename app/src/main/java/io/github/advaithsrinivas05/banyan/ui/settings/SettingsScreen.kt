package io.github.advaithsrinivas05.banyan.ui.settings

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.advaithsrinivas05.banyan.BuildConfig
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.SampleFamily
import io.github.advaithsrinivas05.banyan.data.ThemeMode
import io.github.advaithsrinivas05.banyan.data.repo.KeepInTouchRepository
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.ui.common.Avatar
import io.github.advaithsrinivas05.banyan.ui.common.displayName
import io.github.advaithsrinivas05.banyan.ui.theme.BarEdge
import io.github.advaithsrinivas05.banyan.ui.theme.pageTopAppBarColors
import io.github.advaithsrinivas05.banyan.work.KeepInTouchWorker
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel
@Inject
constructor(
    @ApplicationContext private val context: Context,
    people: PersonRepository,
    private val sample: SampleFamily,
    private val settings: AppSettings,
    private val keepInTouch: KeepInTouchRepository
) : ViewModel() {
    val themeMode = settings.themeMode

    val reminders = settings.keepInTouchReminders

    fun setReminders(on: Boolean) {
        settings.setKeepInTouchReminders(on)
        if (on) KeepInTouchWorker.schedule(context, replace = true) else KeepInTouchWorker.cancel(context)
    }

    fun checkNow() {
        viewModelScope.launch { KeepInTouchWorker.check(context, keepInTouch) }
    }

    fun setThemeMode(mode: ThemeMode) = settings.setThemeMode(mode)

    val me = people.me().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun loadSample() {
        viewModelScope.launch { sample.load() }
    }

    fun growFamily() {
        viewModelScope.launch { sample.grow() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit, onOpenPerson: (String) -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val me by viewModel.me.collectAsStateWithLifecycle()
    var confirmSample by remember { mutableStateOf(false) }
    var pickTheme by remember { mutableStateOf(false) }
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            viewModel.setReminders(true)
        } else {
            Toast.makeText(context, "Allow notifications in system settings to get reminders.", Toast.LENGTH_LONG).show()
        }
    }
    val toggleReminders: (Boolean) -> Unit = { on ->
        val granted = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (on && !granted) askPermission.launch(Manifest.permission.POST_NOTIFICATIONS) else viewModel.setReminders(on)
    }
    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("Settings") },
                    navigationIcon = {
                        IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                    },
                    colors = pageTopAppBarColors()
                )
                BarEdge()
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())) {
            me?.let { person ->
                ListItem(
                    headlineContent = { Text(person.displayName) },
                    supportingContent = { Text("Your profile") },
                    leadingContent = { Avatar(person, 48.dp) },
                    modifier = Modifier.clickable { onOpenPerson(person.id) }
                )
                HorizontalDivider()
            }
            ListItem(
                headlineContent = { Text("Theme") },
                supportingContent = { Text(themeMode.label) },
                modifier = Modifier.clickable { pickTheme = true }
            )
            HorizontalDivider()
            ListItem(
                headlineContent = { Text("Keep-in-touch reminders") },
                supportingContent = { Text("A notification around 10am when it's time to catch up with someone") },
                trailingContent = { Switch(reminders, null) },
                modifier = Modifier.toggleable(reminders, role = Role.Switch, onValueChange = toggleReminders)
            )
            HorizontalDivider()
            ListItem(
                headlineContent = { Text("Version") },
                supportingContent = { Text(BuildConfig.VERSION_NAME) }
            )
            if (BuildConfig.DEBUG) {
                HorizontalDivider()
                ListItem(
                    headlineContent = { Text("Replace data with sample family") },
                    supportingContent = { Text("Debug builds only") },
                    modifier = Modifier.clickable { confirmSample = true }
                )
                ListItem(
                    headlineContent = { Text("Add test relatives") },
                    supportingContent = { Text("Adds about 34 relatives around your family. Debug builds only") },
                    modifier = Modifier.clickable { viewModel.growFamily() }
                )
                ListItem(
                    headlineContent = { Text("Run keep-in-touch check now") },
                    supportingContent = { Text("Sends today's reminder if anyone is due. Debug builds only") },
                    modifier = Modifier.clickable { viewModel.checkNow() }
                )
            }
        }
    }
    if (pickTheme) {
        AlertDialog(
            onDismissRequest = { pickTheme = false },
            title = { Text("Theme") },
            text = {
                Column(Modifier.selectableGroup()) {
                    ThemeMode.entries.forEach { mode ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .selectable(mode == themeMode, role = Role.RadioButton) {
                                    viewModel.setThemeMode(mode)
                                    pickTheme = false
                                }.padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(mode == themeMode, null)
                            Text(mode.label, Modifier.padding(start = 16.dp))
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton({ pickTheme = false }) { Text("Cancel") } }
        )
    }
    if (confirmSample) {
        AlertDialog(
            onDismissRequest = { confirmSample = false },
            title = { Text("Replace all data?") },
            text = { Text("Everyone you added, their photos and your own tags will be deleted, then a sample family is added.") },
            confirmButton = {
                TextButton({
                    confirmSample = false
                    viewModel.loadSample()
                }) { Text("Replace") }
            },
            dismissButton = { TextButton({ confirmSample = false }) { Text("Cancel") } }
        )
    }
}
