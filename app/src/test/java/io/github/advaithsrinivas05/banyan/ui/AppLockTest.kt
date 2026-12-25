package io.github.advaithsrinivas05.banyan.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import io.github.advaithsrinivas05.banyan.ui.lock.AppLock
import io.github.advaithsrinivas05.banyan.ui.lock.LockedApp
import io.github.advaithsrinivas05.banyan.ui.theme.BanyanTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppLockTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun unlock() {
        AppLock.unlocked = true
        AppLock.leftAt = null
    }

    @Test
    fun shortTripAwayStaysUnlocked() {
        AppLock.leftAt = 1_000
        AppLock.returned(1_000 + AppLock.GRACE_MS - 1)
        assertTrue(AppLock.unlocked)
    }

    @Test
    fun aMinuteAwayLocks() {
        AppLock.leftAt = 1_000
        AppLock.returned(1_000 + AppLock.GRACE_MS)
        assertFalse(AppLock.unlocked)
    }

    @Test
    fun comingBackWithoutLeavingStaysUnlocked() {
        // A rotation restarts the activity without onStop recording a departure.
        AppLock.returned(Long.MAX_VALUE)
        assertTrue(AppLock.unlocked)
    }

    @Test
    fun theLockScreenCoversTheAppOnlyWhileLocked() {
        AppLock.unlocked = false
        val on = mutableStateOf(true)
        composeRule.setContent { BanyanTheme { LockedApp(on.value) { Text("Meera") } } }
        composeRule.onNodeWithText("Banyan is locked").assertIsDisplayed()
        composeRule.onNodeWithText("Meera").assertDoesNotExist()

        AppLock.unlocked = true
        composeRule.onNodeWithText("Banyan is locked").assertDoesNotExist()
        composeRule.onNodeWithText("Meera").assertIsDisplayed()

        AppLock.unlocked = false
        on.value = false
        composeRule.onNodeWithText("Banyan is locked").assertDoesNotExist()
    }
}
