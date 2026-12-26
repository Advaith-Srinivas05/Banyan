package io.github.advaithsrinivas05.banyan.ui.people

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel

/**
 * The People list over whatever is open, to pick one person ([onPick]) or several ([onPickMany]) or, unless [pick] is
 * Banyan only, add someone new ([onAdd]). [key] gives it its own list, so the host screen's People list keeps its search and picks.
 */
@Composable
fun PeoplePicker(
    pick: PeoplePick,
    key: String,
    onDismiss: () -> Unit,
    onPick: (Entry) -> Unit = {},
    onPickMany: (List<String>) -> Unit = {},
    onAdd: () -> Unit = {}
) {
    Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val view = LocalView.current
        val light = MaterialTheme.colorScheme.background.luminance() > 0.5f
        LaunchedEffect(light) {
            (view.parent as? DialogWindowProvider)?.window?.let {
                WindowCompat.getInsetsController(it, view).isAppearanceLightStatusBars = light
            }
        }
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            PeopleScreen(
                onOpen = {},
                onAdd = { onAdd() },
                onBack = onDismiss,
                pick = pick,
                onPick = onPick,
                onPickMany = onPickMany,
                viewModel = hiltViewModel(key = key)
            )
        }
    }
}
