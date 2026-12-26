package io.github.advaithsrinivas05.banyan.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import io.github.advaithsrinivas05.banyan.data.TreeLines
import io.github.advaithsrinivas05.banyan.ui.theme.BanyanTheme
import io.github.advaithsrinivas05.banyan.ui.tree.TreeMenu
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TreeMenuTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var open by mutableStateOf(true)
    private var lines by mutableStateOf(TreeLines.CURVED)

    private fun show(onShowEveryone: (() -> Unit)?) = composeRule.setContent {
        BanyanTheme { TreeMenu(open, { open = false }, 280.dp, lines, { lines = it }, onShowEveryone) }
    }

    @Test
    fun pickingLinesKeepsTheMenuOpen() {
        show(null)
        composeRule.onNodeWithContentDescription("Curved lines").assertIsSelected()
        composeRule.onNodeWithContentDescription("Square lines").performClick()
        assertEquals(TreeLines.SQUARE, lines)
        composeRule.onNodeWithContentDescription("Square lines").assertIsSelected()
        composeRule.onNodeWithText("Show everyone").assertIsNotEnabled()
    }

    @Test
    fun showEveryoneRunsAndClosesTheMenu() {
        var shown = 0
        show { shown++ }
        composeRule.onNodeWithText("Show everyone").performClick()
        assertEquals(1, shown)
        assertFalse(open)
    }
}
