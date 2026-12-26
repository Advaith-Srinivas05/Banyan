package io.github.advaithsrinivas05.banyan.ui.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import io.github.advaithsrinivas05.banyan.data.db.Tag
import io.github.advaithsrinivas05.banyan.ui.groups.Swatches

/** Creates a tag. [parents] are offered as an optional parent for it. */
@Composable
fun NewTagDialog(
    parents: List<Tag>,
    onDismiss: () -> Unit,
    noun: String = "tag",
    title: String = "New $noun",
    onCreate: (name: String, color: Int, parentId: String?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    var color by remember { mutableIntStateOf(tagPalette.first()) }
    var parent by remember { mutableStateOf<Tag?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    name,
                    { name = it },
                    Modifier.focusRequester(focus),
                    label = { Text("Name") },
                    placeholder = { Text("College") },
                    singleLine = true
                )
                Swatches(color) { color = it }
                if (parents.isNotEmpty()) {
                    Text("Inside another $noun (optional)", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        parents.forEach { p ->
                            FilterChip(parent == p, { parent = if (parent == p) null else p }, { Text(p.name) })
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton({ onCreate(name.trim(), color, parent?.id) }, enabled = name.isNotBlank()) { Text("Create") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } }
    )
}
