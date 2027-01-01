package io.github.advaithsrinivas05.banyan.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.ui.nav.GroupsRoute
import io.github.advaithsrinivas05.banyan.ui.nav.HomeRoute
import io.github.advaithsrinivas05.banyan.ui.nav.PeopleRoute
import io.github.advaithsrinivas05.banyan.ui.nav.PersonRoute
import io.github.advaithsrinivas05.banyan.ui.nav.SearchRoute
import io.github.advaithsrinivas05.banyan.ui.nav.SettingsRoute
import io.github.advaithsrinivas05.banyan.ui.nav.TreeRoute
import io.github.advaithsrinivas05.banyan.ui.theme.BanyanTheme
import io.github.advaithsrinivas05.banyan.ui.tutorial.PageTutorial
import io.github.advaithsrinivas05.banyan.ui.tutorial.Tutorial
import io.github.advaithsrinivas05.banyan.ui.tutorial.tutorialFor
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w384dp-h832dp")
class TutorialTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private var page by mutableStateOf<Tutorial?>(Tutorial.TREE)
    private var seen by mutableStateOf(emptySet<String>())

    private fun show() = composeRule.setContent {
        BanyanTheme { PageTutorial(page, seen) { seen = seen + it.name } }
    }

    private fun tap(text: String) {
        composeRule.onNodeWithText(text).performScrollTo().performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun nextGoesThroughTheStepsAndGotItCloses() {
        show()
        composeRule.onNodeWithText("Your tree").assertExists()
        composeRule.onNodeWithContentDescription("Step 1 of 3").assertExists()
        tap("Next")
        composeRule.onNodeWithContentDescription("Step 2 of 3").assertExists()
        tap("Next")
        composeRule.onNodeWithText("Skip").assertDoesNotExist()
        tap("Got it")
        composeRule.onNodeWithText("Your tree").assertDoesNotExist()
        assertEquals(setOf("TREE"), seen)
    }

    @Test
    fun skippingOneLeavesTheOtherPagesTutorials() {
        show()
        tap("Skip")
        assertEquals(setOf("TREE"), seen)
        page = Tutorial.GROUPS
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Groups").assertExists()
        page = Tutorial.TREE
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Your tree").assertDoesNotExist()
    }

    @Test
    fun aSeenTutorialStaysSeenUntilAskedForAgain() {
        AppSettings(context).setTutorialSeen("TREE")
        AppSettings(context).setTutorialSeen("PEOPLE")
        assertEquals(setOf("TREE", "PEOPLE"), AppSettings(context).tutorialsSeen.value)
        AppSettings(context).forgetTutorials()
        assertEquals(emptySet<String>(), AppSettings(context).tutorialsSeen.value)
    }

    @Test
    fun onlyTheTreeGroupsAndPeopleHaveOne() {
        val routes = listOf(HomeRoute, TreeRoute, GroupsRoute, PeopleRoute, SettingsRoute, PersonRoute("a"), SearchRoute)
        assertEquals(Tutorial.entries, routes.mapNotNull(::tutorialFor))
    }
}
