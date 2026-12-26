package io.github.advaithsrinivas05.banyan.ui.tutorial

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.advaithsrinivas05.banyan.ui.settings.HelpPicture
import io.github.advaithsrinivas05.banyan.ui.settings.MovingHelpPicture
import io.github.advaithsrinivas05.banyan.ui.settings.helpBoard
import io.github.advaithsrinivas05.banyan.ui.theme.accentButtonColors
import kotlinx.coroutines.launch

/** [tutorial] over its page, unless its name is in [seen]. However it's closed, [onSeen] is told. */
@Composable
internal fun PageTutorial(tutorial: Tutorial?, seen: Set<String>, onSeen: (Tutorial) -> Unit) {
    if (tutorial == null || tutorial.name in seen) return
    key(tutorial) { TutorialSheet(tutorial) { onSeen(tutorial) } }
}

/** A step at a time, by swiping or with Next. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TutorialSheet(tutorial: Tutorial, onDone: () -> Unit) {
    val steps = tutorial.steps
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val pager = rememberPagerState { steps.size }
    val scope = rememberCoroutineScope()
    val close: () -> Unit = { scope.launch { sheet.hide() }.invokeOnCompletion { onDone() } }
    ModalBottomSheet(onDone, sheetState = sheet) {
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 16.dp)) {
            Text(
                tutorial.title,
                Modifier.padding(horizontal = 24.dp).padding(bottom = 16.dp),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold
            )
            // Every step is laid out from the start, so the sheet is as tall as the longest and never jumps.
            HorizontalPager(pager, beyondViewportPageCount = steps.size, verticalAlignment = Alignment.Top) { i ->
                Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
                    Box(Modifier.clip(RoundedCornerShape(18.dp))) { StepPicture(steps[i], moving = pager.settledPage == i) }
                    Text(steps[i].text, Modifier.padding(top = 16.dp), style = MaterialTheme.typography.bodyLarge)
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(top = 20.dp),
                Arrangement.spacedBy(8.dp),
                Alignment.CenterVertically
            ) {
                Box(Modifier.weight(1f)) { if (steps.size > 1) Dots(pager.currentPage, steps.size) }
                if (pager.currentPage < steps.lastIndex) {
                    TextButton(close) { Text("Skip") }
                    Button({ scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } }, colors = accentButtonColors()) {
                        Text("Next")
                    }
                } else {
                    Button(close, colors = accentButtonColors()) { Text("Got it") }
                }
            }
        }
    }
}

/** A step's scene, which only plays while [moving] so it starts from the beginning, or its icon on the same board. */
@Composable
private fun StepPicture(step: TutorialStep, moving: Boolean) {
    step.scene?.let { if (moving) MovingHelpPicture(it) else HelpPicture(it) }
    step.icon?.let {
        Box(Modifier.helpBoard(), contentAlignment = Alignment.Center) {
            Icon(it, null, Modifier.size(72.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
        }
    }
}

@Composable
private fun Dots(at: Int, count: Int) = Row(
    Modifier.semantics { contentDescription = "Step ${at + 1} of $count" },
    Arrangement.spacedBy(6.dp)
) {
    val scheme = MaterialTheme.colorScheme
    repeat(count) { Box(Modifier.size(8.dp).background(if (it == at) scheme.primary else scheme.outlineVariant, CircleShape)) }
}
