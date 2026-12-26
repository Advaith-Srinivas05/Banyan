package io.github.advaithsrinivas05.banyan.ui

import android.app.KeyguardManager
import android.content.Context
import android.view.inspector.WindowInspector
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import io.github.advaithsrinivas05.banyan.ui.lock.AppLock
import io.github.advaithsrinivas05.banyan.ui.lock.LockedApp
import io.github.advaithsrinivas05.banyan.ui.theme.BanyanTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class AppLockTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val activity = Any()

    @Before
    fun unlock() {
        AppLock.returned(activity, 0)
        AppLock.unlocked = true
    }

    @Test
    fun shortTripAwayStaysUnlocked() {
        AppLock.left(activity, 1_000)
        AppLock.returned(activity, 1_000 + AppLock.GRACE_MS - 1)
        assertTrue(AppLock.unlocked)
    }

    @Test
    fun aMinuteAwayLocks() {
        AppLock.left(activity, 1_000)
        AppLock.returned(activity, 1_000 + AppLock.GRACE_MS)
        assertFalse(AppLock.unlocked)
    }

    @Test
    fun comingBackWithoutLeavingStaysUnlocked() {
        // A rotation restarts the activity without onStop recording a departure.
        AppLock.returned(Any(), Long.MAX_VALUE)
        assertTrue(AppLock.unlocked)
    }

    @Test
    fun turningTheScreenAfterANotificationReopenedBanyanStaysUnlocked() {
        val reopened = Any()
        AppLock.returned(reopened, 1_000)
        AppLock.left(activity, 1_100)
        AppLock.returned(Any(), 1_100 + AppLock.GRACE_MS)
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

    @Test
    fun theLockOpensAboveADialogAndLeavesItOpen() {
        composeRule.setContent {
            BanyanTheme { LockedApp(true) { AlertDialog({}, confirmButton = {}, text = { Text("Meera") }) } }
        }
        assertSame(topWindow(), windowOf("Meera"))

        AppLock.unlocked = false
        composeRule.waitForIdle()
        assertSame(topWindow(), windowOf("Banyan is locked"))

        AppLock.unlocked = true
        composeRule.waitForIdle()
        assertSame(topWindow(), windowOf("Meera"))
    }

    @Test
    fun openedLockedTheAppWaitsForTheUnlock() {
        AppLock.unlocked = false
        var started = false
        composeRule.setContent { BanyanTheme { LockedApp(true) { started = true } } }
        composeRule.waitForIdle()
        assertFalse(started)

        AppLock.unlocked = true
        composeRule.waitForIdle()
        assertTrue(started)
    }

    @Test
    fun withoutAScreenLockItSaysToSetOne() {
        AppLock.unlocked = false
        composeRule.setContent { BanyanTheme { LockedApp(true) {} } }
        composeRule.onNodeWithText("Set a screen lock on your phone to open Banyan.").assertIsDisplayed()
        composeRule.onNodeWithText("Open phone settings").assertIsDisplayed()
        composeRule.onNodeWithText("Unlock").assertDoesNotExist()
    }

    @Test
    fun withAScreenLockItOffersToUnlock() {
        val keyguard = ApplicationProvider.getApplicationContext<Context>().getSystemService(KeyguardManager::class.java)
        shadowOf(keyguard).setIsDeviceSecure(true)
        AppLock.unlocked = false
        composeRule.setContent { BanyanTheme { LockedApp(true) {} } }
        composeRule.onNodeWithText("Unlock").assertIsDisplayed()
        composeRule.onNodeWithText("Open phone settings").assertDoesNotExist()
    }

    private fun topWindow() = WindowInspector.getGlobalWindowViews().last()

    private fun windowOf(text: String) = (composeRule.onNodeWithText(text).fetchSemanticsNode().root as ViewRootForTest).view.rootView
}
