package io.github.advaithsrinivas05.banyan.ui

import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import io.github.advaithsrinivas05.banyan.data.db.OrgUnit
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.Tag
import io.github.advaithsrinivas05.banyan.ui.groups.GroupHit
import io.github.advaithsrinivas05.banyan.ui.groups.GroupsHeader
import io.github.advaithsrinivas05.banyan.ui.groups.GroupsIndex
import io.github.advaithsrinivas05.banyan.ui.groups.GroupsSearch
import io.github.advaithsrinivas05.banyan.ui.groups.OrgHit
import io.github.advaithsrinivas05.banyan.ui.people.PersonRow
import io.github.advaithsrinivas05.banyan.ui.theme.BanyanTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

// Real text widths, which the pill's size comes from.
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class GroupsHeaderTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val search get() = composeRule.onNodeWithContentDescription("Search groups and people")

    @Test
    fun searchPillShrinksToAFloatingOneOnTheMapAndWorksInBothPlaces() {
        val move = mutableFloatStateOf(0f)
        var searches = 0
        var news = 0
        composeRule.setContent {
            BanyanTheme {
                GroupsHeader({ move.floatValue }, "4 groups, 31 people", { searches++ }, { news++ })
            }
        }

        composeRule.onNodeWithText("Groups").assertIsDisplayed()
        composeRule.onNodeWithText("4 groups, 31 people").assertIsDisplayed()
        search.performClick()
        val wide = search.getBoundsInRoot()
        assertEquals(56f, wide.height.value, 0.5f)

        move.floatValue = 1f
        composeRule.waitForIdle()
        val floating = search.getBoundsInRoot()
        assertEquals(12f, floating.left.value, 0.5f)
        assertEquals(44f, floating.height.value, 0.5f)
        assertTrue("${floating.width}", floating.width > 100.dp && floating.width < wide.width)
        search.performClick()
        composeRule.onNodeWithContentDescription("New group").performClick()
        assertEquals(2 to 1, searches to news)
    }

    @Test
    fun searchFindsGroupsAndPeople() {
        val work = Tag("w", "Work", 0xFF3D6A8E.toInt())
        val college = Tag("c", "College", 0xFF7A6E2E.toInt(), parentTagId = "w")
        val index = GroupsIndex(
            listOf(GroupHit(work, 2, null), GroupHit(college, 1, "Work")),
            listOf(
                PersonRow(Person(id = "1", firstName = "Cora"), listOf(work, college)),
                PersonRow(Person(id = "2", firstName = "Sam"), listOf(work))
            ),
            listOf(OrgHit(OrgUnit("o", "Comms", "Team", 1, "x"), 3, "Acme"))
        )
        val opened = mutableListOf<String>()
        composeRule.setContent { BanyanTheme { GroupsSearch(index, {}, { opened += it }, { opened += it }) { opened += it } } }

        composeRule.onNodeWithText("Sam").assertIsDisplayed()
        composeRule.onNodeWithText("Find in groups").performTextInput("co")
        composeRule.onNodeWithText("Sam").assertDoesNotExist()
        composeRule.onNodeWithText("In Work, 1 person").performClick()
        composeRule.onNodeWithText("Cora").performClick()
        composeRule.onNodeWithText("In Acme, 3 people").performClick()
        assertEquals(listOf("c", "1", "o"), opened)
    }
}
