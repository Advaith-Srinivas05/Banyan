package io.github.advaithsrinivas05.banyan

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import io.github.advaithsrinivas05.banyan.ui.home.HomeContent
import io.github.advaithsrinivas05.banyan.ui.home.HomeState
import io.github.advaithsrinivas05.banyan.ui.theme.BanyanTheme
import java.time.LocalDateTime
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HomeScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun greetsByFirstNameAndShowsCounts() {
        composeRule.setContent {
            BanyanTheme {
                HomeContent(HomeState("Asha Rao", people = 1, groups = 3), {}, {}, {}, LocalDateTime.of(2026, 12, 5, 19, 0))
            }
        }
        composeRule.onNodeWithText("Good evening, Asha").assertIsDisplayed()
        composeRule.onNodeWithText("1 person").assertIsDisplayed()
        composeRule.onNodeWithText("3 groups").assertIsDisplayed()
    }
}
