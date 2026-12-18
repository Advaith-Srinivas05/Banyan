package io.github.advaithsrinivas05.banyan.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.advaithsrinivas05.banyan.data.ThemeMode
import io.github.advaithsrinivas05.banyan.ui.common.strokeIcon

/** Light, Dark or AMOLED. The colours are read while drawing, so they can follow a swipe without recomposing. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ModePicker(mode: ThemeMode, onMode: (ThemeMode) -> Unit, picked: () -> Color, outline: () -> Color) =
    SingleChoiceSegmentedButtonRow(
        Modifier.fillMaxWidth().clip(CircleShape).drawBehind {
            val third = size.width / ThemeMode.entries.size
            val start = if (layoutDirection == LayoutDirection.Ltr) mode.ordinal else ThemeMode.entries.lastIndex - mode.ordinal
            drawRect(picked(), Offset(third * start, 0f), Size(third, size.height))
            val line = 1.dp.toPx()
            for (i in 1 until ThemeMode.entries.size) drawLine(outline(), Offset(third * i, 0f), Offset(third * i, size.height), line)
            val edge = Size(size.width - line, size.height - line)
            drawRoundRect(outline(), Offset(line / 2, line / 2), edge, CornerRadius(edge.height / 2), Stroke(line))
        }
    ) {
        ThemeMode.entries.forEachIndexed { i, m ->
            SegmentedButton(
                selected = m == mode,
                onClick = { onMode(m) },
                shape = SegmentedButtonDefaults.itemShape(i, ThemeMode.entries.size),
                // Icon over label: side by side, AMOLED doesn't fit a third of a phone with large text.
                icon = {},
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = Color.Transparent,
                    inactiveContainerColor = Color.Transparent
                ),
                border = BorderStroke(0.dp, Color.Transparent),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                label = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(m.icon, null, Modifier.size(18.dp))
                        Text(
                            m.label,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = 12.sp)
                        )
                    }
                }
            )
        }
    }

private val ThemeMode.icon get() = when (this) {
    ThemeMode.LIGHT -> SunIcon
    ThemeMode.DARK -> MoonIcon
    ThemeMode.BLACK -> NightIcon
}

private val NightIcon = strokeIcon("AMOLED", "M17 15.5A7 7 0 1 1 8.5 6a5.5 5.5 0 0 0 8.5 9.5M18 3v4M16 5h4M21 9v2M20 10h2")
