package io.github.advaithsrinivas05.banyan.ui

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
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
import io.github.advaithsrinivas05.banyan.ui.people.PeopleScreen
import io.github.advaithsrinivas05.banyan.ui.people.PeopleViewModel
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
    fun typingAndTagChipsFilterTheList() {
        seed()
        val vm = PeopleViewModel(people, db.tagDao())
        composeRule.setContent { BanyanTheme { PeopleScreen({}, {}, viewModel = vm) } }

        composeRule.onNodeWithText("Search people").performTextInput("biry")
        composeRule.waitUntil(5_000) { count("Rahul K") == 1 && count("Lakshmi") == 0 }

        composeRule.onNodeWithContentDescription("Clear search").performClick()
        composeRule.onNode(hasText("Family") and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox)).performClick()
        composeRule.waitUntil(5_000) { count("Rahul K") == 0 }
        composeRule.onNodeWithText("Lakshmi", substring = true).assertIsDisplayed()
    }
}
