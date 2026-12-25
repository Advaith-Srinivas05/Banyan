package io.github.advaithsrinivas05.banyan.domain

import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PhoneMatchTest {
    @Test
    fun numberKeysIgnoreCountryCodeTrunkPrefixAndFormatting() {
        assertEquals("9845012345", numberKey("+91 98450 12345"))
        assertEquals("9845012345", numberKey("098450-12345"))
        assertEquals("7911123456", numberKey("+44 7911 123456"))
        assertEquals(numberKey("+44 7911 123456"), numberKey("07911 123456"))
        assertNull(numberKey("12345"))
    }

    @Test
    fun oneEntryPerCallAndOnePerPersonPerDayOfTexts() {
        val day = 86_400_000L
        val owners = mapOf("9845012345" to setOf("asha"), "8000000000" to setOf("ravi", "meena"))
        val calls = listOf(
            PhoneCall(1, "+91 98450 12345", 1000, out = true, seconds = 600),
            PhoneCall(2, "098450 12345", 2000, out = false, seconds = 0),
            PhoneCall(3, "+1 555 0100", 3000, out = true, seconds = 60)
        )
        val texts = listOf(
            PhoneText("9845012345", 5000, out = true),
            PhoneText("9845012345", 9000, out = false),
            PhoneText("9845012345", day + 10, out = true),
            PhoneText("8000000000", 7000, out = false)
        )
        val e = logEntries(calls, texts, owners, ZoneOffset.UTC).associateBy { it.id }
        val ids = setOf(
            "call:1:asha",
            "call:2:asha",
            "text:1970-01-01:asha",
            "text:1970-01-02:asha",
            "text:1970-01-01:ravi",
            "text:1970-01-01:meena"
        )
        assertEquals(ids, e.keys)
        assertEquals(Direction.OUT, e["call:1:asha"]!!.direction)
        assertEquals(0, e["call:2:asha"]!!.seconds)
        assertEquals(Direction.BOTH, e["text:1970-01-01:asha"]!!.direction)
        assertEquals(9000L, e["text:1970-01-01:asha"]!!.at)
        assertEquals(Direction.IN, e["text:1970-01-01:ravi"]!!.direction)
        assertNull(e["text:1970-01-01:ravi"]!!.seconds)
    }

    @Test
    fun parsesContactDates() {
        assertEquals(YearlyDay(5, 17, 1990), parseContactDate("1990-05-17"))
        assertEquals(YearlyDay(5, 17, null), parseContactDate("--05-17"))
        assertEquals(YearlyDay(5, 17, 1990), parseContactDate("19900517"))
        assertNull(parseContactDate("May 17"))
        assertNull(parseContactDate("1990-13-01"))
        // Days that don't exist: 29 February is fine without a year, or in a leap year.
        assertNull(parseContactDate("--02-30"))
        assertNull(parseContactDate("1990-02-29"))
        assertEquals(YearlyDay(2, 29, null), parseContactDate("--02-29"))
    }

    @Test
    fun guessesTypeAndNameFromTitles() {
        assertEquals(TitleGuess(DateType.BIRTHDAY, "Asha"), guessTitle("Asha's birthday"))
        assertEquals(TitleGuess(DateType.BIRTHDAY, "Asha Rao"), guessTitle("Birthday: Asha Rao"))
        assertEquals(TitleGuess(DateType.BIRTHDAY, "Mom"), guessTitle("Happy Birthday Mom! 🎂"))
        assertEquals(TitleGuess(DateType.ANNIVERSARY, "Ravi & Meena"), guessTitle("Ravi & Meena wedding anniversary"))
        assertEquals(TitleGuess(DateType.DEATH, "Grandpa"), guessTitle("Grandpa death anniversary"))
        assertEquals(TitleGuess(DateType.CUSTOM, null), guessTitle("Diwali"))
        assertEquals(TitleGuess(DateType.BIRTHDAY, null), guessTitle("Birthday"))
    }

    private val people = listOf(
        Matchable("asha", "Asha", "Rao", null, listOf("+91 98450 12345")),
        Matchable("ravi", "Ravi", "Kumar", "Appa", emptyList()),
        Matchable("meena", "Meena", null, null, emptyList()),
        Matchable("asha2", "Asha", "Iyer", null, emptyList())
    )

    @Test
    fun contactsMatchByFullNameOrNickname() {
        val index = MatchIndex(people)
        assertEquals("asha", index.byName("asha  rao"))
        assertEquals("ravi", index.byName("Appa"))
        // A first name alone is too loose for contacts.
        assertEquals(null, index.byName("Asha"))
    }

    @Test
    fun contactsLinkByANumberOnlyOnePersonAndOneContactHave() {
        val owners = mapOf("9845012345" to setOf("asha"), "9000000001" to setOf("ravi", "meena"), "9111111111" to setOf("meena"))
        val contacts = mapOf(
            "office" to listOf("+91 98450 12345"),
            "home" to listOf("09000000001"),
            "m1" to listOf("9111111111"),
            "m2" to listOf("+919111111111")
        )
        assertEquals(mapOf("office" to "asha"), numberLinks(contacts, owners))
    }

    @Test
    fun calendarNamesMatchFirstNamesAndEitherPartner() {
        assertEquals(listOf("asha", "asha2"), peopleNamed("Asha", people))
        assertEquals(listOf("ravi", "meena"), peopleNamed("Ravi & Meena", people))
        assertEquals(listOf("ravi"), peopleNamed("Appa", people))
    }

    @Test
    fun suggestsNewChangedAndRemovedEventsAndListsSettledOnes() {
        fun ev(key: String, title: String, day: Int) = SourceEvent(key, "cal:1", title, YearlyDay(5, day, null))
        val kept = ev("a", "Asha's birthday", 1)
        val moved = ev("b", "Ravi's birthday", 2)
        val fresh = ev("c", "Meena's birthday", 3)
        val seen = listOf(
            SeenEvent("a", "cal:1", kept.title, kept.fingerprint, "d1"),
            SeenEvent("b", "cal:1", moved.title, moved.fingerprint, "d2"),
            SeenEvent("gone", "cal:1", "Old", "x", "d3"),
            SeenEvent("skipped", "cal:1", "Skip", "x", null),
            SeenEvent("deletedHere", "cal:1", "Deleted", "x", "d4"),
            SeenEvent("otherCalendar", "cal:2", "Other", "x", "d5")
        )
        val now = listOf(kept, moved.copy(date = YearlyDay(5, 9, null)), fresh, ev("skipped", "Skip", 4), ev("deletedHere", "Moved", 5))
        val s = dateSuggestions(now, seen, setOf("d1", "d2", "d3", "d5"), setOf("cal:1"))
        assertEquals(
            listOf(
                SuggestionKind.CHANGED to "b",
                SuggestionKind.NEW to "c",
                SuggestionKind.NEW to "deletedHere",
                SuggestionKind.REMOVED to "gone"
            ),
            s.map { it.kind to (it.event?.key ?: it.seen!!.key) }
        )
        assertEquals(listOf("a", "skipped"), settledEvents(now, seen, setOf("d1", "d2", "d3", "d5")).map { it.first.key })
    }
}
