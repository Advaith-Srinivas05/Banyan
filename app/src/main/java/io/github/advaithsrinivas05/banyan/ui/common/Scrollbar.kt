package io.github.advaithsrinivas05.banyan.ui.common

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Shows while [state] scrolls and fades out a moment after it stops. */
@Composable
fun scrollbarAlpha(state: LazyListState): State<Float> = animateFloatAsState(
    if (state.isScrollInProgress) 0.6f else 0f,
    if (state.isScrollInProgress) tween(150) else tween(600, delayMillis = 800),
    label = "scrollbar"
)

/** A thin bar on the right edge showing where in [state]'s list the screen is. Rows are assumed to be similar heights. */
fun Modifier.scrollbar(state: LazyListState, alpha: State<Float>, color: Color) = drawWithContent {
    drawContent()
    val a = alpha.value
    val info = state.layoutInfo
    val visible = info.visibleItemsInfo
    val total = info.totalItemsCount
    if (a == 0f || visible.isEmpty() || visible.size >= total) return@drawWithContent
    val first = visible.first()
    val scrolled = first.index - first.offset.toFloat() / first.size.coerceAtLeast(1)
    val height = (size.height * visible.size / total).coerceAtLeast(32.dp.toPx())
    val top = (size.height - height) * (scrolled / (total - visible.size)).coerceIn(0f, 1f)
    val width = 4.dp.toPx()
    drawRoundRect(
        color.copy(alpha = a),
        topLeft = Offset(size.width - width - 3.dp.toPx(), top),
        size = Size(width, height),
        cornerRadius = CornerRadius(width / 2)
    )
}
