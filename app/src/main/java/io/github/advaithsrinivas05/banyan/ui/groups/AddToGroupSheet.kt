package io.github.advaithsrinivas05.banyan.ui.groups

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.advaithsrinivas05.banyan.data.db.Tag
import io.github.advaithsrinivas05.banyan.ui.edit.NewTagDialog
import io.github.advaithsrinivas05.banyan.ui.theme.accentButtonColors

/**
 * Ticks groups to add [count] people to. "New group" makes one on the spot through [onCreate] and ticks it.
 * [groups] are the ones offered; [onDone] gets the ticked ids.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToGroupSheet(count: Int, groups: List<Tag>, onCreate: (Tag) -> Unit, onDismiss: () -> Unit, onDone: (Set<String>) -> Unit) {
    var picked by remember { mutableStateOf(emptySet<String>()) }
    var made by remember { mutableStateOf(emptyList<Tag>()) }
    var creating by remember { mutableStateOf(false) }
    val shown = (made + groups).distinctBy { it.id }
    ModalBottomSheet(onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.navigationBarsPadding().padding(horizontal = 24.dp).padding(bottom = 16.dp)) {
            Text(
                if (count == 1) "Add to" else "Add $count people to",
                Modifier.padding(bottom = 4.dp),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                Row(
                    Modifier.fillMaxWidth().clickable { creating = true }.padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(Icons.Default.Add, null, tint = MaterialTheme.colorScheme.primary)
                    Text("New group", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                }
                shown.forEach { t ->
                    val on = t.id in picked
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .toggleable(on, role = Role.Checkbox) { picked = if (it) picked + t.id else picked - t.id }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(Modifier.size(24.dp).padding(6.dp).clip(CircleShape).background(Color(t.color)))
                        Text(t.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                        Checkbox(on, null)
                    }
                }
            }
            Button(
                { onDone(picked) },
                Modifier.fillMaxWidth().padding(top = 12.dp),
                enabled = picked.isNotEmpty(),
                colors = accentButtonColors()
            ) { Text(if (picked.size > 1) "Add to ${picked.size} groups" else "Add") }
        }
    }
    if (creating) {
        NewTagDialog(emptyList(), onDismiss = { creating = false }, noun = "group") { name, color, _ ->
            val tag = Tag(name = name, color = color)
            onCreate(tag)
            made = made + tag
            picked = picked + tag.id
            creating = false
        }
    }
}
