package io.github.advaithsrinivas05.banyan.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast

/**
 * A pill of icon buttons floating just above the bottom edge, 60dp tall, hugging its icons.
 */
@Composable
fun FloatingBar(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Surface(
        modifier
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
        shape = CircleShape,
        color = LocalContrast.current.bar ?: MaterialTheme.colorScheme.surfaceContainerHigh,
        border = LocalContrast.current.cardBorder,
        shadowElevation = 6.dp
    ) {
        Row(
            Modifier.height(60.dp).padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            content()
        }
    }
}

/**
 * An icon in a [FloatingBar] or [TabBar]; its [label] shows on long press and is what screen readers say. [on] marks it
 * with a rounded highlight; a [tab]'s highlight is drawn by its [TabBar] instead, and its tint is left to the caller.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarIcon(
    icon: Painter,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.width(64.dp),
    on: Boolean = false,
    enabled: Boolean = true,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    tab: Boolean = false
) {
    val fill = LocalContrast.current
    // The tooltip doesn't pass a Row weight on, so the slot is a Box of its own.
    Box(modifier, contentAlignment = Alignment.Center) {
        TooltipBox(
            TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
            { PlainTooltip { Text(label) } },
            rememberTooltipState()
        ) {
            Box(
                Modifier
                    .widthIn(max = 72.dp)
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(CircleShape)
                    .background(if (on && !tab) fill.accentFill else Color.Transparent)
                    .clickable(enabled = enabled, role = if (tab) Role.Tab else Role.Button, onClick = onClick)
                    .alpha(if (enabled) 1f else 0.38f)
                    .semantics { if (tab) selected = on },
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, label, tint = if (on && !tab) fill.onAccentFill else tint)
            }
        }
    }
}
