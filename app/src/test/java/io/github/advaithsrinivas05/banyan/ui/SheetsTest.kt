package io.github.advaithsrinivas05.banyan.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import io.github.advaithsrinivas05.banyan.data.db.Tag
import io.github.advaithsrinivas05.banyan.domain.DateType
import io.github.advaithsrinivas05.banyan.domain.Upcoming
import io.github.advaithsrinivas05.banyan.ui.common.TabBar
import io.github.advaithsrinivas05.banyan.ui.groups.AddToGroupSheet
import io.github.advaithsrinivas05.banyan.ui.groups.togglePicked
import io.github.advaithsrinivas05.banyan.ui.home.UpcomingContent
import io.github.advaithsrinivas05.banyan.ui.home.UpcomingState
import io.github.advaithsrinivas05.banyan.ui.people.FilterSheet
import io.github.advaithsrinivas05.banyan.ui.people.PeopleActions
import io.github.advaithsrinivas05.banyan.ui.people.PeopleContent
import io.github.advaithsrinivas05.banyan.ui.people.PeopleState
import io.github.advaithsrinivas05.banyan.ui.settings.PickOption
import io.github.advaithsrinivas05.banyan.ui.settings.PickSheet
import io.github.advaithsrinivas05.banyan.ui.theme.BanyanTheme
import java.time.LocalDate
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
            BanyanTheme { PeopleContent(PeopleState(groups = setOf("t"), showPhone = false, loaded = true), actions) }
        }
        composeRule.onNodeWithContentDescription("Filter, 2 on").assertExists()
    }

    private val family = Tag("f", "Family", 0xFF7A5C3E.toInt())
    private val cousins = Tag("c", "Cousins", 0xFFA8703A.toInt(), parentTagId = "f")
    private val inLaws = Tag("i", "In-laws", 0xFF5E7A4C.toInt(), parentTagId = "f")
    private val work = Tag("w", "Work", 0xFF7A4E8C.toInt())
    private val tags = listOf(family, cousins, inLaws, work)

    @Test
    fun aPickedGroupTakesItsSubGroupsAndUntickingOneLeavesTheRest() {
        fun after(picked: Set<String>, id: String) = togglePicked(picked, id, tags)
        assertEquals(setOf("f", "w"), after(setOf("w"), "f"))
        assertEquals(setOf("w"), after(setOf("f", "w"), "f"))
        assertEquals(setOf("w", "c"), after(setOf("f", "w"), "i"))
        assertEquals(setOf("f"), after(setOf("c"), "f"))
        assertEquals(emptySet<String>(), after(setOf("c"), "c"))
    }

    @Test
    fun theFilterSheetPicksSeveralGroupsAndKeepsSubGroupsFoldedAway() {
        var picked by mutableStateOf(emptySet<String>())
        var closed = false
        composeRule.setContent {
            BanyanTheme {
                val state = PeopleState(tags = tags, groups = picked, contactsOn = true, sizes = mapOf("f" to 18, "c" to 6, "i" to 1))
                FilterSheet(state, { picked = togglePicked(picked, it, tags) }, { picked = emptySet() }, {}) { closed = true }
            }
        }
        composeRule.onNodeWithText("Clear").assertIsNotEnabled()
        composeRule.onNodeWithText("Cousins").assertDoesNotExist()
        composeRule.onNodeWithText("18 people, 2 sub-groups").performClick()
        composeRule.onNodeWithText("Work").performClick()
        assertEquals(setOf("f", "w"), picked)
        composeRule.onNodeWithText("Phone contacts").assertIsNotEnabled()

        composeRule.onNodeWithContentDescription("Show Family's sub-groups").performClick()
        assertEquals(setOf("f", "w"), picked)
        composeRule.onNodeWithText("In-laws").assertIsOn().performClick()
        composeRule.onNodeWithText("Only Cousins").assertExists()
        composeRule.onNodeWithText("Work").performScrollTo().performClick()
        assertEquals(setOf("c"), picked)
        composeRule.onNodeWithText("Clear").performClick()
        assertEquals(emptySet<String>(), picked)
        composeRule.onNodeWithText("Done").performClick()
        assertTrue(closed)
    }

    @Test
    fun upcomingShowsEveryKindPickedAndAllOfThemWithNonePicked() {
        val day = LocalDate.of(2026, 12, 25)
        fun date(title: String, type: DateType) = Upcoming(title, day, title, "", type, listOf(title), false, emptySet())
        val items = listOf(
            date("Kavya turns 30", DateType.BIRTHDAY),
            date("Dad and Mum", DateType.ANNIVERSARY),
            date("House day", DateType.CUSTOM)
        )
        composeRule.setContent { BanyanTheme { UpcomingContent(UpcomingState(items), {}, {}, day) } }
        fun shown() = items.map { it.title }.filter { composeRule.onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty() }
        assertEquals(3, shown().size)
        composeRule.onNodeWithText("Birthdays").performClick()
        assertEquals(listOf("Kavya turns 30"), shown())
        composeRule.onNodeWithText("Anniversaries").performClick()
        assertEquals(listOf("Kavya turns 30", "Dad and Mum"), shown())
        composeRule.onNodeWithText("Birthdays").performClick()
        composeRule.onNodeWithText("Anniversaries").performClick()
        assertEquals(3, shown().size)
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
