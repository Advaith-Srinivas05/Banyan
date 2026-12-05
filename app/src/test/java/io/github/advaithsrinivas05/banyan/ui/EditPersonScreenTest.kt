package io.github.advaithsrinivas05.banyan.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.room3.Room
import androidx.test.core.app.ApplicationProvider
import io.github.advaithsrinivas05.banyan.data.PhotoStore
import io.github.advaithsrinivas05.banyan.data.db.BanyanDatabase
import io.github.advaithsrinivas05.banyan.data.db.SeedFamilyTag
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.data.repo.RelationshipRepository
import io.github.advaithsrinivas05.banyan.ui.edit.EditPersonScreen
import io.github.advaithsrinivas05.banyan.ui.edit.EditPersonViewModel
import io.github.advaithsrinivas05.banyan.ui.nav.EditPersonRoute
import io.github.advaithsrinivas05.banyan.ui.theme.BanyanTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class EditPersonScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val db =
        Room
            .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), BanyanDatabase::class.java)
            .addCallback(SeedFamilyTag)
            .build()

    @After fun close() = db.close()

    @Test
    fun savingNeedsANameThenSucceeds() {
        var savedId: String? = null
        val vm =
            EditPersonViewModel(
                EditPersonRoute(),
                PersonRepository(db.personDao()),
                RelationshipRepository(db),
                db.tagDao(),
                PhotoStore(ApplicationProvider.getApplicationContext())
            )
        composeRule.setContent { BanyanTheme { EditPersonScreen(vm, onBack = {}, onSaved = { savedId = it }) } }

        composeRule.onNodeWithText("Save").performClick()
        composeRule.onNodeWithText("Add a name or nickname").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithContentDescription("First name").performTextInput("Asha")
        composeRule.onNodeWithText("Save").performClick()
        composeRule.waitUntil(5_000) { savedId != null }
        assertEquals(vm.form!!.person.id, savedId)
    }
}
