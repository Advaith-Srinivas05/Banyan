package io.github.advaithsrinivas05.banyan.ui

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.room3.Room
import androidx.test.core.app.ApplicationProvider
import io.github.advaithsrinivas05.banyan.data.db.BanyanDatabase
import io.github.advaithsrinivas05.banyan.data.db.CustomField
import io.github.advaithsrinivas05.banyan.data.db.FAMILY_TAG_ID
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.PersonDetails
import io.github.advaithsrinivas05.banyan.data.db.PersonTag
import io.github.advaithsrinivas05.banyan.data.db.SeedFamilyTag
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.data.system.ContactRow
import io.github.advaithsrinivas05.banyan.ui.people.PeopleActions
import io.github.advaithsrinivas05.banyan.ui.people.PeopleContent
import io.github.advaithsrinivas05.banyan.ui.people.PeopleState
import io.github.advaithsrinivas05.banyan.ui.people.PersonRow
import io.github.advaithsrinivas05.banyan.ui.people.peopleList
import io.github.advaithsrinivas05.banyan.ui.theme.BanyanTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PeopleSearchTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val db =
        Room
            .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), BanyanDatabase::class.java)
            .addCallback(SeedFamilyTag)
            .build()
    private val people = PersonRepository(db.personDao())

    @After fun close() = db.close()

    private fun count(text: String) = composeRule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().size

    private fun seed() = runBlocking {
        val amma = Person(firstName = "Lakshmi", nicknames = "Amma")
        people.save(PersonDetails(amma, tags = listOf(PersonTag(amma.id, FAMILY_TAG_ID))))
        val rahul = Person(firstName = "Rahul", lastName = "K")
        people.save(PersonDetails(rahul, customFields = listOf(CustomField(personId = rahul.id, label = "Food", value = "Biryani"))))
        people.save(PersonDetails(Person(firstName = "Odd_name 100%")))
    }

    @Test
    fun searchMatchesNamesNicknamesAndDetailsAndTreatsWildcardsLiterally() = runBlocking {
        seed()
        suspend fun names(q: String) = people.search(q).first().map { it.firstName }
        assertEquals(listOf("Rahul"), names("rahul k"))
        assertEquals(listOf("Lakshmi"), names("amma"))
        assertEquals(listOf("Rahul"), names("biryani"))
        assertEquals(listOf("Odd_name 100%"), names("_"))
        assertEquals(listOf("Odd_name 100%"), names("0%"))
    }

    @Test
    fun listShowsYouFavouritesAndPhoneContactsAndItsButtonsWork() {
        val me = Person(firstName = "Advaith", isMe = true)
        val amma = Person(firstName = "Lakshmi", nicknames = "Amma", starred = true)
        val rows = listOf(me, amma, Person(firstName = "Rahul")).map { PersonRow(it, emptyList()) }
        val contacts = listOf(ContactRow("k1", "Meena Iyer", null, false, "98765 43210"))
        var searching = false
        var opened: String? = null
        val list = peopleList(rows, contacts, emptyMap(), emptyMap(), searching = false, phone = true)
        val state = PeopleState(me = me, list = list, contactsOn = true, loaded = true)
        val actions = PeopleActions({}, { searching = it }, { opened = it }, {}, {}, {})
        composeRule.setContent { BanyanTheme { PeopleContent(state, actions) } }

        composeRule.onNodeWithText("Your profile").assertIsDisplayed()
        composeRule.onNodeWithText("\u2605  Favourites").assertIsDisplayed()
        assertEquals(2, count("Lakshmi"))
        composeRule.onNodeWithContentDescription("Search people").performClick()
        assertEquals(true, searching)
        composeRule.onNodeWithText("Meena Iyer").performScrollTo().performClick()
        assertEquals("c:k1", opened)
    }

    @Test
    fun longPressPicksAndSelectModeTapsPickInsteadOfOpening() {
        val rows = listOf(Person(firstName = "Rahul"), Person(firstName = "Zoya")).map { PersonRow(it, emptyList()) }
        val list = peopleList(rows, emptyList(), emptyMap(), emptyMap(), searching = false, phone = true)
        val picked = mutableListOf<String>()
        var opened: String? = null
        var deleting = false
        val actions = PeopleActions(
            onQuery = {},
            onSearch = {},
            onOpen = { opened = it },
            onAdd = {},
            onFilter = {},
            onAskContacts = {},
            onSelect = { picked += it.name },
            onDeletePicked = { deleting = true }
        )
        val state = mutableStateOf(PeopleState(list = list, loaded = true))
        composeRule.setContent { BanyanTheme { PeopleContent(state.value, actions) } }

        composeRule.onNodeWithText("Rahul").performTouchInput { longClick() }
        assertEquals(listOf("Rahul"), picked)
        state.value = state.value.copy(selected = setOf(rows[0].person.id))
        composeRule.onNodeWithText("1 selected").assertIsDisplayed()
        composeRule.onNodeWithText("Zoya").performClick()
        assertEquals(listOf("Rahul", "Zoya"), picked)
        assertEquals(null, opened)
        composeRule.onNodeWithContentDescription("Delete").performClick()
        assertEquals(true, deleting)
        // Unpicking everyone stays in select mode until it's cancelled.
        state.value = state.value.copy(selected = emptySet(), selectMode = true)
        composeRule.onNodeWithText("Select people").assertIsDisplayed()
        composeRule.onNodeWithText("Rahul").performClick()
        assertEquals(listOf("Rahul", "Zoya", "Rahul"), picked)
        assertEquals(null, opened)
    }
}
