package io.github.advaithsrinivas05.banyan.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import io.github.advaithsrinivas05.banyan.data.db.NudgeRule
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.PersonTag
import io.github.advaithsrinivas05.banyan.data.db.Tag
import io.github.advaithsrinivas05.banyan.data.repo.KeepInTouch
import io.github.advaithsrinivas05.banyan.domain.DAY_MS
import io.github.advaithsrinivas05.banyan.domain.Interval
import io.github.advaithsrinivas05.banyan.ui.theme.BanyanTheme
import io.github.advaithsrinivas05.banyan.ui.touch.KeepAction
import io.github.advaithsrinivas05.banyan.ui.touch.KeepGroup
import io.github.advaithsrinivas05.banyan.ui.touch.KeepInTouchContent
import io.github.advaithsrinivas05.banyan.ui.touch.KeepState
import io.github.advaithsrinivas05.banyan.ui.touch.keepGroups
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w384dp-h832dp-xhdpi")
class KeepInTouchScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val now = System.currentTimeMillis()
    private val family = Tag(id = "f", name = "Family", color = 0)
    private val cousins = Tag(id = "c", name = "Cousins", color = 0, parentTagId = "f")
    private val work = Tag(id = "w", name = "Work", color = 0)
    private val monthly = Interval(30, 0, "f")

    /** Rosa is 5 days late, Hana is due in 3 days, Gus is snoozed, Kit is turned off, and Zoe has no reminder. */
    private val keep = KeepInTouch(
        people = listOf("Rosa", "Hana", "Gus", "Kit", "Zoe").associateWith { Person(id = it, firstName = it) },
        tags = listOf(work, cousins, family).associateBy { it.id },
        intervals = listOf("Rosa", "Hana", "Gus").associateWith { monthly },
        fromGroups = listOf("Rosa", "Hana", "Gus", "Kit").associateWith { monthly },
        last = mapOf("Rosa" to now - 35 * DAY_MS, "Hana" to now - 27 * DAY_MS, "Gus" to now - 50 * DAY_MS),
        personRules = mapOf(
            "Gus" to NudgeRule(personId = "Gus", intervalDays = null, snoozedUntil = now + DAY_MS),
            "Kit" to NudgeRule(personId = "Kit", intervalDays = null, enabled = false)
        ),
        tagRules = mapOf("f" to NudgeRule(tagId = "f", intervalDays = 30))
    )
    private val links = listOf("Rosa" to "f", "Rosa" to "c", "Hana" to "c", "gone" to "f").map { (p, t) -> PersonTag(p, t) }
    private val actions = mutableListOf<KeepAction>()
    private var picked by mutableStateOf<Set<String>?>(null)

    private fun show(k: KeepInTouch = keep) = composeRule.setContent {
        BanyanTheme {
            KeepInTouchContent(KeepState(k, keepGroups(k, links), now), {}, picked, { picked = it }, { "123" }) { actions += it }
        }
    }

    @Test
    fun groupsCountSubGroupsAndASubGroupShowsOnceItHasItsOwnSetting() {
        // Rosa is in both Family and Cousins but counts once; "gone" is nobody.
        assertEquals(listOf(KeepGroup(family, 2, 30), KeepGroup(work, 0, null)), keepGroups(keep, links))
        val own = keep.copy(tagRules = keep.tagRules + ("c" to NudgeRule(tagId = "c", intervalDays = 7)))
        assertEquals(KeepGroup(cousins, 2, 7, "Family"), keepGroups(own, links)[1])
    }

    @Test
    fun catchUpShowsWhoIsDueNextAndSnoozed() {
        show()
        composeRule.onNodeWithText("Talked 5 weeks ago").assertIsDisplayed()
        composeRule.onNodeWithText("5 days late").assertIsDisplayed()
        composeRule.onNodeWithText("Next up").assertIsDisplayed()
        composeRule.onNodeWithText("every month", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Snoozed").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Call Rosa").performClick()
        composeRule.onNodeWithContentDescription("Log a catch-up with Rosa").performClick()
        composeRule.onNodeWithText("Turn on").performClick()
        assertEquals(listOf(KeepAction.Call("123"), KeepAction.Log(listOf("Rosa")), KeepAction.EndSnooze("Gus")), actions)
    }

    @Test
    fun aTapOpensARowAndALongPressPicksInstead() {
        show()
        composeRule.onNodeWithText("Rosa").performClick()
        composeRule.onNodeWithText("Message").assertIsDisplayed()
        composeRule.onNodeWithText("Snooze").performClick()
        // Only one row is open at a time.
        composeRule.onNodeWithText("Hana").performClick()
        composeRule.onNodeWithText("Message").assertDoesNotExist()
        composeRule.onNodeWithText("Profile").performClick()
        assertEquals(listOf(KeepAction.Snooze(setOf("Rosa")), KeepAction.Open("Hana")), actions)
        composeRule.onNodeWithText("Rosa").performTouchInput { longClick() }
        composeRule.onNodeWithText("Hana").performClick()
        assertEquals(setOf("Rosa", "Hana"), picked)
        composeRule.onNodeWithText("2 selected").assertIsDisplayed()
        composeRule.onNodeWithText("Profile").assertDoesNotExist()
    }

    @Test
    fun remindersSwitchGroupsAndPeople() {
        show()
        composeRule.onNodeWithText("Reminders").performClick()
        composeRule.onNodeWithText("1 of 2 on").assertIsDisplayed()
        composeRule.onNodeWithText("Off, in Family").assertIsDisplayed()
        composeRule.onNodeWithText("Zoe").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Reminders for Family").assertIsOn().performClick()
        composeRule.onNodeWithContentDescription("Reminders for Work").assertIsOff().performClick()
        composeRule.onNodeWithContentDescription("Reminders for Rosa").assertIsOn().performClick()
        composeRule.onNodeWithContentDescription("Reminders for Kit").assertIsOff().performClick()
        assertEquals(
            listOf(
                KeepAction.StopGroup(KeepGroup(family, 2, 30)),
                KeepAction.GroupOften(KeepGroup(work, 0, null)),
                KeepAction.Stop(setOf("Rosa")),
                KeepAction.Resume("Kit")
            ),
            actions
        )
    }

    @Test
    fun searchFindsPeopleWithoutAReminder() {
        show()
        composeRule.onNodeWithText("Reminders").performClick()
        composeRule.onNodeWithText("Search people and groups").performTextInput("zo")
        composeRule.onNodeWithText("Zoe").assertIsDisplayed()
        composeRule.onNodeWithText("Rosa").assertDoesNotExist()
        composeRule.onNodeWithText("Groups").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Reminders for Zoe").assertIsOff()
    }

    @Test
    fun opensOnRemindersUntilSomethingIsOn() {
        val off = keep.copy(intervals = emptyMap(), fromGroups = emptyMap(), personRules = emptyMap(), tagRules = emptyMap())
        show(off)
        composeRule.onNodeWithText("Switch on a group to start").assertIsDisplayed()
        composeRule.onNodeWithText("None on").assertIsDisplayed()
        composeRule.onNodeWithText("Catch up").performClick()
        composeRule.onNodeWithText("No reminders yet").assertIsDisplayed()
    }

    @Test
    fun saysWhoIsNextWhenNobodyIsDue() {
        show(keep.copy(last = keep.last + ("Rosa" to now)))
        composeRule.onNodeWithText("All caught up").assertIsDisplayed()
        composeRule.onNodeWithText("Hana is next", substring = true).assertIsDisplayed()
    }
}
