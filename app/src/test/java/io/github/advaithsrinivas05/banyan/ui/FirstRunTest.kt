package io.github.advaithsrinivas05.banyan.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.core.app.ApplicationProvider
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.ThemeColors
import io.github.advaithsrinivas05.banyan.data.ThemeMode
import io.github.advaithsrinivas05.banyan.ui.start.StartScreen
import io.github.advaithsrinivas05.banyan.ui.start.ThemeContent
import io.github.advaithsrinivas05.banyan.ui.theme.BanyanTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w384dp-h832dp")
class FirstRunTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private var colors by mutableStateOf(ThemeColors.ESPRESSO)
    private var mode by mutableStateOf(ThemeMode.LIGHT)

    private fun showThemes(inSettings: Boolean = false) = composeRule.setContent {
        BanyanTheme(mode != ThemeMode.LIGHT, colors) { ThemeContent("Asha", mode, colors, { mode = it }, { colors = it }, {}, inSettings) }
    }

    /** Long enough for the app to take on the theme the pager stopped at. */
    private fun rest() {
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(1_000)
        composeRule.waitForIdle()
    }

    @Test
    @Config(qualifiers = "w384dp-h832dp-night")
    fun startsInEspressoLightEvenOnADarkPhone() {
        val settings = AppSettings(context)
        assertEquals(ThemeMode.LIGHT, settings.themeMode.value)
        assertEquals(ThemeColors.ESPRESSO, settings.themeColors.value)
    }

    @Test
    fun theOldAutoSettingBecomesLight() {
        context.getSharedPreferences("settings", Context.MODE_PRIVATE).edit().putString("theme", "SYSTEM").commit()
        assertEquals(ThemeMode.LIGHT, AppSettings(context).themeMode.value)
    }

    @Test
    fun beginLeavesTheStartPage() {
        var begun = false
        composeRule.setContent { BanyanTheme { StartScreen { begun = true } } }
        composeRule.onNodeWithText("Begin").performClick()
        assertTrue(begun)
    }

    @Test
    fun swipingPicksTheNextThemeAndGoesRoundFromTheFirstToTheLast() {
        showThemes()
        composeRule.onNodeWithContentDescription("Theme").performTouchInput { swipeLeft(centerX + 100, centerX - 100) }
        rest()
        assertEquals(ThemeColors.GRAPHITE, colors)
        repeat(2) {
            composeRule.onNodeWithContentDescription("Theme").performTouchInput { swipeRight(centerX - 100, centerX + 100) }
            rest()
        }
        assertEquals(ThemeColors.MATERIAL_YOU, colors)
    }

    @Test
    fun theAppKeepsItsThemeUntilTheSwipeStops() {
        showThemes()
        val picker = composeRule.onNodeWithContentDescription("Theme")
        picker.performTouchInput {
            down(center)
            repeat(4) { moveBy(Offset(-width * 0.15f, 0f)) }
        }
        composeRule.onNodeWithText("Graphite").assertExists()
        composeRule.mainClock.advanceTimeBy(1_000)
        assertEquals(ThemeColors.ESPRESSO, colors)
        picker.performTouchInput { up() }
        rest()
        assertEquals(ThemeColors.GRAPHITE, colors)
    }

    @Test
    fun leavingMidSwipeKeepsTheThemeInTheMiddle() {
        var open by mutableStateOf(true)
        composeRule.setContent { if (open) ThemeContent("Asha", mode, colors, {}, { colors = it }, {}) }
        composeRule.onNodeWithContentDescription("Theme").performTouchInput {
            down(center)
            repeat(4) { moveBy(Offset(-width * 0.15f, 0f)) }
        }
        open = false
        composeRule.waitForIdle()
        assertEquals(ThemeColors.GRAPHITE, colors)
    }

    @Test
    fun continueKeepsTheThemeBeforeTheNextPageShows() {
        var kept: ThemeColors? = null
        composeRule.setContent { ThemeContent("Asha", mode, ThemeColors.ESPRESSO, {}, { colors = it }, { kept = colors }) }
        composeRule.onNodeWithContentDescription("Theme").performTouchInput { swipeLeft(centerX + 100, centerX - 100) }
        composeRule.onNodeWithText("Continue").performClick()
        assertEquals(ThemeColors.GRAPHITE, kept)
    }

    @Test
    fun settingsShowsTheSamePickerWithABackButton() {
        showThemes(inSettings = true)
        composeRule.onNodeWithText("Look").assertExists()
        composeRule.onNodeWithContentDescription("Back").assertExists()
        composeRule.onNodeWithContentDescription("Theme").assertExists()
        composeRule.onNodeWithText("Continue").assertDoesNotExist()
    }

    @Test
    fun screenReadersCanStepThroughThemes() {
        showThemes()
        composeRule.onNodeWithContentDescription("Theme").performSemanticsAction(SemanticsActions.SetProgress) { it(3f) }
        rest()
        assertEquals(ThemeColors.FOREST, colors)
        composeRule.onNodeWithText("Forest").assertExists()
    }

    @Test
    fun lookIsPickedOnTheSamePage() {
        showThemes()
        composeRule.onNodeWithText("Dark").performClick()
        assertEquals(ThemeMode.DARK, mode)
        composeRule.onNodeWithText("Auto").assertDoesNotExist()
    }
}
