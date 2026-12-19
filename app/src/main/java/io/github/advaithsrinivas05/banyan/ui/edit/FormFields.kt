package io.github.advaithsrinivas05.banyan.ui.edit

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.advaithsrinivas05.banyan.R
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast

/** One group of fields on a rounded card, with the group's icon on the left. */
@Composable
internal fun FieldCard(icon: Painter, content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = LocalContrast.current.cardBorder
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, top = 4.dp, bottom = 4.dp)) {
            Icon(icon, null, Modifier.padding(top = 18.dp).size(22.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), content = content)
        }
    }
}

/** The small accent label above a value. */
@Composable
internal fun FieldLabel(text: String, error: Boolean = false) {
    Text(
        text,
        Modifier.clearAndSetSemantics {},
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    )
}

/** Label, value and an underline that turns accent while focused; [trailing] sits beside it and [side] over the line. */
@Composable
internal fun FieldFrame(
    label: @Composable () -> Unit,
    focused: Boolean = false,
    error: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    side: (@Composable () -> Unit)? = null,
    value: @Composable () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(top = 12.dp, bottom = 4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    label()
                    Spacer(Modifier.height(4.dp))
                    value()
                }
                side?.invoke()
            }
            Spacer(Modifier.height(8.dp))
            val colors = MaterialTheme.colorScheme
            HorizontalDivider(
                thickness = if (focused) 2.dp else 1.dp,
                color = if (error != null) {
                    colors.error
                } else if (focused) {
                    colors.primary
                } else {
                    colors.outlineVariant
                }
            )
            error?.let { Text(it, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodySmall, color = colors.error) }
        }
        if (trailing != null) trailing() else Spacer(Modifier.width(16.dp))
    }
}

@Composable
internal fun UnderlineField(
    label: String,
    value: String,
    onValue: (String) -> Unit,
    placeholder: String? = null,
    keyboard: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    singleLine: Boolean = true,
    minLines: Int = 1,
    error: String? = null,
    labelContent: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    FieldFrame(labelContent ?: { FieldLabel(label, error != null) }, focused, error, trailing) {
        val style = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface)
        BasicTextField(
            value = value,
            onValueChange = onValue,
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
            textStyle = style,
            keyboardOptions = KeyboardOptions(capitalization = capitalization, keyboardType = keyboard),
            singleLine = singleLine,
            minLines = minLines,
            interactionSource = interaction,
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty() && placeholder != null) {
                        Text(placeholder, style = style, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    inner()
                }
            }
        )
    }
}

/** A label that opens a menu of common choices, plus a custom one the user types. */
@Composable
internal fun LabelMenu(current: String, options: List<String>, onPick: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    var custom by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier.clickable(onClickLabel = "Change label") { open = true }.padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FieldLabel(current)
            Icon(Icons.Default.KeyboardArrowDown, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
        }
        DropdownMenu(open, { open = false }) {
            options.forEach {
                DropdownMenuItem({ Text(it) }, {
                    onPick(it)
                    open = false
                })
            }
            DropdownMenuItem({ Text("Custom label") }, {
                open = false
                custom = true
            })
        }
    }
    if (custom) {
        var text by remember { mutableStateOf(current.takeUnless { it in options }.orEmpty()) }
        AlertDialog(
            onDismissRequest = { custom = false },
            title = { Text("Custom label") },
            text = { OutlinedTextField(text, { text = it }, singleLine = true) },
            confirmButton = {
                TextButton({
                    onPick(text.trim())
                    custom = false
                }, enabled = text.isNotBlank()) { Text("OK") }
            },
            dismissButton = { TextButton({ custom = false }) { Text("Cancel") } }
        )
    }
}

@Composable
internal fun RemoveButton(onClick: () -> Unit) {
    IconButton(onClick) {
        Icon(painterResource(R.drawable.ic_remove_circle), "Remove", tint = MaterialTheme.colorScheme.error)
    }
}

/** The last line of a card: what to add, with a plus at the end. */
@Composable
internal fun AddRow(text: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text,
            Modifier.weight(1f).padding(vertical = 14.dp),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Icon(Icons.Default.Add, null, Modifier.padding(horizontal = 12.dp), tint = MaterialTheme.colorScheme.primary)
    }
}
