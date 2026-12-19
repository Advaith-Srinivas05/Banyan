package io.github.advaithsrinivas05.banyan.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.advaithsrinivas05.banyan.ui.settings.AboutPage
import io.github.advaithsrinivas05.banyan.ui.settings.PhoneStatus
import io.github.advaithsrinivas05.banyan.ui.settings.SearchResults
import io.github.advaithsrinivas05.banyan.ui.settings.SettingsPage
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
        assertEquals(emptyList<String>(), titles("ark"))
        assertEquals(emptyList<String>(), titles("  "))
        assertEquals(emptyList<String>(), titles("("))
    }

    @Test
    fun withoutCallReadingItsSettingsAreLeftOut() {
        assertEquals(listOf("Notification style", "Read call log", "Delete what was read", "Permissions"), titles("call"))
        assertEquals(listOf("Notification style", "Permissions"), titles("call", logs = false))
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
        composeRule.setContent { BanyanTheme { Column { AboutPage() } } }
        listOf("Advaith", "ZETETIC LLC All rights reserved", "Apache License").forEach {
            composeRule.onAllNodesWithText(it, substring = true).onFirst().assertExists()
        }
    }

    @Test
    fun phoneRowListsWhatIsOn() {
        fun label(s: PhoneStatus) = sentence(s.reading.map { it.first })
        assertEquals("Contacts, calls and 2 calendars", label(PhoneStatus(contacts = true, calls = true, calendars = 2)))
        assertEquals("1 calendar", label(PhoneStatus(calendars = 1)))
        assertEquals("", label(PhoneStatus()))
    }
}
