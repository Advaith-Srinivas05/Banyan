package io.github.advaithsrinivas05.banyan

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import io.github.advaithsrinivas05.banyan.data.db.DateType
import io.github.advaithsrinivas05.banyan.data.db.ImportantDate
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.ui.home.ComingUp
import io.github.advaithsrinivas05.banyan.ui.home.HomeContent
import io.github.advaithsrinivas05.banyan.ui.home.HomeState
import io.github.advaithsrinivas05.banyan.ui.home.comingUp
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
                    HomeState(listOf(ComingUp(today.plusDays(1), "Meera turns 30", "Birthday", "m")), anyDates = true),
                    {},
                    today
                )
            }
        }
        composeRule.onNodeWithText("Friday, 11 December").assertIsDisplayed()
        composeRule.onNodeWithText("Meera turns 30").assertIsDisplayed()
        composeRule.onNodeWithText("Birthday, tomorrow").assertIsDisplayed()
    }

    @Test
    fun comingUpWrapsTheYearMergesPartnersAndSkipsTheDead() {
        val meera = Person(firstName = "Meera")
        val mohan = Person(firstName = "Mohan")
        val asha = Person(firstName = "Asha")
        val gopal = Person(firstName = "Gopal", isDeceased = true)
        val dates = listOf(
            ImportantDate(personId = meera.id, type = DateType.BIRTHDAY, day = 12, month = 12, year = 1996),
            ImportantDate(personId = mohan.id, type = DateType.ANNIVERSARY, day = 2, month = 1, year = 1992),
            ImportantDate(personId = asha.id, type = DateType.ANNIVERSARY, day = 2, month = 1, year = 1992),
            ImportantDate(personId = gopal.id, type = DateType.BIRTHDAY, day = 13, month = 12, year = 1940),
            ImportantDate(personId = asha.id, type = DateType.BIRTHDAY, day = 10, month = 12, year = 1970)
        )
        val rows = comingUp(listOf(meera, mohan, asha, gopal), dates, today)
        assertEquals(listOf("Meera turns 30", "Mohan and Asha, 35 years"), rows.map { it.title })
        assertEquals(LocalDate.of(2027, 1, 2), rows[1].date)
    }
}
