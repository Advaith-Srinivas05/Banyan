package io.github.advaithsrinivas05.banyan.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import io.github.advaithsrinivas05.banyan.data.db.Tag
import io.github.advaithsrinivas05.banyan.ui.common.TabBar
import io.github.advaithsrinivas05.banyan.ui.groups.AddToGroupSheet
import io.github.advaithsrinivas05.banyan.ui.people.PeopleActions
import io.github.advaithsrinivas05.banyan.ui.people.PeopleContent
import io.github.advaithsrinivas05.banyan.ui.people.PeopleState
import io.github.advaithsrinivas05.banyan.ui.settings.PickOption
import io.github.advaithsrinivas05.banyan.ui.settings.PickSheet
import io.github.advaithsrinivas05.banyan.ui.theme.BanyanTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SheetsTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun aTapPicksAndCloses() {
        var picked: String? = null
        var closed = false
        composeRule.setContent {
            BanyanTheme {
                val options = listOf(
                    PickOption("light", "Light"),
                    PickOption("dark", "Dark"),
                    PickOption("wa", "WhatsApp", enabled = false)
                )
                PickSheet("Theme", options, "light", { closed = true }) { picked = it }
            }
        }
        composeRule.onNodeWithText("WhatsApp").assertIsNotEnabled()
        composeRule.onNodeWithText("Dark").performClick()
        assertEquals("dark", picked)
        assertTrue(closed)
    }

    @Test
    fun aNewGroupIsMadeAndTicked() {
        val made = mutableListOf<Tag>()
        var done: Set<String>? = null
        composeRule.setContent {
            BanyanTheme { AddToGroupSheet(3, listOf(Tag(name = "College", color = 0)), { made += it }, {}) { done = it } }
        }
        composeRule.onNodeWithText("Add 3 people to").assertExists()
        composeRule.onNodeWithText("New group").performClick()
        composeRule.onNodeWithText("Name").performTextInput("Goa trip")
        composeRule.onNodeWithText("Create").performClick()
        composeRule.onNodeWithText("Add").performClick()
        assertEquals("Goa trip", made.single().name)
        assertEquals(setOf(made.single().id), done)
    }

    @Test
    fun theFilterIconCountsFilters() {
        val actions = PeopleActions({}, {}, {}, {}, {}, {})
        composeRule.setContent {
            BanyanTheme { PeopleContent(PeopleState(tagFilter = "t", showPhone = false, loaded = true), actions) }
        }
        composeRule.onNodeWithContentDescription("Filter, 2 on").assertExists()
    }

    @Test
    fun everyTabGetsAnEqualShareOfTheTabBar() {
        val tabs = listOf("Home", "Tree", "Groups", "People", "Settings")
        var opened: Int? = null
        composeRule.setContent {
            BanyanTheme {
                val icon = rememberVectorPainter(Icons.Default.Home)
                TabBar(tabs.map { it to icon }, selected = 3, position = { 3f }, onSelect = { opened = it })
            }
        }
        val widths = tabs.map { composeRule.onNodeWithContentDescription(it).fetchSemanticsNode().size.width }
        assertTrue(widths.toString(), widths.min() > 0 && widths.max() - widths.min() <= 1)
        composeRule.onNodeWithContentDescription("People").assertIsSelected()
        composeRule.onNodeWithContentDescription("Groups").performClick()
        assertEquals(2, opened)
    }
}
