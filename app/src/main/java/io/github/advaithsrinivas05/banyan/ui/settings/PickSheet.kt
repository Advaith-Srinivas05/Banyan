package io.github.advaithsrinivas05.banyan.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** One choice in a [PickSheet]; a disabled one is shown greyed out to explain why it can't be picked. */
class PickOption<T>(
    val value: T,
    val label: String,
    val detail: String? = null,
    val enabled: Boolean = true,
    val preview: (@Composable () -> Unit)? = null
)

/** A bottom sheet of radio choices; a tap picks and closes it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun <T> PickSheet(
    title: String,
    options: List<PickOption<T>>,
    current: T,
    onDismiss: () -> Unit,
    footer: String? = null,
    onPick: (T) -> Unit
) {
    ModalBottomSheet(onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.navigationBarsPadding().padding(horizontal = 24.dp).padding(bottom = 16.dp)) {
            Text(title, Modifier.padding(bottom = 8.dp), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Column(Modifier.selectableGroup()) {
                options.forEach { o ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .alpha(if (o.enabled) 1f else 0.5f)
                            .selectable(o.value == current, enabled = o.enabled, role = Role.RadioButton) {
                                onPick(o.value)
                                onDismiss()
                            }.padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        o.preview?.invoke()
                        Column(Modifier.weight(1f)) {
                            Text(o.label, style = MaterialTheme.typography.bodyLarge)
                            o.detail?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        RadioButton(o.value == current, null, enabled = o.enabled)
                    }
                }
            }
            footer?.let {
                Text(
                    it,
                    Modifier.padding(top = 8.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
