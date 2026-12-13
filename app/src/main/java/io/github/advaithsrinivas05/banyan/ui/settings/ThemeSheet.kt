package io.github.advaithsrinivas05.banyan.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.advaithsrinivas05.banyan.data.ThemeColors
import io.github.advaithsrinivas05.banyan.data.ThemeMode
import io.github.advaithsrinivas05.banyan.ui.common.strokeIcon
import io.github.advaithsrinivas05.banyan.ui.theme.PaletteMode
import io.github.advaithsrinivas05.banyan.ui.theme.materialYouAvailable
import io.github.advaithsrinivas05.banyan.ui.theme.paletteFor
import io.github.advaithsrinivas05.banyan.ui.theme.pureBlack

/** One sheet for the whole theme: the look on top, the colours below, each drawn as a small Home in that look. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ThemeSheet(
    mode: ThemeMode,
    colors: ThemeColors,
    onMode: (ThemeMode) -> Unit,
    onColors: (ThemeColors) -> Unit,
    onDismiss: () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    ModalBottomSheet(onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 16.dp)) {
            Text("Theme", Modifier.padding(bottom = 12.dp), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                ThemeMode.entries.forEachIndexed { i, m ->
                    SegmentedButton(
                        selected = m == mode,
                        onClick = { onMode(m) },
                        shape = SegmentedButtonDefaults.itemShape(i, ThemeMode.entries.size),
                        // Icon over label: side by side, AMOLED doesn't fit a quarter of a phone.
                        icon = {},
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
            Text(
                mode.detail,
                Modifier.padding(top = 8.dp, bottom = 16.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ThemeColors.entries.chunked(4).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { c ->
                            val palette = paletteFor(c)
                            val look = when {
                                mode == ThemeMode.LIGHT || (mode == ThemeMode.SYSTEM && !systemDark) -> palette.light
                                mode == ThemeMode.BLACK -> palette.dark.pureBlack()
                                else -> palette.dark
                            }
                            ColourCard(c, look, c == colors, Modifier.weight(1f)) { onColors(c) }
                        }
                    }
                }
            }
        }
    }
}

/** [colors] as a tiny Home: the brand band, a card with an avatar, and the accent fill. */
@Composable
private fun ColourCard(colors: ThemeColors, look: PaletteMode, picked: Boolean, modifier: Modifier, onPick: () -> Unit) {
    val enabled = colors != ThemeColors.MATERIAL_YOU || materialYouAvailable()
    val ring = if (picked) MaterialTheme.colorScheme.primary else Color.Transparent
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier
            .alpha(if (enabled) 1f else 0.45f)
            .selectable(picked, enabled = enabled, role = Role.RadioButton, onClick = onPick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.border(2.dp, ring, RoundedCornerShape(16.dp)).padding(3.dp)) {
            Column(
                Modifier.fillMaxWidth()
                    .aspectRatio(0.78f)
                    .clip(shape)
                    .border(look.contrast.cardBorder ?: BorderStroke(1.dp, look.scheme.outlineVariant), shape)
                    .background(look.scheme.background)
            ) {
                Box(Modifier.fillMaxWidth().height(22.dp).background(look.brand.container).padding(6.dp)) {
                    Box(Modifier.width(22.dp).height(4.dp).clip(CircleShape).background(look.brand.content))
                }
                Column(
                    Modifier.padding(5.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(look.scheme.surfaceContainerLow)
                        .padding(5.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(12.dp).clip(CircleShape).background(look.scheme.secondary))
                        Spacer(Modifier.width(4.dp))
                        Box(Modifier.weight(1f).height(4.dp).clip(CircleShape).background(look.scheme.onSurface))
                    }
                    Spacer(Modifier.height(5.dp))
                    Box(Modifier.fillMaxWidth(0.7f).height(3.dp).clip(CircleShape).background(look.scheme.onSurfaceVariant))
                }
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier.padding(5.dp).fillMaxWidth().height(10.dp).clip(CircleShape).background(look.contrast.accentFill)
                )
            }
        }
        Text(
            colors.label,
            Modifier.padding(top = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (picked) FontWeight.Bold else FontWeight.Normal,
            textAlign = TextAlign.Center,
            maxLines = 2
        )
        if (!enabled) {
            Text(
                "Needs Android 12",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

private val ThemeMode.detail get() = when (this) {
    ThemeMode.SYSTEM -> "Follows your phone's dark mode setting"
    ThemeMode.LIGHT -> "Always light"
    ThemeMode.DARK -> "Always dark"
    ThemeMode.BLACK -> "Dark on true black. Saves battery on OLED screens."
}

private val ThemeMode.icon get() = when (this) {
    ThemeMode.SYSTEM -> AutoIcon
    ThemeMode.LIGHT -> SunIcon
    ThemeMode.DARK -> MoonIcon
    ThemeMode.BLACK -> NightIcon
}

private fun filledIcon(name: String, stroke: String, fill: String) = ImageVector
    .Builder(name, 24.dp, 24.dp, 24f, 24f)
    .addPath(addPathNodes(fill), fill = SolidColor(Color.Black))
    .addPath(addPathNodes(stroke), stroke = SolidColor(Color.Black), strokeLineWidth = 2f)
    .build()

private const val CIRCLE = "M21 12a9 9 0 1 1-18 0a9 9 0 1 1 18 0"
private val AutoIcon = filledIcon("Auto", CIRCLE, "M12 3a9 9 0 0 0 0 18z")
private val NightIcon = strokeIcon("AMOLED", "M17 15.5A7 7 0 1 1 8.5 6a5.5 5.5 0 0 0 8.5 9.5M18 3v4M16 5h4M21 9v2M20 10h2")
