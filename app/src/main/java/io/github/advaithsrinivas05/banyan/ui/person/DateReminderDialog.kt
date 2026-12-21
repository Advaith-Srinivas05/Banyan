package io.github.advaithsrinivas05.banyan.ui.person

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.advaithsrinivas05.banyan.data.db.ImportantDate
import io.github.advaithsrinivas05.banyan.domain.DEFAULT_OFFSETS
import io.github.advaithsrinivas05.banyan.domain.DateType
import io.github.advaithsrinivas05.banyan.domain.ReminderDefaults
import io.github.advaithsrinivas05.banyan.domain.offsetsLabel
import io.github.advaithsrinivas05.banyan.domain.reminderOffsets
import io.github.advaithsrinivas05.banyan.ui.settings.OffsetChecks

fun ImportantDate.offsets(r: ReminderDefaults, deceased: Boolean) =
    reminderOffsets(type, reminderEnabled, reminderOffsets, deceased, r.days[type], r.rememberDeceased)

private enum class BellChoice { DEFAULT, OFF, CHOOSE }

/** Default, off, or a chosen set of days before, for one date. */
@Composable
fun DateReminderDialog(
    title: String,
    date: ImportantDate,
    deceased: Boolean,
    defaults: ReminderDefaults,
    onDismiss: () -> Unit,
    onDone: (ImportantDate) -> Unit
) = RemindersDialog("$title reminders", date, deceased, defaults, onDismiss) { apply -> onDone(apply(date, deceased)) }

/**
 * The same choice for several dates, starting from [date]'s. [onDone] gets what the choice does to a date, given whether
 * its person has passed away.
 */
@Composable
fun RemindersDialog(
    title: String,
    date: ImportantDate,
    deceased: Boolean,
    defaults: ReminderDefaults,
    onDismiss: () -> Unit,
    onDone: (apply: (ImportantDate, Boolean) -> ImportantDate) -> Unit
) {
    val start = when {
        date.reminderEnabled == false -> BellChoice.OFF
        date.reminderOffsets != null -> BellChoice.CHOOSE
        date.offsets(defaults, deceased).isEmpty() -> BellChoice.OFF
        else -> BellChoice.DEFAULT
    }
    var choice by remember { mutableStateOf(start) }
    val usual = defaults.days[date.type] ?: DEFAULT_OFFSETS
    var picked by remember { mutableStateOf(date.offsets(defaults, deceased).ifEmpty { usual }) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.selectableGroup().verticalScroll(rememberScrollState())) {
                listOf(
                    BellChoice.DEFAULT to "Use the default",
                    BellChoice.OFF to "Don't remind me",
                    BellChoice.CHOOSE to "Choose"
                ).forEach { (c, label) ->
                    Row(
                        Modifier.fillMaxWidth().selectable(choice == c, role = Role.RadioButton) { choice = c }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(choice == c, null)
                        Column(Modifier.padding(start = 16.dp)) {
                            Text(label)
                            if (c == BellChoice.DEFAULT) {
                                Text(
                                    offsetsLabel(usual),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                if (choice == BellChoice.CHOOSE) Box(Modifier.padding(start = 24.dp)) { OffsetChecks(picked) { picked = it } }
            }
        },
        confirmButton = {
            TextButton({
                val c = choice
                val days = picked.sorted().joinToString(",")
                onDone { d, dead ->
                    // Dates follow the defaults on their own, except those of people who have passed away (other than the day itself).
                    val followsByItself = !dead || d.type == DateType.DEATH
                    when (c) {
                        BellChoice.DEFAULT -> d.copy(reminderEnabled = if (followsByItself) null else true, reminderOffsets = null)
                        BellChoice.OFF -> d.copy(reminderEnabled = false, reminderOffsets = null)
                        BellChoice.CHOOSE -> d.copy(reminderEnabled = true, reminderOffsets = days)
                    }
                }
            }, enabled = choice != BellChoice.CHOOSE || picked.isNotEmpty()) { Text("Done") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } }
    )
}
