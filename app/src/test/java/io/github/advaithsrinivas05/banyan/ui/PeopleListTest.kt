package io.github.advaithsrinivas05.banyan.ui

import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.system.ContactRow
import io.github.advaithsrinivas05.banyan.ui.people.Entry
import io.github.advaithsrinivas05.banyan.ui.people.PersonRow
import io.github.advaithsrinivas05.banyan.ui.people.letterOf
import io.github.advaithsrinivas05.banyan.ui.people.peopleList
import io.github.advaithsrinivas05.banyan.ui.people.pickable
import io.github.advaithsrinivas05.banyan.ui.people.searchContacts
import io.github.advaithsrinivas05.banyan.ui.people.starsPicked
import org.junit.Assert.assertEquals
import org.junit.Test

class PeopleListTest {
    private val appa = Person(firstName = "Suresh", nicknames = "Appa")
    private val asha = Person(firstName = "asha")
    private val me = Person(firstName = "Advaith", isMe = true)
    private val rows = listOf(appa, asha, me, Person(firstName = "9 to 5 Ravi")).map { PersonRow(it, emptyList()) }
    private fun contact(key: String, name: String, starred: Boolean = false, number: String? = null) =
        ContactRow(key, name, null, starred, number)

    @Test
    fun lettersDropAccentsAndPutTheRestUnderHash() {
        assertEquals("E", letterOf("\u00c9lodie"))
        assertEquals("A", letterOf(" asha"))
        assertEquals("#", letterOf("9 to 5"))
        assertEquals("#", letterOf("\u0905\u092e\u094d\u092e\u093e"))
        assertEquals("#", letterOf(""))
    }

    @Test
    fun mergesBanyanAndPhoneUnderLettersWithHashLast() {
        val contacts = listOf(contact("b", "Bina"), contact("a", "Arun"), contact("l", "Suresh K"), contact("x", "Appa"))
        val list = peopleList(rows, contacts, mapOf("l" to appa.id), mapOf("x" to appa), searching = false, phone = true)
        assertEquals(listOf("A", "B", "S", "#"), list.sections.map { it.letter })
        // The linked contact shows only as its person, the look-alike not at all, and you sit in your own card.
        assertEquals(listOf("Arun", "asha"), list.sections[0].entries.map { it.name })
        assertEquals(listOf("Suresh"), list.sections[2].entries.map { it.name })
    }

    @Test
    fun searchShowsLookAlikesWithAHint() {
        val list = peopleList(rows, listOf(contact("x", "Appa")), emptyMap(), mapOf("x" to appa), searching = true, phone = true)
        val hinted = list.sections.flatMap { it.entries }.filterIsInstance<Entry.Phone>().single()
        assertEquals(appa, hinted.mightBe)
        assert(list.sections.flatMap { it.entries }.any { it.key == me.id })
        assert(list.favourites.isEmpty())
    }

    @Test
    fun favouritesMergeBanyanStarsPhoneStarsAndStarredPhoneOnlyContacts() {
        val starred = rows + PersonRow(Person(firstName = "Zoya", starred = true), emptyList())
        val contacts = listOf(contact("l", "Suresh", starred = true), contact("m", "Meena", starred = true), contact("n", "Nobody"))
        val list = peopleList(starred, contacts, mapOf("l" to appa.id), emptyMap(), searching = false, phone = true)
        assertEquals(listOf("Meena", "Suresh", "Zoya"), list.favourites.map { it.name })
        val hidden = peopleList(starred, contacts, mapOf("l" to appa.id), emptyMap(), searching = false, phone = false)
        assertEquals(listOf("Suresh", "Zoya"), hidden.favourites.map { it.name })
    }

    @Test
    fun aStarredLookAlikeShowsInFavouritesWithItsHintButNotInTheLetters() {
        val contacts = listOf(contact("x", "Appa K", starred = true))
        val list = peopleList(rows, contacts, emptyMap(), mapOf("x" to appa), searching = false, phone = true)
        assertEquals(appa, (list.favourites.single() as Entry.Phone).mightBe)
        assert(list.sections.flatMap { it.entries }.none { it.key == "c:x" })
    }

    @Test
    fun contactsSearchByNameOrThreeDigits() {
        val c = listOf(contact("a", "Meena", number = "+91 98765 43210"), contact("b", "Ravi", number = "12"))
        assertEquals(listOf("a"), searchContacts(c, "meen").map { it.key })
        assertEquals(listOf("a"), searchContacts(c, "432").map { it.key })
        assertEquals(emptyList<String>(), searchContacts(c, "12").map { it.key })
    }

    @Test
    fun selectAllSkipsYouAndCountsFavouritesOnce() {
        val starredRows = rows + PersonRow(Person(firstName = "Zoya", starred = true), emptyList())
        val meena = listOf(contact("m", "Meena", starred = true))
        val list = peopleList(starredRows, meena, emptyMap(), emptyMap(), searching = false, phone = true)
        val keys = pickable(list).map { it.name }.sorted()
        assertEquals(listOf("9 to 5 Ravi", "Meena", "Suresh", "Zoya", "asha"), keys)
    }

    @Test
    fun favouriteStarsThePickedUnlessTheyAllAre() {
        val list = peopleList(rows, listOf(contact("m", "Meena", starred = true)), emptyMap(), emptyMap(), searching = false, phone = true)
        val all = pickable(list)
        assertEquals(true, starsPicked(all))
        assertEquals(false, starsPicked(all.filter { it.starred }))
    }
}
