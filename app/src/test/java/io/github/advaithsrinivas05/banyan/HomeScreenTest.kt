package io.github.advaithsrinivas05.banyan

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.advaithsrinivas05.banyan.data.db.ImportantDate
import io.github.advaithsrinivas05.banyan.data.db.NudgeRule
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.PersonTag
import io.github.advaithsrinivas05.banyan.data.db.Tag
import io.github.advaithsrinivas05.banyan.data.repo.KeepInTouch
import io.github.advaithsrinivas05.banyan.domain.DAY_MS
import io.github.advaithsrinivas05.banyan.domain.DateSuggestion
import io.github.advaithsrinivas05.banyan.domain.DateType
import io.github.advaithsrinivas05.banyan.domain.Due
import io.github.advaithsrinivas05.banyan.domain.Interval
import io.github.advaithsrinivas05.banyan.domain.SuggestionKind
import io.github.advaithsrinivas05.banyan.domain.Upcoming
import io.github.advaithsrinivas05.banyan.domain.YearlyDate
import io.github.advaithsrinivas05.banyan.domain.upcoming
import io.github.advaithsrinivas05.banyan.ui.common.yearlyDates
import io.github.advaithsrinivas05.banyan.ui.home.HomeContent
import io.github.advaithsrinivas05.banyan.ui.home.HomeState
import io.github.advaithsrinivas05.banyan.ui.home.KeepGroup
import io.github.advaithsrinivas05.banyan.ui.home.KeepInTouchSheet
import io.github.advaithsrinivas05.banyan.ui.home.UpcomingAction
import io.github.advaithsrinivas05.banyan.ui.home.UpcomingContent
import io.github.advaithsrinivas05.banyan.ui.home.UpcomingState
import io.github.advaithsrinivas05.banyan.ui.home.comingUp
import io.github.advaithsrinivas05.banyan.ui.home.dueAndNext
import io.github.advaithsrinivas05.banyan.ui.home.greeting
import io.github.advaithsrinivas05.banyan.ui.home.keepGroups
import io.github.advaithsrinivas05.banyan.ui.theme.BanyanTheme
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class HomeScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val today = LocalDate.of(2026, 12, 11)

    @Test
    fun showsTodayAndWhatIsComingUp() {
        composeRule.setContent {
            BanyanTheme {
                HomeContent(
                    HomeState(
                        listOf(
                            Upcoming(
                                "1",
                                today.plusDays(1),
                                "Meera turns 30",
                                "Birthday",
                                DateType.BIRTHDAY,
                                listOf("m"),
                                false,
                                emptySet()
                            )
                        ),
                        anyDates = true
                    ),
                    {},
                    today
                )
            }
        }
        composeRule.onNodeWithText("Friday, 11 December").assertIsDisplayed()
        composeRule.onNodeWithText("Meera turns 30").assertIsDisplayed()
        composeRule.onNodeWithText("Next up").assertIsDisplayed()
        composeRule.onNodeWithText("Birthday, tomorrow").assertIsDisplayed()
        composeRule.onNodeWithText("Nothing else yet.", substring = true).assertExists()
        composeRule.onNodeWithText("Add one").assertExists()
        composeRule.onNodeWithText("Coming up").assertExists()
    }

    @Test
    fun severalDatesTodayShareTheBannerAndOpenTheFirst() {
        val people = listOf("Meera", "Kabir").associate { it.lowercase() to Person(id = it.lowercase(), firstName = it) }
        val dates = people.map { (id, p) -> YearlyDate(id, id, p.firstName!!, false, DateType.BIRTHDAY, null, 11, 12, 1996) }
        var state by mutableStateOf(HomeState(upcoming(dates, today, 366), anyDates = true, people = people))
        var opened: Upcoming? = null
        composeRule.setContent {
            BanyanTheme { HomeContent(state, { opened = it }, today, number = { "123" }) }
        }
        composeRule.onNodeWithText("2 birthdays").assertIsDisplayed()
        composeRule.onNodeWithText("Meera", substring = true).performClick()
        assertEquals("meera", opened?.key)
        composeRule.onNodeWithContentDescription("Call", substring = true).assertDoesNotExist()
        state = state.copy(coming = state.coming.filter { "meera" in it.personIds })
        composeRule.onNodeWithText("Meera turns 30").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Call Meera").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Message Meera").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w384dp-h757dp-xhdpi")
    fun fitsAPhoneWithLargerTextWithoutScrolling() {
        val people = List(6) { "p$it" }.associateWith { Person(id = it, firstName = "Meera") }
        val dates = people.keys.mapIndexed { i, id -> YearlyDate(id, id, "Meera", false, DateType.BIRTHDAY, null, 12 + i, 12, 1996) }
        var state by mutableStateOf(HomeState(firstName = "Arjun"))
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.15f)) {
                BanyanTheme { HomeContent(state, {}, today) }
            }
        }
        val range = SemanticsProperties.VerticalScrollAxisRange
        fun overflow() = composeRule.onNode(SemanticsMatcher.keyIsDefined(range)).fetchSemanticsNode().config[range].maxValue()
        assertEquals(0f, overflow())
        state = state.copy(coming = upcoming(dates, today, 366), anyDates = true, people = people)
        composeRule.onNodeWithText("Next up").assertIsDisplayed()
        assertEquals(0f, overflow())
    }

    @Test
    fun comingUpOpensTheListAndAFaceItsDate() {
        val people = listOf("Meera", "Kabir").associateWith { Person(id = it, firstName = it) }
        val dates = people.keys.mapIndexed { i, id -> YearlyDate("d$id", id, id, false, DateType.BIRTHDAY, null, 12 + i, 12, 1996) }
        val opened = mutableListOf<String>()
        composeRule.setContent {
            BanyanTheme {
                HomeContent(
                    HomeState(upcoming(dates, today, 366), anyDates = true, people = people),
                    { opened += it.key },
                    today,
                    onSeeUpcoming = { opened += "all" }
                )
            }
        }
        composeRule.onNodeWithText("Coming up").performClick()
        composeRule.onNodeWithContentDescription("Kabir turns 30", substring = true).performClick()
        composeRule.onNodeWithText("Next up").performClick()
        assertEquals(listOf("all", "dKabir", "dMeera"), opened)
    }

    @Test
    fun withNoDatesThePromptTakesADatesPlace() {
        var matched = false
        val toMatch = List(2) { DateSuggestion(SuggestionKind.NEW, null, null) }
        composeRule.setContent { BanyanTheme { HomeContent(HomeState(), {}, today, toMatch = toMatch, onMatchDates = { matched = true }) } }
        composeRule.onNodeWithText("Add the dates that matter").assertIsDisplayed()
        composeRule.onNodeWithText("Add 2 from Contacts").performClick()
        assertEquals(true, matched)
    }

    @Test
    fun tilesOfferSetupUntilThereIsSomethingToShow() {
        val opened = mutableListOf<String>()
        var state by mutableStateOf(HomeState())
        var calendars by mutableStateOf(false)
        composeRule.setContent {
            BanyanTheme {
                HomeContent(
                    state,
                    {},
                    today,
                    calendars = calendars,
                    onSeeOverdue = { opened += "overdue" },
                    onMatchDates = { opened += "match" },
                    onCalendars = { opened += "calendars" },
                    onKeepInTouch = { opened += "keep" }
                )
            }
        }
        composeRule.onNodeWithText("Keep in touch").performScrollTo().performClick()
        composeRule.onNodeWithText("Connect a calendar").performScrollTo().performClick()
        val meera = Person(firstName = "Meera")
        val due = Due(meera.id, Interval(3, 0, null), System.currentTimeMillis() - 5 * DAY_MS, 0, false)
        state = HomeState(people = mapOf(meera.id to meera), keepsInTouch = true, due = listOf(due))
        calendars = true
        composeRule.onNodeWithText("Meera, 5 days ago").assertExists()
        composeRule.onNodeWithText("1 due a call").performScrollTo().performClick()
        composeRule.onNodeWithText("All matched").performScrollTo().performClick()
        assertEquals(listOf("keep", "calendars", "overdue", "match"), opened)
        state = state.copy(due = emptyList())
        composeRule.onNodeWithText("All caught up").assertExists()
    }

    @Test
    fun dueLeavesOutSnoozedPeopleAndNamesWhoIsNext() {
        val now = 100 * DAY_MS
        val days = mapOf("late" to 10, "later" to 30, "next" to 102, "far" to 200, "snoozed" to 5)
        val k = KeepInTouch(
            people = days.keys.associateWith { Person(id = it, createdAt = 0) },
            tags = emptyMap(),
            intervals = days.mapValues { Interval(it.value, 0, null) },
            fromGroups = emptyMap(),
            last = emptyMap(),
            personRules = mapOf("snoozed" to NudgeRule(personId = "snoozed", intervalDays = null, snoozedUntil = now + DAY_MS)),
            tagRules = emptyMap()
        )
        val (due, next) = dueAndNext(k, now)
        assertEquals(listOf("late", "later"), due.map { it.personId })
        assertEquals("next", next?.personId)
    }

    @Test
    fun keepInTouchSheetCountsSubGroupsAndSetsAGroup() {
        val family = Tag(id = "f", name = "Family", color = 0)
        val cousins = Tag(id = "c", name = "Cousins", color = 0, parentTagId = "f")
        val work = Tag(id = "w", name = "Work", color = 0)
        val k = KeepInTouch(
            people = listOf("a", "b").associateWith { Person(id = it) },
            tags = listOf(work, cousins, family).associateBy { it.id },
            intervals = emptyMap(),
            fromGroups = emptyMap(),
            last = emptyMap(),
            personRules = emptyMap(),
            tagRules = mapOf("w" to NudgeRule(tagId = "w", intervalDays = 14))
        )
        // "a" is in both Family and Cousins but counts once; "gone" is nobody.
        val links = listOf("a" to "f", "a" to "c", "b" to "c", "gone" to "f").map { (p, t) -> PersonTag(p, t) }
        val groups = keepGroups(k, links)
        assertEquals(listOf(KeepGroup(family, 2, null), KeepGroup(work, 0, 14)), groups)
        val set = mutableListOf<Pair<String, Int?>>()
        composeRule.setContent { BanyanTheme { KeepInTouchSheet(groups, { id, days -> set += id to days }, {}) } }
        composeRule.onNodeWithText("2 people").assertExists()
        composeRule.onNodeWithText("Family").performClick()
        composeRule.onNodeWithText("Keep in touch with Family").assertExists()
        composeRule.onNodeWithText("Every month").performClick()
        composeRule.onNodeWithText("Work").performClick()
        composeRule.onAllNodesWithText("Off").onLast().performScrollTo().performClick()
        assertEquals(listOf("f" to 30, "w" to null), set)
    }

    @Test
    fun greetingFollowsTheHour() {
        assertEquals(listOf("Good morning", "Good afternoon", "Good evening"), listOf(9, 12, 17).map(::greeting))
        assertEquals("Good morning", greeting(11))
        assertEquals("Good afternoon", greeting(16))
    }

    @Test
    fun homeLeavesTheDeadToUpcoming() {
        val meera = Person(firstName = "Meera")
        val gopal = Person(firstName = "Gopal", isDeceased = true)
        val dates = listOf(
            ImportantDate(personId = meera.id, type = DateType.BIRTHDAY, day = 12, month = 12, year = 1996),
            ImportantDate(personId = gopal.id, type = DateType.BIRTHDAY, day = 13, month = 12, year = 1940),
            ImportantDate(personId = "gone", type = DateType.BIRTHDAY, day = 13, month = 12)
        )
        val rows = comingUp(yearlyDates(listOf(meera, gopal), dates, emptyMap()), today)
        assertEquals(listOf("Meera turns 30"), rows.map { it.title })
    }

    private val year = listOf(
        YearlyDate("1", "Meera", "Meera", false, DateType.BIRTHDAY, null, 13, 12, 1996, setOf(0)),
        YearlyDate("2", "Gopal", "Gopal", true, DateType.BIRTHDAY, null, 4, 12, 1936),
        YearlyDate("3", "Dev", "Dev", false, DateType.ANNIVERSARY, null, 2, 1, 2023, setOf(0), listOf("Anu")),
        YearlyDate("4", "Anu", "Anu", false, DateType.ANNIVERSARY, null, 2, 1, 2023, setOf(0), listOf("Dev")),
        YearlyDate("5", "Ravi", "Ravi", false, DateType.BIRTHDAY, null, 13, 12, 1991, setOf(0))
    )

    private fun upcomingPage(
        start: YearMonth? = null,
        select: String? = null,
        picked: MutableState<Set<String>?> = mutableStateOf(null),
        onOpenPerson: (String) -> Unit = {},
        onAction: (UpcomingAction) -> Unit = {},
        dates: List<YearlyDate> = year
    ) {
        val people = dates.map { Person(id = it.personId, firstName = it.name, isDeceased = it.deceased) }.associateBy { it.id }
        val state = UpcomingState(upcoming(dates, today, 366), remindersOn = true, people = people, yearly = dates)
        composeRule.setContent {
            BanyanTheme {
                UpcomingContent(state, {}, onOpenPerson, today, picked.value, { picked.value = it }, start, select, { "123" }, onAction)
            }
        }
    }

    @Test
    @Config(qualifiers = "w411dp-h1400dp")
    fun upcomingShowsOnlyTheMonthsOwnDates() {
        upcomingPage()
        composeRule.onNodeWithText("December 2026").assertIsDisplayed()
        composeRule.onNodeWithText("Still to come").assertIsDisplayed()
        composeRule.onNodeWithText("Earlier this month").assertIsDisplayed()
        composeRule.onNodeWithText("Would have turned 90, 7 days ago").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("No reminder").assertIsDisplayed()
        composeRule.onNodeWithText("Dev and Anu, 4 years").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Next month").performClick()
        composeRule.onNodeWithText("Dev and Anu, 4 years").assertIsDisplayed()
        composeRule.onNodeWithText("Meera turns 30").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Next month").performClick()
        composeRule.onNodeWithText("No dates in February").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Go to today").performClick()
        composeRule.onNodeWithText("Meera turns 30").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Go to today").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w384dp-h832dp")
    fun aHalfHiddenDateOpensInFullUnderAFixedCalendar() {
        val busy = List(12) { YearlyDate("$it", "$it", "P$it", false, DateType.BIRTHDAY, null, 12 + it / 2, 12, 1996, setOf(0)) }
        upcomingPage(dates = busy)
        fun row(i: Int) = composeRule.onNodeWithText("P$i turns 30")
        val under = row(0).getBoundsInRoot().top - 24.dp
        val bottom = composeRule.onRoot().getBoundsInRoot().bottom
        val half = (0..11).first { row(it).isDisplayed() && row(it).getBoundsInRoot().bottom > bottom - 40.dp }
        row(half).performClick()
        composeRule.mainClock.advanceTimeBy(2_000)
        composeRule.onNodeWithText("Profile").assertIsDisplayed()
        assertTrue(composeRule.onNodeWithText("Profile").getBoundsInRoot().bottom < bottom)
        composeRule.onNodeWithText("December 2026").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("17 December", substring = true).performClick()
        composeRule.mainClock.advanceTimeBy(2_000)
        row(10).assertIsDisplayed()
        assertTrue(row(10).getBoundsInRoot().top > under)
    }

    @Test
    @Config(qualifiers = "w411dp-h1400dp")
    fun peopleOnTheSameDayShareItsNumber() {
        upcomingPage()
        composeRule.onNodeWithText("Meera turns 30").assertIsDisplayed()
        composeRule.onNodeWithText("Ravi turns 35").assertIsDisplayed()
        composeRule.onAllNodesWithText("13").assertCountEquals(1)
    }

    @Test
    @Config(qualifiers = "w411dp-h1400dp")
    fun aDateOpensUpWithItsActions() {
        val opened = mutableListOf<String>()
        upcomingPage(YearMonth.of(2027, 1), "3,4", onOpenPerson = { opened += it })
        // Two people share this one, so it offers both.
        composeRule.onNodeWithText("Anu").performClick()
        composeRule.onNodeWithText("Dev and Anu, 4 years").performClick()
        composeRule.onNodeWithText("Anu").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Previous month").performClick()
        composeRule.onNodeWithText("Remembering Gopal").performClick()
        composeRule.onNodeWithText("Profile").assertIsDisplayed()
        composeRule.onNodeWithText("Call").assertDoesNotExist()
        composeRule.onNodeWithText("Meera turns 30").performClick()
        composeRule.onNodeWithText("Call").assertIsDisplayed()
        composeRule.onNodeWithText("Message").assertIsDisplayed()
        composeRule.onNodeWithText("Profile").performClick()
        assertEquals(listOf("Anu", "Meera"), opened)
    }

    @Test
    @Config(qualifiers = "w411dp-h1400dp")
    fun tapsOnADayGoThroughItsDates() {
        upcomingPage()
        val day = composeRule.onNodeWithContentDescription("13 December, Meera turns 30, Ravi turns 35")
        fun selected() = listOf("Meera turns 30", "Ravi turns 35").filter {
            composeRule.onNodeWithText(it).fetchSemanticsNode().config[SemanticsProperties.Selected]
        }
        listOf(listOf("Meera turns 30"), listOf("Ravi turns 35"), emptyList()).forEach {
            day.performClick()
            assertEquals(it, selected())
        }
    }

    @Test
    @Config(qualifiers = "w411dp-h600dp")
    fun aSelectedDateScrollsIntoView() {
        upcomingPage(select = "2")
        composeRule.mainClock.advanceTimeBy(2_000)
        composeRule.onNodeWithText("Remembering Gopal").assertIsDisplayed()
        composeRule.onNodeWithText("Profile").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w411dp-h1400dp")
    fun theListShowsTheYearAndGoesBackToTheSelectedMonth() {
        upcomingPage()
        composeRule.onNodeWithContentDescription("Show list").performClick()
        composeRule.onNodeWithText("December 2026").assertDoesNotExist()
        composeRule.onNodeWithText("January 2027").assertIsDisplayed()
        composeRule.onNodeWithText("Meera turns 30").assertIsDisplayed()
        composeRule.onNodeWithText("Dev and Anu, 4 years").performClick()
        composeRule.onNodeWithContentDescription("Show calendar").performClick()
        composeRule.onNodeWithContentDescription("Next month").assertIsDisplayed()
        composeRule.onNodeWithText("Dev and Anu, 4 years").assertIsDisplayed()
        composeRule.onNodeWithText("Meera turns 30").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w411dp-h1400dp")
    fun longPressPicksDatesAndCountsTheirPeople() {
        val picked = mutableStateOf<Set<String>?>(null)
        var acted: UpcomingAction? = null
        upcomingPage(picked = picked, onAction = { acted = it })
        composeRule.onNodeWithText("Meera turns 30").performTouchInput { longClick() }
        composeRule.onNodeWithText("1 date · 1 person").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Next month").performClick()
        composeRule.onNodeWithText("Dev and Anu, 4 years").performClick()
        composeRule.onNodeWithText("2 dates · 3 people").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Reminder").performClick()
        assertEquals(UpcomingAction.REMINDER, acted)
        composeRule.onNodeWithText("Cancel").performClick()
        assertEquals(null, picked.value)
    }
}
