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
import io.github.advaithsrinivas05.banyan.data.NotifyKind
import io.github.advaithsrinivas05.banyan.ui.nav.AddDatesRoute
import io.github.advaithsrinivas05.banyan.ui.nav.AddMembersRoute
import io.github.advaithsrinivas05.banyan.ui.nav.CalendarsRoute
import io.github.advaithsrinivas05.banyan.ui.nav.DatesToMatchRoute
import io.github.advaithsrinivas05.banyan.ui.nav.EditPersonRoute
import io.github.advaithsrinivas05.banyan.ui.nav.GroupRoute
import io.github.advaithsrinivas05.banyan.ui.nav.GroupsRoute
import io.github.advaithsrinivas05.banyan.ui.nav.HomeRoute
import io.github.advaithsrinivas05.banyan.ui.nav.KeepInTouchRoute
import io.github.advaithsrinivas05.banyan.ui.nav.NotifyKindRoute
import io.github.advaithsrinivas05.banyan.ui.nav.PeopleRoute
import io.github.advaithsrinivas05.banyan.ui.nav.PersonRoute
import io.github.advaithsrinivas05.banyan.ui.nav.SearchRoute
import io.github.advaithsrinivas05.banyan.ui.nav.SettingsPageRoute
import io.github.advaithsrinivas05.banyan.ui.nav.SettingsRoute
import io.github.advaithsrinivas05.banyan.ui.nav.TreeRoute
import io.github.advaithsrinivas05.banyan.ui.nav.UpcomingRoute
import io.github.advaithsrinivas05.banyan.ui.settings.SettingsPage
import io.github.advaithsrinivas05.banyan.ui.theme.BanyanTheme
import io.github.advaithsrinivas05.banyan.ui.tutorial.PageTutorial
import io.github.advaithsrinivas05.banyan.ui.tutorial.Tutorial
import io.github.advaithsrinivas05.banyan.ui.tutorial.tutorialFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
        page = Tutorial.LOOK
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Got it").assertExists()
        page = Tutorial.TREE
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Your tree").assertDoesNotExist()
    }

    @Test
    fun aSeenTutorialStaysSeenUntilAskedForAgain() {
        AppSettings(context).setTutorialSeen("TREE")
        AppSettings(context).setTutorialSeen("HOME")
        assertEquals(setOf("TREE", "HOME"), AppSettings(context).tutorialsSeen.value)
        AppSettings(context).forgetTutorials()
        assertEquals(emptySet<String>(), AppSettings(context).tutorialsSeen.value)
    }

    @Test
    fun everyTutorialHasItsPage() {
        val routes = listOf(
            HomeRoute, TreeRoute, GroupsRoute, PeopleRoute, SettingsRoute, UpcomingRoute(), KeepInTouchRoute, PersonRoute("a"),
            EditPersonRoute(), GroupRoute("a"), NotifyKindRoute(NotifyKind.BIRTHDAYS), CalendarsRoute, AddDatesRoute, DatesToMatchRoute
        ) + SettingsPage.entries.map { SettingsPageRoute(it) }
        assertEquals(Tutorial.entries.sorted(), routes.mapNotNull(::tutorialFor).sorted())
    }

    @Test
    fun pickersAndTheLogSheetAreLeftAlone() {
        assertNull(tutorialFor(SearchRoute))
        assertNull(tutorialFor(AddMembersRoute("a")))
        assertNull(tutorialFor(PersonRoute("a", activity = true, log = true)))
    }
}
