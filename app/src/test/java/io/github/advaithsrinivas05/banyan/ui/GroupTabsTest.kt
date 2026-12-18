package io.github.advaithsrinivas05.banyan.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.advaithsrinivas05.banyan.data.db.Tag
import io.github.advaithsrinivas05.banyan.ui.groups.GroupPage
import io.github.advaithsrinivas05.banyan.ui.groups.SubTabs
import io.github.advaithsrinivas05.banyan.ui.theme.BanyanTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class GroupTabsTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun everyoneSubGroupsAndPlusAllShow() {
        val group = Tag("g", "Psbb", 0xFF3D6A8E.toInt())
        val gng = Tag("s", "Gng", 0xFF7A6E2E.toInt(), parentTagId = "g")
        val page = GroupPage(group, listOf(gng), null, emptyList(), mapOf("s" to 9), emptyMap(), 0)
        var picked: String? = null
        var added = false
        composeRule.setContent { BanyanTheme { SubTabs(page, { picked = it }) { added = true } } }

        composeRule.onNodeWithText("Everyone").assertIsDisplayed()
        composeRule.onNodeWithText("Gng").assertIsDisplayed().performClick()
        composeRule.onNodeWithContentDescription("New sub-group").assertIsDisplayed().performClick()
        assertEquals("s", picked)
        assertEquals(true, added)
    }
}
