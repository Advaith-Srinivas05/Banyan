package io.github.advaithsrinivas05.banyan.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.advaithsrinivas05.banyan.data.DriveOften
import io.github.advaithsrinivas05.banyan.data.DriveSettings
import io.github.advaithsrinivas05.banyan.data.DriveTrouble
import io.github.advaithsrinivas05.banyan.data.backup.DriveFile
import io.github.advaithsrinivas05.banyan.ui.settings.DriveFiles
import io.github.advaithsrinivas05.banyan.ui.settings.DriveGroup
import io.github.advaithsrinivas05.banyan.ui.theme.BanyanTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w384dp-h832dp")
class DriveBackupTest {
    @get:Rule
    val composeRule = createComposeRule()
    private var drive by mutableStateOf(DriveSettings())

    private fun show(onSwitch: (Boolean) -> Unit = {}) = composeRule.setContent {
        BanyanTheme { Column { DriveGroup(drive, onSwitch, {}, { drive = it(drive) }, {}) } }
    }

    @Test
    fun theRestShowsOnlyOnceItIsOn() {
        var turnedOn = false
        show { turnedOn = it }
        composeRule.onNodeWithText("Back up now").assertDoesNotExist()
        composeRule.onNodeWithText("Restore from Google Drive").assertExists()
        composeRule.onNodeWithText("Back up to Google Drive").performClick()
        assertEquals(true, turnedOn)
        drive = DriveSettings("asha@example.com")
        composeRule.onNodeWithText("asha@example.com").assertExists()
        composeRule.onNodeWithText("Nothing backed up yet").assertExists()
    }

    @Test
    fun howOftenIsPickedFromAList() {
        drive = DriveSettings("asha@example.com")
        show()
        composeRule.onNodeWithText("How often").performClick()
        composeRule.onNodeWithText("Monthly").performClick()
        assertEquals(DriveOften.MONTHLY, drive.often)
        drive = drive.copy(often = DriveOften.NEVER)
        composeRule.onNodeWithText("Use mobile data").assertDoesNotExist()
    }

    @Test
    fun problemsAreShownWhereTheyAreFixed() {
        drive = DriveSettings("asha@example.com", trouble = DriveTrouble.SIGN_IN)
        show()
        composeRule.onNodeWithText("Sign in to Google again").assertExists()
        drive = drive.copy(trouble = DriveTrouble.FULL)
        composeRule.onNodeWithText("Google storage is full").assertExists()
    }

    @Test
    fun aBackupSaysIfItNeedsAPassword() {
        val file = DriveFile("1", 0, 4_200_000, locked = true, phone = null)
        var picked: DriveFile? = null
        composeRule.setContent { BanyanTheme { Column { DriveFiles("asha@example.com", listOf(file)) { picked = it } } } }
        composeRule.onNodeWithText("needs a password", substring = true).performClick()
        assertEquals(file, picked)
    }
}
