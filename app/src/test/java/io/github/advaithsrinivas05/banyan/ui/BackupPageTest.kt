package io.github.advaithsrinivas05.banyan.ui

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import io.github.advaithsrinivas05.banyan.data.backup.FamilyImport
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.Tables
import io.github.advaithsrinivas05.banyan.ui.settings.FamilyDialog
import io.github.advaithsrinivas05.banyan.ui.settings.NewPassword
import io.github.advaithsrinivas05.banyan.ui.settings.OpenPasswordDialog
import io.github.advaithsrinivas05.banyan.ui.settings.RestoreDialog
import io.github.advaithsrinivas05.banyan.ui.start.StartScreen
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
class BackupPageTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun aNewPasswordIsLongEnoughAndTypedTheSameTwice() {
        var set: String? = null
        composeRule.setContent { BanyanTheme { NewPassword(changing = false, {}, { set = it }) } }
        val first = composeRule.onNodeWithText("Password, at least 8 characters")
        val second = composeRule.onNodeWithText("Same password again")
        first.performTextInput("banyan")
        second.performTextInput("banyan")
        composeRule.onNodeWithText("Turn on").assertIsNotEnabled()
        first.performTextInput("tree")
        second.performTextInput("bark")
        composeRule.onNodeWithText("These don't match").assertExists()
        composeRule.onNodeWithText("Turn on").assertIsNotEnabled()
        assertEquals(null, set)
    }

    @Test
    fun matchingPasswordsTurnItOn() {
        var set: String? = null
        composeRule.setContent { BanyanTheme { NewPassword(changing = false, {}, { set = it }) } }
        composeRule.onNodeWithText("Password, at least 8 characters").performTextInput("banyantree")
        composeRule.onNodeWithText("Same password again").performTextInput("banyantree")
        composeRule.onNodeWithText("Turn on").assertIsEnabled().performClick()
        assertEquals("banyantree", set)
    }

    // At the class's size a text field in a dialog never goes idle under Robolectric.
    @Config(qualifiers = "w320dp-h470dp")
    @Test
    fun aWrongPasswordSaysSo() {
        var typed: String? = null
        composeRule.setContent { BanyanTheme { OpenPasswordDialog(wrong = true, {}, { typed = it }) } }
        composeRule.onNodeWithText("That password doesn't open this file.").assertExists()
        composeRule.onNodeWithText("Open").assertIsNotEnabled()
        composeRule.onNodeWithText("Password").performTextInput("tree")
        composeRule.onNodeWithText("Open").performClick()
        assertEquals("tree", typed)
    }

    @Test
    fun restoringSaysWhatItReplaces() {
        var restored = false
        composeRule.setContent { BanyanTheme { RestoreDialog(0, "84 people", 79, {}, { restored = true }) } }
        composeRule.onNodeWithText("It replaces the 79 people in Banyan now. You can undo it for 7 days.").assertExists()
        composeRule.onNodeWithText("Restore").performClick()
        assertTrue(restored)
    }

    @Test
    fun importingAFamilySaysWhoIsAlreadyHere() {
        var added = false
        val found = FamilyImport(Tables(people = listOf(Person("a", "Uma"))), (1..7).map { Person("$it", "Asha", "Rao $it") })
        composeRule.setContent { BanyanTheme { FamilyDialog(found, {}, { added = true }) } }
        composeRule.onNodeWithText("It adds 1 person and 0 family links.").assertExists()
        composeRule.onNodeWithText("Asha Rao 4, Asha Rao 5 and 2 more.", substring = true).assertExists()
        composeRule.onNodeWithText("Add").performClick()
        assertTrue(added)
    }

    @Test
    fun aNewPhoneHasNothingToReplace() {
        composeRule.setContent { BanyanTheme { RestoreDialog(0, "84 people", 0, {}, {}) } }
        composeRule.onNodeWithText("replaces", substring = true).assertDoesNotExist()
    }

    @Test
    fun theStartPageOffersARestore() {
        var restore = false
        composeRule.setContent { BanyanTheme { StartScreen(onRestore = { restore = true }) {} } }
        composeRule.onNodeWithText("Restore a backup").performClick()
        assertTrue(restore)
    }
}
