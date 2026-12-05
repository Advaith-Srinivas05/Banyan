package io.github.advaithsrinivas05.banyan.ui

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.domain.FamilyLink
import io.github.advaithsrinivas05.banyan.domain.Link
import io.github.advaithsrinivas05.banyan.domain.NEW_PERSON
import io.github.advaithsrinivas05.banyan.domain.RelationStatus
import io.github.advaithsrinivas05.banyan.domain.RelationType
import io.github.advaithsrinivas05.banyan.domain.Sex
import io.github.advaithsrinivas05.banyan.ui.person.ConnectionSheet
import io.github.advaithsrinivas05.banyan.ui.person.RelationChoice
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

    private fun show(error: String? = null) = composeRule.setContent {
        BanyanTheme {
            ConnectionSheet(
                mom,
                listOf(mom, ravi, dad),
                listOf(FamilyLink(dad.id, mom.id, RelationType.PARENT)),
                null,
                onSave = { p, c, sex, also ->
                    saved = p to c
                    savedSex = sex
                    savedAlso = also
                    error
                },
                onDismiss = {}
            )
        }
    }

    @Test
    fun picksPersonThenRelation() {
        show()
        composeRule.onNodeWithText("Ravi").performClick()
        composeRule.onNodeWithText("Ex-spouse").performClick()
        composeRule.onNodeWithText("Save").performClick()
        composeRule.waitForIdle()
        assertEquals(ravi to RelationChoice(RelationType.SPOUSE, RelationStatus.DIVORCED), saved)
    }

    @Test
    fun aNewSisterGetsTheParentUnlessUnticked() {
        show()
        composeRule.onNodeWithText("New person").performClick()
        composeRule.onNodeWithText("Sex").performClick()
        composeRule.onNodeWithText("Female").assertExists()
        composeRule.onNodeWithText("Sister").performClick()
        composeRule.onNodeWithText("Suresh is the new person's father").assertExists()
        composeRule.onNodeWithText("Next").performClick()
        assertEquals(Sex.FEMALE, savedSex)
        assertEquals(listOf(Link(dad.id, NEW_PERSON, RelationType.PARENT)), savedAlso)
    }

    @Test
    fun customNeedsALabelAndShowsErrors() {
        show(error = "They're already linked this way.")
        composeRule.onNodeWithText("New person").performClick()
        composeRule.onNodeWithText("Custom").performScrollTo().performClick()
        composeRule.onNodeWithText("Next").performClick()
        assertEquals(null, saved)
        composeRule.onNodeWithText("Label, for example Godmother").performScrollTo().performTextInput(" Godmother ")
        composeRule.onNodeWithText("Next").performClick()
        composeRule.onNodeWithText("They're already linked this way.").assertExists()
        assertEquals(null to RelationChoice(RelationType.CUSTOM, label = "Godmother"), saved)
    }
}
