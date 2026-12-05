package io.github.advaithsrinivas05.banyan.ui.edit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.advaithsrinivas05.banyan.data.db.Tag

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewTagDialog(parents: List<Tag>, onDismiss: () -> Unit, onCreate: (name: String, color: Int, parentId: String?) -> Unit) {
    var name by remember { mutableStateOf("") }
    var color by remember { mutableIntStateOf(tagPalette.first()) }
    var parent by remember { mutableStateOf<Tag?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New tag") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Name") }, placeholder = { Text("College") }, singleLine = true)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    tagPalette.forEachIndexed { i, c ->
                        val picked = c == color
                        Box(
                            Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(c))
                                .border(if (picked) 3.dp else 0.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                .selectable(picked) { color = c }
                                .semantics { contentDescription = "Colour ${i + 1}" }
                        )
                    }
                }
                if (parents.isNotEmpty()) {
                    Text("Inside another tag (optional)", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        parents.forEach { p ->
                            FilterChip(parent == p, { parent = if (parent == p) null else p }, { Text(p.name) })
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton({ onCreate(name, color, parent?.id) }, enabled = name.isNotBlank()) { Text("Create") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } }
    )
}
