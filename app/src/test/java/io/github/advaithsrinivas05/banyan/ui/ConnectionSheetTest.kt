package io.github.advaithsrinivas05.banyan.ui

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.system.ContactRow
import io.github.advaithsrinivas05.banyan.domain.FamilyLink
import io.github.advaithsrinivas05.banyan.domain.Link
import io.github.advaithsrinivas05.banyan.domain.NEW_PERSON
import io.github.advaithsrinivas05.banyan.domain.RelationChoice
import io.github.advaithsrinivas05.banyan.domain.RelationStatus
import io.github.advaithsrinivas05.banyan.domain.RelationType
import io.github.advaithsrinivas05.banyan.domain.Sex
import io.github.advaithsrinivas05.banyan.ui.person.ConnectionSheet
import io.github.advaithsrinivas05.banyan.ui.person.RelationWord
import io.github.advaithsrinivas05.banyan.ui.person.commonWords
import io.github.advaithsrinivas05.banyan.ui.person.moreWords
import io.github.advaithsrinivas05.banyan.ui.theme.BanyanTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ConnectionSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val mom = Person(firstName = "Lakshmi")
    private val ravi = Person(firstName = "Ravi")
    private val dad = Person(firstName = "Suresh", sex = Sex.MALE)
    private var saved: Pair<Person?, RelationChoice>? = null
    private var savedSex: Sex? = null
    private var savedAlso: List<Link> = emptyList()
    private var savedContact: ContactRow? = null
    private val meena = ContactRow("k1", "Meena Iyer", null, false, "98765 43210")

    private fun show(error: String? = null) = composeRule.setContent {
        BanyanTheme {
            ConnectionSheet(
                mom,
                listOf(mom, ravi, dad),
                listOf(FamilyLink(dad.id, mom.id, RelationType.PARENT)),
                null,
                onSave = { p, c, sex, also, contact ->
                    saved = p to c
                    savedContact = contact
                    savedSex = sex
                    savedAlso = also
                    error
                },
                onDismiss = {},
                contacts = listOf(meena)
            )
        }
    }

    @Test
    fun picksPersonThenARarerRelationWhichSetsTheirSex() {
        show()
        composeRule.onNodeWithText("Ravi").performClick()
        composeRule.onNodeWithText("Ravi is Lakshmi's \u2026").assertExists()
        composeRule.onNodeWithText("More: step, half, adopted, in-law, ex, knows").performClick()
        composeRule.onNodeWithText("Ex-wife").performScrollTo().performClick()
        composeRule.onNodeWithText("Ravi is Lakshmi's ex-wife").assertExists()
        composeRule.onNodeWithText("Save").performClick()
        composeRule.waitForIdle()
        assertEquals(ravi to RelationChoice(RelationType.SPOUSE, RelationStatus.DIVORCED), saved)
        assertEquals(Sex.FEMALE, savedSex)
    }

    @Test
    fun aNewSisterGetsTheParentUnlessUnticked() {
        show()
        composeRule.onNodeWithText("New person").performClick()
        composeRule.onNodeWithText("Sister").performClick()
        composeRule.onNodeWithText("Suresh is the new person's father").assertExists()
        composeRule.onNodeWithText("Next").performClick()
        assertEquals(Sex.FEMALE, savedSex)
        assertEquals(listOf(Link(dad.id, NEW_PERSON, RelationType.PARENT)), savedAlso)
    }

    @Test
    fun searchFindsPhoneContactsByNameOrNumberAndSavesThePickedOne() {
        show()
        composeRule.onNodeWithText("Meena Iyer").assertDoesNotExist()
        composeRule.onNodeWithText("Search people").performTextInput("43210")
        composeRule.onNodeWithText("On your phone").assertExists()
        composeRule.onNodeWithText("Meena Iyer").performClick()
        composeRule.onNodeWithText("Sister").performClick()
        composeRule.onNodeWithText("Save").performClick()
        composeRule.waitForIdle()
        assertEquals(null to RelationChoice(RelationType.SIBLING), saved)
        assertEquals(meena, savedContact)
    }

    @Test
    fun aKnownSexShowsOnlyTheirWords() {
        show()
        composeRule.onNodeWithText("Suresh").performClick()
        composeRule.onNodeWithText("Brother").assertExists()
        composeRule.onNodeWithText("Mother").assertDoesNotExist()
    }

    @Test
    fun knowsIsBehindMoreAndErrorsShow() {
        show(error = "They're already linked this way.")
        composeRule.onNodeWithText("New person").performClick()
        composeRule.onNodeWithText("More: step, half, adopted, in-law, ex, knows").performClick()
        composeRule.onNodeWithText("Knows").performScrollTo().performClick()
        composeRule.onNodeWithText("Next").performClick()
        composeRule.onNodeWithText("They're already linked this way.").assertExists()
        assertEquals(null to RelationChoice(RelationType.KNOWS), saved)
        assertEquals(null, savedSex)
    }

    @Test
    fun wordsFollowTheKnownSex() {
        assertEquals(8, commonWords(null).size)
        assertEquals(listOf("Father", "Brother", "Husband", "Son"), commonWords(Sex.MALE).map { it.label })
        val neutral = listOf("Parent", "Sibling", "Spouse", "Child")
        assertEquals(neutral, moreWords(null).takeLast(4).map { it.label })
        assert(moreWords(Sex.FEMALE).none { it.label in neutral })
        assert(RelationWord(RelationChoice(RelationType.KNOWS), null) in moreWords(Sex.MALE))
    }
}
