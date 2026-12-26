package io.github.advaithsrinivas05.banyan.ui.common

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp

/**
 * The search box every list of people uses, starting from [query] and telling [onQuery] each change. [focus] puts
 * the cursor in it straight away.
 */
@Composable
fun PeopleSearchField(
    query: String,
    onQuery: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search people",
    focus: Boolean = false,
    colors: TextFieldColors = OutlinedTextFieldDefaults.colors()
) {
    // What's typed lives here. A list's query often comes back through a view model a moment later, and showing that
    // would reset the field to a few letters ago and throw the cursor back with it.
    var text by remember { mutableStateOf(TextFieldValue(query, TextRange(query.length))) }
    fun type(v: TextFieldValue) {
        val changed = v.text != text.text
        text = v
        if (changed) onQuery(v.text)
    }
    val requester = remember { FocusRequester() }
    if (focus) LaunchedEffect(Unit) { requester.requestFocus() }
    OutlinedTextField(
        text,
        ::type,
        modifier.focusRequester(requester),
        placeholder = { Text(placeholder, maxLines = 1) },
        leadingIcon = { Icon(Icons.Default.Search, null) },
        trailingIcon = {
            if (text.text.isNotEmpty()) IconButton({ type(TextFieldValue()) }) { Icon(Icons.Default.Clear, "Clear search") }
        },
        singleLine = true,
        shape = RoundedCornerShape(28.dp),
        colors = colors
    )
}
