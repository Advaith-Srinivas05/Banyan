package io.github.advaithsrinivas05.banyan.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import io.github.advaithsrinivas05.banyan.data.db.Interaction
import io.github.advaithsrinivas05.banyan.data.db.InteractionType
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.Tag
import io.github.advaithsrinivas05.banyan.domain.DateType
import io.github.advaithsrinivas05.banyan.domain.YearlyDate
import io.github.advaithsrinivas05.banyan.domain.upcoming
import io.github.advaithsrinivas05.banyan.ui.common.TabBar
import io.github.advaithsrinivas05.banyan.ui.groups.AddToGroupSheet
import io.github.advaithsrinivas05.banyan.ui.groups.togglePicked
import io.github.advaithsrinivas05.banyan.ui.home.UpcomingContent
import io.github.advaithsrinivas05.banyan.ui.home.UpcomingState
import io.github.advaithsrinivas05.banyan.ui.people.Entry
import io.github.advaithsrinivas05.banyan.ui.people.FilterSheet
import io.github.advaithsrinivas05.banyan.ui.people.PeopleActions
import io.github.advaithsrinivas05.banyan.ui.people.PeopleContent
import io.github.advaithsrinivas05.banyan.ui.people.PeopleList
import io.github.advaithsrinivas05.banyan.ui.people.PeoplePick
import io.github.advaithsrinivas05.banyan.ui.people.PeopleState
import io.github.advaithsrinivas05.banyan.ui.people.PersonRow
import io.github.advaithsrinivas05.banyan.ui.people.Section
import io.github.advaithsrinivas05.banyan.ui.settings.PickOption
import io.github.advaithsrinivas05.banyan.ui.settings.PickSheet
import io.github.advaithsrinivas05.banyan.ui.theme.BanyanTheme
import io.github.advaithsrinivas05.banyan.ui.touch.LogDrawer
import io.github.advaithsrinivas05.banyan.ui.touch.title
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class SheetsTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun aTapPicksAndCloses() {
        var picked: String? = null
        var closed = false
        composeRule.setContent {
            BanyanTheme {
                val options = listOf(
                    PickOption("light", "Light"),
                    PickOption("dark", "Dark"),
                    PickOption("wa", "WhatsApp", enabled = false)
                )
                PickSheet("Theme", options, "light", { closed = true }) { picked = it }
            }
        }
        composeRule.onNodeWithText("WhatsApp").assertIsNotEnabled()
        composeRule.onNodeWithText("Dark").performClick()
        assertEquals("dark", picked)
        assertTrue(closed)
    }

    @Test
    fun aNewGroupIsMadeAndTicked() {
        val made = mutableListOf<Tag>()
        var done: Set<String>? = null
        composeRule.setContent {
            BanyanTheme { AddToGroupSheet(3, listOf(Tag(name = "College", color = 0)), { made += it }, {}) { done = it } }
        }
        composeRule.onNodeWithText("Add 3 people to").assertExists()
        composeRule.onNodeWithText("New group").performClick()
        composeRule.onNodeWithText("Name").performTextInput("Goa trip")
        composeRule.onNodeWithText("Create").performClick()
        composeRule.onNodeWithText("Add").performClick()
        assertEquals("Goa trip", made.single().name)
        assertEquals(setOf(made.single().id), done)
    }

    private val people = listOf("Arjun", "Meera", "Priya").associate { it.lowercase() to Person(id = it.lowercase(), firstName = it) }
    private val friday = LocalDate.of(2026, 12, 25)

    @Test
    @Config(qualifiers = "w384dp-h832dp")
    fun aCatchUpIsAMeetUpWithSeveralAndACallWithOne() {
        var saved: Interaction? = null
        var with by mutableStateOf(listOf("arjun", "meera", "priya"))
        composeRule.setContent {
            BanyanTheme { key(with) { LogDrawer(with, people, emptyList(), { what, _ -> saved = what }, {}, friday) } }
        }
        composeRule.onNodeWithText("Arjun and 2 more").assertExists()
        composeRule.onNodeWithText("Log for 3 people").performClick()
        assertEquals(InteractionType.MEET, saved?.type)
        with = listOf("meera")
        composeRule.onNodeWithText("Log for Meera").performClick()
        assertEquals(InteractionType.CALL, saved?.type)
    }

    @Test
    @Config(qualifiers = "w384dp-h832dp")
    fun peopleCanBeTakenOffACatchUpUntilOneIsLeft() {
        var saved = emptyList<String>()
        composeRule.setContent {
            BanyanTheme { LogDrawer(listOf("arjun", "meera", "priya"), people, emptyList(), { _, who -> saved = who }, {}, friday) }
        }
        composeRule.onNodeWithContentDescription("Add people").assertDoesNotExist()
        composeRule.onNodeWithText("Who").performClick()
        composeRule.onNodeWithText("Arjun").performClick()
        composeRule.onNodeWithText("Meera and Priya").assertExists()
        composeRule.onNodeWithText("Priya").performClick()
        composeRule.onNodeWithContentDescription("Remove Meera").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Add people").assertExists()
        composeRule.onNodeWithText("Log for Meera").performClick()
        assertEquals(listOf("meera"), saved)
    }

    @Test
    @Config(qualifiers = "w384dp-h832dp")
    fun otherTakesYourOwnWordsAndDaysRunOldestFirst() {
        var saved: Interaction? = null
        composeRule.setContent {
            BanyanTheme { LogDrawer(listOf("arjun", "meera"), people, emptyList(), { what, _ -> saved = what }, {}, friday) }
        }
        composeRule.onNodeWithText("Arjun and Meera").assertExists()
        composeRule.onNodeWithText("Other").performClick()
        composeRule.onNodeWithText("What was it?").performTextInput("Sent flowers ")
        composeRule.onNodeWithText("When").performClick()
        val days = listOf("Older", "Mon", "Tue", "Wed", "Thu")
        val left = days.map { composeRule.onNodeWithText(it).getBoundsInRoot().left }
        assertEquals(left.sorted(), left)
        composeRule.onNodeWithText("Thu").performClick()
        composeRule.onNodeWithText("Yesterday").assertExists()
        composeRule.onNodeWithText("Log for 2 people").performClick()
        assertEquals("Sent flowers", saved?.way)
        assertEquals("Sent flowers", saved?.title())
        val at = Instant.ofEpochMilli(saved!!.timestamp).atZone(ZoneId.systemDefault())
        assertEquals(friday.minusDays(1).atTime(12, 0), at.toLocalDateTime())
    }

    @Test
    @Config(qualifiers = "w384dp-h832dp")
    fun editingShowsWhatWasLoggedAndCanDeleteIt() {
        val at = friday.minusDays(6).atTime(13, 30).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val one = Interaction(personId = "arjun", type = InteractionType.NOTE, timestamp = at, note = "Old note", sharedId = "s")
        val shared = listOf(one, one.copy(id = "2", personId = "meera"))
        var saved: Interaction? = null
        var deleted = false
        composeRule.setContent {
            BanyanTheme {
                LogDrawer(listOf("arjun", "meera"), people, shared, { what, _ -> saved = what }, { deleted = true }, friday)
            }
        }
        composeRule.onNodeWithText("Changes it for everyone in it").assertExists()
        listOf("19 Dec", "1:30 PM", "Old note").forEach { composeRule.onNodeWithText(it).assertExists() }
        composeRule.onNodeWithText("Call").assertDoesNotExist()
        composeRule.onNodeWithText("Save").performClick()
        assertEquals(one.copy(id = saved!!.id, sharedId = null), saved)
        composeRule.onNodeWithContentDescription("Delete").performClick()
        assertTrue(deleted)
    }

    @Test
    fun pickingSeveralHasOneButtonForThemAll() {
        val rows = people.values.map { Entry.Banyan(PersonRow(it, emptyList())) }
        var state by mutableStateOf(
            PeopleState(list = PeopleList(emptyList(), listOf(Section("A", rows))), loaded = true, selectMode = true)
        )
        var done = false
        val pick = PeoplePick.Many("Who was it?", { "Log for $it" })
        composeRule.setContent {
            BanyanTheme { PeopleContent(state, PeopleActions({}, {}, {}, {}, {}, {}, onGroupPicked = { done = true }), pick) }
        }
        composeRule.onNodeWithText("Who was it?").assertExists()
        composeRule.onNodeWithText("Log for 0").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("Favourite").assertDoesNotExist()
        state = state.copy(selected = setOf("arjun", "meera"))
        composeRule.onNodeWithText("2 selected").assertExists()
        composeRule.onNodeWithText("Log for 2").performClick()
        assertTrue(done)
    }

    @Test
    fun theFilterIconCountsFilters() {
        val actions = PeopleActions({}, {}, {}, {}, {}, {})
        composeRule.setContent {
            BanyanTheme { PeopleContent(PeopleState(groups = setOf("t"), showPhone = false, loaded = true), actions) }
        }
        composeRule.onNodeWithContentDescription("Filter, 2 on").assertExists()
    }

    private val family = Tag("f", "Family", 0xFF7A5C3E.toInt())
    private val cousins = Tag("c", "Cousins", 0xFFA8703A.toInt(), parentTagId = "f")
    private val inLaws = Tag("i", "In-laws", 0xFF5E7A4C.toInt(), parentTagId = "f")
    private val work = Tag("w", "Work", 0xFF7A4E8C.toInt())
    private val tags = listOf(family, cousins, inLaws, work)

    @Test
    fun aPickedGroupTakesItsSubGroupsAndUntickingOneLeavesTheRest() {
        fun after(picked: Set<String>, id: String) = togglePicked(picked, id, tags)
        assertEquals(setOf("f", "w"), after(setOf("w"), "f"))
        assertEquals(setOf("w"), after(setOf("f", "w"), "f"))
        assertEquals(setOf("w", "c"), after(setOf("f", "w"), "i"))
        assertEquals(setOf("f"), after(setOf("c"), "f"))
        assertEquals(emptySet<String>(), after(setOf("c"), "c"))
    }

    @Test
    fun theFilterSheetPicksSeveralGroupsAndKeepsSubGroupsFoldedAway() {
        var picked by mutableStateOf(emptySet<String>())
        var closed = false
        composeRule.setContent {
            BanyanTheme {
                val state = PeopleState(tags = tags, groups = picked, contactsOn = true, sizes = mapOf("f" to 18, "c" to 6, "i" to 1))
                FilterSheet(state, { picked = togglePicked(picked, it, tags) }, { picked = emptySet() }, {}) { closed = true }
            }
        }
        composeRule.onNodeWithText("Clear").assertIsNotEnabled()
        composeRule.onNodeWithText("Cousins").assertDoesNotExist()
        composeRule.onNodeWithText("18 people, 2 sub-groups").performClick()
        composeRule.onNodeWithText("Work").performClick()
        assertEquals(setOf("f", "w"), picked)
        composeRule.onNodeWithText("Phone contacts").assertIsNotEnabled()

        composeRule.onNodeWithContentDescription("Show Family's sub-groups").performClick()
        assertEquals(setOf("f", "w"), picked)
        composeRule.onNodeWithText("In-laws").assertIsOn().performClick()
        composeRule.onNodeWithText("Only Cousins").assertExists()
        composeRule.onNodeWithText("Work").performScrollTo().performClick()
        assertEquals(setOf("c"), picked)
        composeRule.onNodeWithText("Clear").performClick()
        assertEquals(emptySet<String>(), picked)
        composeRule.onNodeWithText("Done").performClick()
        assertTrue(closed)
    }

    @Test
    @Config(qualifiers = "w411dp-h1400dp")
    fun upcomingShowsEveryKindPickedAndAllOfThemWithNonePicked() {
        val day = LocalDate.of(2026, 12, 25)
        fun date(name: String, type: DateType, label: String? = null) = YearlyDate(name, name, name, false, type, label, 28, 12, 1996)
        val dates = listOf(
            date("Kavya", DateType.BIRTHDAY),
            date("Dad", DateType.ANNIVERSARY),
            date("Ravi", DateType.CUSTOM, "House day")
        )
        composeRule.setContent { BanyanTheme { UpcomingContent(UpcomingState(upcoming(dates, day, 366), yearly = dates), {}, {}, day) } }
        val titles = listOf("Kavya turns 30", "Dad, 30 years", "Ravi")
        fun shown() = titles.filter { composeRule.onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty() }
        assertEquals(titles, shown())
        composeRule.onNodeWithContentDescription("Filter").performClick()
        composeRule.onNodeWithText("Birthdays").performClick()
        composeRule.onNodeWithText("Show 1 date").assertExists()
        assertEquals(titles.take(1), shown())
        composeRule.onNodeWithText("Anniversaries").performClick()
        assertEquals(titles.take(2), shown())
        composeRule.onNodeWithText("Clear").performClick()
        assertEquals(titles, shown())
        composeRule.onNodeWithText("Show 3 dates").performClick()
        composeRule.onNodeWithText("Show only").assertDoesNotExist()
    }

    @Test
    fun everyTabGetsAnEqualShareOfTheTabBar() {
        val tabs = listOf("Home", "Tree", "Groups", "People", "Settings")
        var opened: Int? = null
        composeRule.setContent {
            BanyanTheme {
                val icon = rememberVectorPainter(Icons.Default.Home)
                TabBar(tabs.map { it to icon }, selected = 3, position = { 3f }, onSelect = { opened = it })
            }
        }
        val widths = tabs.map { composeRule.onNodeWithContentDescription(it).fetchSemanticsNode().size.width }
        assertTrue(widths.toString(), widths.min() > 0 && widths.max() - widths.min() <= 1)
        composeRule.onNodeWithContentDescription("People").assertIsSelected()
        composeRule.onNodeWithContentDescription("Groups").performClick()
        assertEquals(2, opened)
    }
}
