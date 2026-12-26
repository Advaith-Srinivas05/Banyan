package io.github.advaithsrinivas05.banyan.ui.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.net.toUri
import io.github.advaithsrinivas05.banyan.ui.common.AccentSwitch
import io.github.advaithsrinivas05.banyan.ui.common.strokeIcon
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import kotlinx.coroutines.launch

val SunIcon = strokeIcon(
    "Theme",
    "M16 12a4 4 0 1 1-8 0a4 4 0 1 1 8 0M12 2v2M12 20v2M2 12h2M20 12h2M5 5l1.5 1.5M17.5 17.5L19 19M5 19l1.5-1.5M17.5 6.5L19 5"
)
val PaletteIcon = strokeIcon(
    "Colours",
    "M12 3a9 9 0 0 0 0 18c1.1 0 1.6-.8 1.3-1.7c-.4-1.1.3-2.3 1.5-2.3H17a4 4 0 0 0 4-4c0-5-4-10-9-10M8 10.5h.01M12 7.5h.01M16 10.5h.01"
)
val ShieldIcon = strokeIcon("Permissions", "M12 3l8 3v6c0 5-3.5 8-8 9c-4.5-1-8-4-8-9V6zM9 12l2 2l4-4")
val MoonIcon = strokeIcon("Dark", "M20 14.5A8 8 0 1 1 9.5 4a6.5 6.5 0 0 0 10.5 10.5")
val CalendarIcon = strokeIcon("Calendar", "M5 5h14a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2zM3 10h18M8 3v4M16 3v4")
val ClockIcon = strokeIcon("Keep in touch", "M21 12a9 9 0 1 1-18 0a9 9 0 1 1 18 0M12 7v5l3 2")
val ContactIcon = strokeIcon("Contacts", "M16 8a4 4 0 1 1-8 0a4 4 0 1 1 8 0M4 21c1-4 4-6 8-6s7 2 8 6")
val TextIcon = strokeIcon("Texts", "M4 5h16v11H8l-4 4z")
val TrashIcon = strokeIcon("Delete", "M4 7h16M10 11v6M14 11v6M6 7l1 13h10l1-13M9 7V4h6v3")
val SyncIcon = strokeIcon("From contacts", "M20 11a8 8 0 0 0-14-4.5L4 9M4 4v5h5M4 13a8 8 0 0 0 14 4.5l2-2.5M20 20v-5h-5")
val LockIcon = strokeIcon("Locked", "M7 11h10a2 2 0 0 1 2 2v6a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2v-6a2 2 0 0 1 2-2zM8 11V8a4 4 0 0 1 8 0v3")

/** The sentence-case title over a settings card, in the style Home and the Person page use; [first] on a page sits right under its bar. */
@Composable
fun SettingsHeading(text: String, first: Boolean = false) = Text(
    text,
    Modifier.padding(start = 16.dp, top = if (first) 0.dp else 18.dp, bottom = 6.dp),
    style = MaterialTheme.typography.titleSmall,
    fontWeight = FontWeight.SemiBold
)

/** One topic's rows on a card, under an optional [title]; [modifier] is the card's. */
@Composable
fun SettingsGroup(title: String?, first: Boolean = false, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    title?.let { SettingsHeading(it, first) }
    Card(
        modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = LocalContrast.current.cardBorder
    ) { Column(Modifier.fillMaxWidth(), content = content) }
}

/** A settings row. [icon] null keeps the space, so rows under an icon line up; [warn] shows [detail] as a problem. */
@Composable
fun SettingRow(
    title: String,
    detail: String? = null,
    icon: ImageVector? = null,
    warn: Boolean = false,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) = ListItem(
    headlineContent = { Text(title) },
    supportingContent = detail?.let {
        { Text(it, color = if (warn) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant) }
    },
    leadingContent = {
        if (icon != null) Icon(icon, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary) else Spacer(Modifier.size(22.dp))
    },
    trailingContent = trailing,
    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    modifier = modifier
)

@Composable
fun ClickRow(
    title: String,
    detail: String?,
    icon: ImageVector? = null,
    warn: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) = SettingRow(title, detail, icon, warn, Modifier.clickable(onClick = onClick), trailing)

@Composable
fun SwitchRow(title: String, detail: String?, on: Boolean, icon: ImageVector? = null, warn: Boolean = false, onChange: (Boolean) -> Unit) =
    SettingRow(title, detail, icon, warn, Modifier.toggleable(on, role = Role.Switch, onValueChange = onChange)) { AccentSwitch(on) }

fun hasPermission(context: Context, permission: String) = context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

/** Banyan's page in Android settings, where a permission refused for good can be turned back on. */
fun openAppSettings(context: Context) {
    context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri()))
}

/**
 * Asks for [permission] and passes the answer to [onResult]. Android stops showing its prompt after two refusals, so a
 * refusal it no longer asks about opens app settings instead.
 */
@Composable
fun rememberPermissionAsk(permission: String, onResult: (Boolean) -> Unit): () -> Unit {
    val activity = LocalActivity.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted && activity != null && !ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)) {
            openAppSettings(activity)
        }
        onResult(granted)
    }
    return { launcher.launch(permission) }
}

/** Runs an action that changes phone contacts, asking Android's leave first when it's [needed]. A refusal drops the action. */
@Composable
fun rememberContactsWrite(needed: suspend () -> Boolean): (action: () -> Unit) -> Unit {
    val scope = rememberCoroutineScope()
    var waiting by remember { mutableStateOf<(() -> Unit)?>(null) }
    val ask = rememberPermissionAsk(Manifest.permission.WRITE_CONTACTS) { ok ->
        if (ok) waiting?.invoke()
        waiting = null
    }
    return { action ->
        scope.launch {
            if (needed()) {
                waiting = action
                ask()
            } else {
                action()
            }
        }
    }
}
