package io.github.advaithsrinivas05.banyan.ui.common

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.dp
import io.github.advaithsrinivas05.banyan.ui.theme.BarEdge
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import kotlin.math.abs

/** Size of the highlight behind the open tab. */
private val HighlightWidth = 72.dp
private val HighlightHeight = 44.dp

/**
 * The bottom tab bar: icon-only tabs sharing the width, with one highlight that glides to the open tab. [position] is
 * the highlight's tab index, fractional while it moves. It is shared by every tab's bar, so a crossfade between two tabs
 * shows one highlight, not two.
 */
@Composable
fun TabBar(tabs: List<Pair<String, Painter>>, selected: Int, position: () -> Float, onSelect: (Int) -> Unit) {
    val contrast = LocalContrast.current
    val bar = contrast.bar ?: MaterialTheme.colorScheme.surfaceContainerHigh
    val idle = MaterialTheme.colorScheme.onSurfaceVariant
    Surface(color = bar, shadowElevation = 8.dp) {
        Column {
            BarEdge()
            Row(
                Modifier
                    .navigationBarsPadding()
                    .fillMaxWidth()
                    .height(60.dp)
                    .padding(horizontal = 12.dp)
                    .drawBehind {
                        val slot = size.width / tabs.size
                        val w = minOf(HighlightWidth.toPx(), slot)
                        val h = HighlightHeight.toPx()
                        drawRoundRect(
                            contrast.accentFill,
                            Offset(slot * position() + (slot - w) / 2, (size.height - h) / 2),
                            Size(w, h),
                            CornerRadius(h / 2)
                        )
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEachIndexed { i, (label, icon) ->
                    // Each icon takes the highlight's colour as the highlight passes over it.
                    val under = (1f - abs(position() - i)).coerceIn(0f, 1f)
                    BarIcon(
                        icon,
                        label,
                        { onSelect(i) },
                        Modifier.weight(1f),
                        on = i == selected,
                        tint = lerp(idle, contrast.onAccentFill, under),
                        tab = true
                    )
                }
            }
        }
    }
}
