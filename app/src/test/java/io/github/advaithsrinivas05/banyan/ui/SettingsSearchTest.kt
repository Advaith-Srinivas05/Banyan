package io.github.advaithsrinivas05.banyan.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.advaithsrinivas05.banyan.ui.settings.HelpPage
import io.github.advaithsrinivas05.banyan.ui.settings.HelpTopic
import io.github.advaithsrinivas05.banyan.ui.settings.HelpTopicScreen
import io.github.advaithsrinivas05.banyan.ui.settings.Licence
import io.github.advaithsrinivas05.banyan.ui.settings.LicencePart
import io.github.advaithsrinivas05.banyan.ui.settings.LicenceScreen
import io.github.advaithsrinivas05.banyan.ui.settings.PhoneStatus
import io.github.advaithsrinivas05.banyan.ui.settings.SearchResults
import io.github.advaithsrinivas05.banyan.ui.settings.SettingsFrame
import io.github.advaithsrinivas05.banyan.ui.settings.SettingsPage
import io.github.advaithsrinivas05.banyan.ui.settings.licenceParts
import io.github.advaithsrinivas05.banyan.ui.settings.line
import io.github.advaithsrinivas05.banyan.ui.settings.searchSettings
import io.github.advaithsrinivas05.banyan.ui.settings.sentence
import io.github.advaithsrinivas05.banyan.ui.theme.BanyanTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SettingsSearchTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun titles(query: String, logs: Boolean = true) = searchSettings(query, logs).map { it.title }

    @Test
    fun findsSettingsByTheStartOfAnyWord() {
        assertEquals(listOf("App lock"), titles(" FINGER "))
        assertEquals(listOf("Read texts"), titles("read sms"))
        assertEquals(listOf("How to use Banyan"), titles("tutorial"))
        assertEquals(emptyList<String>(), titles("ark"))
        assertEquals(emptyList<String>(), titles("  "))
        assertEquals(emptyList<String>(), titles("("))
    }

    @Test
    fun withoutCallReadingItsSettingsAreLeftOut() {
        assertEquals(listOf("Show as", "Read call log", "Delete what was read", "Permissions"), titles("call"))
        assertEquals(listOf("Show as", "Permissions"), titles("call", logs = false))
    }

    @Test
    fun aResultOpensItsPage() {
        var opened: SettingsPage? = null
        composeRule.setContent { BanyanTheme { Column { SearchResults("amoled", true) { opened = it } } } }
        composeRule.onNodeWithText("Light or dark").performClick()
        assertEquals(SettingsPage.LOOK, opened)
    }

    @Test
    fun theLicencesComeWithTheApp() {
        var licence by mutableStateOf(Licence.MIT)
        composeRule.setContent { BanyanTheme { LicenceScreen(licence) {} } }
        mapOf(
            Licence.MIT to "Advaith",
            Licence.BSD to "ZETETIC LLC All rights reserved",
            Licence.APACHE to "Grant of Patent License."
        ).forEach { (l, text) ->
            licence = l
            composeRule.onAllNodesWithText(text, substring = true).onFirst().assertExists()
        }
    }

    @Test
    fun aLicenceScrollsInsideItsCard() {
        composeRule.setContent { BanyanTheme { LicenceScreen(Licence.APACHE) {} } }
        composeRule.onNodeWithText("END OF TERMS AND CONDITIONS").assertIsNotDisplayed().performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(Licence.APACHE.intro).assertIsDisplayed()
    }

    @Test
    fun aHelpTileOpensItsPictures() {
        var opened by mutableStateOf<HelpTopic?>(null)
        composeRule.setContent {
            BanyanTheme {
                opened?.let { HelpTopicScreen(it) { opened = null } }
                    ?: SettingsFrame("Help", {}) { HelpPage({}) { opened = it } }
            }
        }
        HelpTopic.entries.forEach { t ->
            composeRule.onNodeWithText(t.title).performScrollTo().performClick()
            t.scenes.forEach { composeRule.onNodeWithText(it.caption).performScrollTo().assertIsDisplayed() }
            composeRule.onNodeWithContentDescription("Back").performClick()
        }
    }

    @Test
    fun aLicenceSplitsIntoHeadingsSectionsAndBullets() {
        val text = """
                                 Apache License
                           Version 2.0

   TERMS AND CONDITIONS

   2. Grant of Copyright License. Subject to the terms
      of this License.

Conditions are met:
    * Redistributions must keep
      the notice.
    * Binary forms too.
"""
        assertEquals(
            listOf(
                LicencePart.Heading("Apache License\nVersion 2.0", centred = true),
                LicencePart.Heading("TERMS AND CONDITIONS"),
                LicencePart.Section("2. Grant of Copyright License.", "Subject to the terms of this License."),
                LicencePart.Paragraph("Conditions are met:"),
                LicencePart.Bullet("Redistributions must keep the notice."),
                LicencePart.Bullet("Binary forms too.")
            ),
            licenceParts(text)
        )
    }

    @Test
    fun phoneRowListsWhatIsOn() {
        fun label(s: PhoneStatus) = sentence(s.reading.map { it.first })
        assertEquals("Contacts, calls and 2 calendars", label(PhoneStatus(contacts = true, calls = true, calendars = 2)))
        assertEquals("1 calendar", label(PhoneStatus(calendars = 1)))
        assertEquals("", label(PhoneStatus()))
    }

    @Test
    fun phoneRowSaysOneThing() {
        val all = PhoneStatus(contacts = true, calls = true, texts = true, calendars = 3, toMatch = 2, adding = true)
        assertEquals("Calendars not allowed", all.line(listOf("calendars"), "Family"))
        assertEquals("2 dates to match", all.line(emptyList(), "Family"))
        assertEquals("2 permissions missing", all.line(listOf("contacts", "calls"), "Family"))
        assertEquals("Adding to Family", all.copy(toMatch = 0).line(emptyList(), "Family"))
        assertEquals("Reading 3 calendars", all.copy(toMatch = 0, adding = false).line(emptyList(), null))
        assertEquals("Contacts on", PhoneStatus(contacts = true, calls = true).line(emptyList(), null))
        assertEquals("Calls and texts on", PhoneStatus(calls = true, texts = true).line(emptyList(), null))
        assertEquals("Off", PhoneStatus().line(emptyList(), null))
    }
}
