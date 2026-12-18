package io.github.advaithsrinivas05.banyan

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import io.github.advaithsrinivas05.banyan.data.db.ImportantDate
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.domain.DateType
import io.github.advaithsrinivas05.banyan.domain.Upcoming
import io.github.advaithsrinivas05.banyan.domain.YearlyDate
import io.github.advaithsrinivas05.banyan.domain.upcoming
import io.github.advaithsrinivas05.banyan.ui.common.yearlyDates
import io.github.advaithsrinivas05.banyan.ui.home.HomeContent
import io.github.advaithsrinivas05.banyan.ui.home.HomeState
import io.github.advaithsrinivas05.banyan.ui.home.UpcomingAction
import io.github.advaithsrinivas05.banyan.ui.home.UpcomingContent
import io.github.advaithsrinivas05.banyan.ui.home.UpcomingState
import io.github.advaithsrinivas05.banyan.ui.home.comingUp
import io.github.advaithsrinivas05.banyan.ui.home.greeting
import io.github.advaithsrinivas05.banyan.ui.theme.BanyanTheme
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HomeScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val today = LocalDate.of(2026, 12, 11)

    @Test
    fun showsTodayAndWhatIsComingUp() {
        composeRule.setContent {
            BanyanTheme {
                HomeContent(
                    HomeState(
                        listOf(
                            Upcoming(
                                "1",
                                today.plusDays(1),
                                "Meera turns 30",
                                "Birthday",
                                DateType.BIRTHDAY,
                                listOf("m"),
                                false,
                                emptySet()
                            )
                        ),
                        anyDates = true
                    ),
                    {},
                    today
                )
            }
        }
        composeRule.onNodeWithText("Friday, 11 December").assertIsDisplayed()
        composeRule.onNodeWithText("Meera turns 30").assertIsDisplayed()
        composeRule.onNodeWithText("Next up").assertIsDisplayed()
        composeRule.onNodeWithText("Birthday, tomorrow").assertIsDisplayed()
        composeRule.onNodeWithText("Nothing else in the next 30 days.").assertExists()
        composeRule.onNodeWithText("See all").assertIsDisplayed()
    }

    @Test
    fun withNoDatesThePromptTakesADatesPlace() {
        var matched = false
        composeRule.setContent { BanyanTheme { HomeContent(HomeState(), {}, today, toMatch = 2, onMatchDates = { matched = true }) } }
        composeRule.onNodeWithText("Add the dates that matter").assertIsDisplayed()
        composeRule.onNodeWithText("See all").assertDoesNotExist()
        composeRule.onNodeWithText("Add 2 from Contacts").performClick()
        assertEquals(true, matched)
    }

    @Test
    fun greetingFollowsTheHour() {
        assertEquals(listOf("Good morning", "Good afternoon", "Good evening"), listOf(9, 12, 17).map(::greeting))
        assertEquals("Good morning", greeting(11))
        assertEquals("Good afternoon", greeting(16))
    }

    @Test
    fun homeLeavesTheDeadToUpcoming() {
        val meera = Person(firstName = "Meera")
        val gopal = Person(firstName = "Gopal", isDeceased = true)
        val dates = listOf(
            ImportantDate(personId = meera.id, type = DateType.BIRTHDAY, day = 12, month = 12, year = 1996),
            ImportantDate(personId = gopal.id, type = DateType.BIRTHDAY, day = 13, month = 12, year = 1940),
            ImportantDate(personId = "gone", type = DateType.BIRTHDAY, day = 13, month = 12)
        )
        val rows = comingUp(yearlyDates(listOf(meera, gopal), dates, emptySet(), false), today)
        assertEquals(listOf("Meera turns 30"), rows.map { it.title })
    }

    @Test
    fun upcomingChipsFilterAndMarkDatesWithoutReminders() {
        val items = upcoming(
            listOf(
                YearlyDate("1", "m", "Meera", false, DateType.BIRTHDAY, null, 13, 12, 1996, setOf(0)),
                YearlyDate("2", "g", "Gopal", true, DateType.BIRTHDAY, null, 20, 12, 1936),
                YearlyDate("3", "d", "Dev", false, DateType.ANNIVERSARY, null, 2, 1, 2023, setOf(0))
            ),
            today,
            366
        )
        composeRule.setContent { BanyanTheme { UpcomingContent(UpcomingState(items, remindersOn = true), {}, {}, today) } }
        composeRule.onNodeWithText("DECEMBER").assertIsDisplayed()
        composeRule.onNodeWithText("JANUARY 2027").assertIsDisplayed()
        composeRule.onNodeWithText("Remembering Gopal").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("No reminder").assertIsDisplayed()
        composeRule.onNodeWithText("Birthdays").performClick()
        composeRule.onNodeWithText("Meera turns 30").assertIsDisplayed()
        composeRule.onNodeWithText("Remembering Gopal").assertDoesNotExist()
        composeRule.onNodeWithText("Dev, 4 years").assertDoesNotExist()
        composeRule.onNodeWithText("Other").performClick()
        composeRule.onNodeWithText("Remembering Gopal").assertIsDisplayed()
    }

    @Test
    fun longPressPicksDatesAndCountsTheirPeople() {
        val items = upcoming(
            listOf(
                YearlyDate("1", "m", "Meera", false, DateType.BIRTHDAY, null, 13, 12, 1996),
                YearlyDate("2", "d", "Dev", false, DateType.ANNIVERSARY, null, 2, 1, 2023),
                YearlyDate("3", "a", "Anu", false, DateType.ANNIVERSARY, null, 2, 1, 2023)
            ),
            today,
            366
        )
        val picked = mutableStateOf<Set<String>?>(null)
        var acted: UpcomingAction? = null
        composeRule.setContent {
            BanyanTheme { UpcomingContent(UpcomingState(items), {}, {}, today, picked.value, { picked.value = it }) { acted = it } }
        }
        composeRule.onNodeWithText("Meera turns 30").performTouchInput { longClick() }
        composeRule.onNodeWithText("Dev and Anu, 4 years").performClick()
        composeRule.onNodeWithText("2 dates · 3 people").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Reminder").performClick()
        assertEquals(UpcomingAction.REMINDER, acted)
        composeRule.onNodeWithText("Cancel").performClick()
        assertEquals(null, picked.value)
    }
}
