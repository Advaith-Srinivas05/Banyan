package io.github.advaithsrinivas05.banyan.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.advaithsrinivas05.banyan.data.CalendarSending
import io.github.advaithsrinivas05.banyan.data.system.PhoneCalendar
import io.github.advaithsrinivas05.banyan.domain.SendKind
import io.github.advaithsrinivas05.banyan.ui.edit.CalendarChip
import io.github.advaithsrinivas05.banyan.ui.phone.AddDates
import io.github.advaithsrinivas05.banyan.ui.phone.CalendarSheet
import io.github.advaithsrinivas05.banyan.ui.theme.BanyanTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w384dp-h832dp")
class AddDatesTest {
    @get:Rule
    val composeRule = createComposeRule()
    private val calendars = listOf(
        PhoneCalendar(1, "Family", "asha@example.com"),
        PhoneCalendar(2, "Holidays", "asha@example.com", canAdd = false),
        PhoneCalendar(3, "Team", "asha@work.example")
    )
    private var sending by mutableStateOf(CalendarSending())

    private fun show(allowed: Boolean = true, onTurnOn: () -> Unit = {}) = composeRule.setContent {
        BanyanTheme {
            Column { AddDates(sending, calendars, mapOf(SendKind.BIRTHDAYS to 31), allowed, onTurnOn) { sending = it(sending) } }
        }
    }

    @Test
    fun turningOnAsksWhichCalendar() {
        show { sending = sending.copy(on = true) }
        composeRule.onNodeWithText("What to add").assertDoesNotExist()
        composeRule.onNodeWithText("Add Banyan's dates").performClick()
        composeRule.onNodeWithText("Pick a calendar below").assertExists()
        composeRule.onNodeWithText("asha@example.com").performClick()
        composeRule.onNodeWithText("Holidays").assertIsNotEnabled()
        composeRule.onNodeWithText("Family").performClick()
        assertEquals("asha@example.com/Family", sending.calendar)
        composeRule.onNodeWithText("Pick a calendar below").assertDoesNotExist()
    }

    @Test
    fun kindsAreTickedOneByOne() {
        sending = CalendarSending(on = true, calendar = "asha@example.com/Family")
        show()
        composeRule.onNodeWithText("31").assertExists()
        composeRule.onNodeWithText("Birthdays").performClick()
        assertFalse(SendKind.BIRTHDAYS in sending.kinds)
        composeRule.onNodeWithText("Other dates").performClick()
        assertTrue(SendKind.OTHER in sending.kinds)
    }

    @Test
    fun lostAccessIsSaid() {
        sending = CalendarSending(on = true)
        show(allowed = false)
        composeRule.onNodeWithText("Not allowed. Turn it on again to fix it.").assertExists()
    }

    @Test
    fun theDrawerStartsOnTheDatesCalendar() {
        var picked: String? = "unset"
        var open by mutableStateOf(true)
        composeRule.setContent {
            BanyanTheme {
                if (open) {
                    CalendarSheet("birthday", calendars, "asha@work.example/Team", "asha@example.com/Family", { open = false }) {
                        picked =
                            it
                    }
                }
            }
        }
        composeRule.onNodeWithText("Calendar for this birthday").assertExists()
        composeRule.onNode(hasText("Team") and isSelectable()).assertIsSelected()
        composeRule.onNodeWithText("Don't add it").performClick()
        assertNull(picked)
        composeRule.onNodeWithText("Don't add it").assertDoesNotExist()
    }

    @Test
    fun theChipNamesTheCalendarOrOffersOne() {
        var chip by mutableStateOf<PhoneCalendar?>(calendars[0])
        composeRule.setContent { BanyanTheme { CalendarChip(chip) {} } }
        composeRule.onNodeWithContentDescription("In the Family calendar").assertExists()
        chip = null
        composeRule.onNodeWithContentDescription("Add to a calendar").assertExists()
    }
}
