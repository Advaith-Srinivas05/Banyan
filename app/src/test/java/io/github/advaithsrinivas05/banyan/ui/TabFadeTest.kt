package io.github.advaithsrinivas05.banyan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import io.github.advaithsrinivas05.banyan.ui.nav.PeopleRoute
import io.github.advaithsrinivas05.banyan.ui.nav.SettingsRoute
import io.github.advaithsrinivas05.banyan.ui.nav.tabFade
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

// Real pixels, to read the colour on screen.
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class TabFadeTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun whatTwoTabsShareStaysTheSameColourWhileTheyFade() {
        val stack = mutableStateListOf<NavKey>(PeopleRoute)
        composeRule.setContent {
            Box(Modifier.fillMaxSize().background(Color.White)) {
                NavDisplay(
                    stack,
                    entryProvider = entryProvider {
                        entry<PeopleRoute>(metadata = tabFade) { Box(Modifier.fillMaxSize().background(Color.Black)) }
                        entry<SettingsRoute>(metadata = tabFade) { Box(Modifier.fillMaxSize().background(Color.Black)) }
                    }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.mainClock.autoAdvance = false
        composeRule.runOnUiThread { stack[0] = SettingsRoute }
        repeat(20) { frame ->
            composeRule.mainClock.advanceTimeByFrame()
            assertEquals("frame $frame", Color.Black, composeRule.onRoot().captureToImage().toPixelMap()[5, 5])
        }
    }
}
