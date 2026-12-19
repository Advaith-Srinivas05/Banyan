package io.github.advaithsrinivas05.banyan

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivityTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun launchesToHomeScreen() {
        // Home, or a first-run page. Nothing is drawn until the database has opened, which takes a while on an emulator.
        val named = composeRule.onAllNodesWithText("Banyan", substring = true)
        composeRule.waitUntil(30_000) { named.fetchSemanticsNodes(atLeastOneRootRequired = false).isNotEmpty() }
        // The start page also has the name inside its pictures of the app.
        named.onLast().assertIsDisplayed()
    }
}
