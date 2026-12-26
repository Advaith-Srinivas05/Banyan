package io.github.advaithsrinivas05.banyan.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.advaithsrinivas05.banyan.data.system.PhoneCalendar
import io.github.advaithsrinivas05.banyan.ui.phone.SourcesCard
import io.github.advaithsrinivas05.banyan.ui.theme.BanyanTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w384dp-h832dp")
class CalendarsTest {
    @get:Rule
    val composeRule = createComposeRule()
    private var chosen by mutableStateOf(setOf("cal:1", "cal:3"))
    private val home = listOf(
        PhoneCalendar(1, "Birthdays", "asha@example.com") to 14,
        PhoneCalendar(2, "Gym", "asha@example.com") to 0,
        PhoneCalendar(3, "Trips", "asha@example.com") to 0
    )
    private val work = PhoneCalendar(4, "Team", "asha@work.example") to 1

    private fun show(calendars: List<Pair<PhoneCalendar, Int>>) = composeRule.setContent {
        BanyanTheme { Column { SourcesCard(calendars, chosen, false) { s, on -> chosen = if (on) chosen + s else chosen - s } } }
    }

    @Test
    fun accountsStartShutAndSayHowManyArePicked() {
        show(home + work)
        composeRule.onNodeWithText("2 of 3 picked").assertExists()
        composeRule.onNodeWithText("Birthdays").assertDoesNotExist()
        composeRule.onNodeWithText("asha@work.example").performClick()
        composeRule.onNodeWithText("Team").performClick().assertIsOn()
        assertEquals(setOf("cal:1", "cal:3", "cal:4"), chosen)
        composeRule.onNodeWithText("1 of 1 picked").assertExists()
    }

    @Test
    fun emptyCalendarsWaitUnlessPicked() {
        show(home)
        composeRule.onNodeWithText("Gym").assertDoesNotExist()
        composeRule.onNodeWithText("Trips").performClick()
        composeRule.onNodeWithText("Trips").assertExists("It stays in reach after unticking")
        composeRule.onNodeWithText("Show 1 with no yearly dates").performClick()
        composeRule.onNodeWithText("Gym").assertExists()
    }

    @Test
    fun contactBirthdaysNeedContactsOn() {
        show(listOf(work.first to 0))
        composeRule.onNodeWithText("Team").assertExists()
        composeRule.onNodeWithText("On this phone").performClick()
        composeRule.onNodeWithText("Contacts' birthdays").assertIsNotEnabled()
    }
}
