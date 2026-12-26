package io.github.advaithsrinivas05.banyan.ui.edit

import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs

/** "23 August 1998", or "23 August" when the year isn't known. */
internal fun formatDate(day: Int, month: Int, year: Int?, locale: Locale): String =
    listOfNotNull(day.toString(), Month.of(month).getDisplayName(TextStyle.FULL, locale), year?.toString()).joinToString(" ")

/**
 * Day, month and year wheels. The year wheel starts with a blank slot for dates whose year
 * isn't known; without a year, 29 February is allowed.
 */
@Composable
fun DateWheelDialog(day: Int, month: Int, year: Int?, onDismiss: () -> Unit, onDone: (day: Int, month: Int, year: Int?) -> Unit) {
    val today = remember { LocalDate.now() }
    val unset = day == 0 || month == 0
    var d by remember { mutableIntStateOf(if (unset) today.dayOfMonth else day) }
    var m by remember { mutableIntStateOf(if (unset) today.monthValue else month) }
    var y by remember { mutableStateOf(if (unset) null else year) }
    // Reaches back to the date's own year, as an imported family tree can hold older ones.
    val years = remember { listOf<Int?>(null) + (maxOf(today.year, y ?: 0) downTo minOf(1800, y ?: 1800)) }
    // 2000 was a leap year, so a date without a year can be 29 February.
    val maxDay = YearMonth.of(y ?: 2000, m).lengthOfMonth()
    val shownDay = d.coerceAtMost(maxDay)
    val locale = LocalConfiguration.current.locales[0]
    val months = remember(locale) { Month.entries.map { it.getDisplayName(TextStyle.SHORT, locale).uppercase(locale) } }
    val header =
        y?.let { LocalDate.of(it, m, shownDay).format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy", locale)) }
            ?: formatDate(shownDay, m, null, locale)

    Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Column(Modifier.padding(top = 24.dp, bottom = 8.dp)) {
                Text(
                    header,
                    Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    val onSurface = MaterialTheme.colorScheme.onSurface
                    key(maxDay) {
                        Wheel(maxDay, shownDay - 1, { "%02d".format(it + 1) }, loop = true, onSurface, Modifier.weight(1f)) { d = it + 1 }
                    }
                    Wheel(12, m - 1, { months[it] }, loop = true, MaterialTheme.colorScheme.primary, Modifier.weight(1.2f)) { m = it + 1 }
                    Wheel(years.size, years.indexOf(y), { years[it]?.toString() ?: "—" }, loop = false, onSurface, Modifier.weight(1.2f)) {
                        y = years[it]
                    }
                }
                Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onDismiss, Modifier.weight(1f)) { Text("Cancel") }
                    VerticalDivider(Modifier.height(20.dp))
                    TextButton({ onDone(shownDay, m, y) }, Modifier.weight(1f)) { Text("Done") }
                }
            }
        }
    }
}

private const val VISIBLE = 5
private const val LOOPS = 1000

/** A snapping wheel of [count] items; the centre one is selected. Looping wheels wrap around. */
@Composable
private fun Wheel(
    count: Int,
    selected: Int,
    text: (Int) -> String,
    loop: Boolean,
    color: Color,
    modifier: Modifier,
    onPick: (Int) -> Unit
) {
    val itemHeight = 48.dp
    val total = if (loop) count * LOOPS else count
    val state = rememberLazyListState(if (loop) count * (LOOPS / 2) + selected else selected)
    val centre by remember {
        derivedStateOf {
            val info = state.layoutInfo
            val mid = (info.viewportStartOffset + info.viewportEndOffset) / 2
            info.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2 - mid) }?.index ?: state.firstVisibleItemIndex
        }
    }
    LaunchedEffect(centre) { onPick(centre % count) }
    LazyColumn(
        modifier.height(itemHeight * VISIBLE),
        state = state,
        contentPadding = PaddingValues(vertical = itemHeight * (VISIBLE / 2)),
        flingBehavior = rememberSnapFlingBehavior(state, SnapPosition.Center),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        items(total) { i ->
            val distance = abs(i - centre)
            Box(Modifier.height(itemHeight).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    text(i % count),
                    style = if (distance == 0) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineSmall,
                    fontWeight = if (distance == 0) FontWeight.SemiBold else FontWeight.Normal,
                    color = color.copy(
                        alpha = if (distance == 0) {
                            1f
                        } else if (distance == 1) {
                            0.45f
                        } else {
                            0.2f
                        }
                    )
                )
            }
        }
    }
}
