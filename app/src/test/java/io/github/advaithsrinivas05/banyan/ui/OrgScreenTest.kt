package io.github.advaithsrinivas05.banyan.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import io.github.advaithsrinivas05.banyan.data.db.OrgMember
import io.github.advaithsrinivas05.banyan.data.db.OrgRole
import io.github.advaithsrinivas05.banyan.data.db.OrgUnit
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.repo.Orgs
import io.github.advaithsrinivas05.banyan.ui.orgs.MemberSheet
import io.github.advaithsrinivas05.banyan.ui.orgs.OrgActions
import io.github.advaithsrinivas05.banyan.ui.orgs.OrgContent
import io.github.advaithsrinivas05.banyan.ui.orgs.RolesSheet
import io.github.advaithsrinivas05.banyan.ui.orgs.UnitDialog
import io.github.advaithsrinivas05.banyan.ui.orgs.orgPage
import io.github.advaithsrinivas05.banyan.ui.theme.BanyanTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w384dp-h832dp")
class OrgScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val people = listOf(Person("mia", "Mia"), Person("ravi", "Ravi"), Person("zoe", "Zoe"))
    private val roles = listOf(OrgRole("head", "acme", "Head", 0), OrgRole("line", "acme", "Line manager", 1))
    private val orgs = Orgs(
        listOf(
            OrgUnit("acme", "Acme", "Company", 1),
            OrgUnit("eng", "Engineering", "Department", 1, "acme"),
            OrgUnit("web", "Web", "Team", 1, "eng")
        ),
        roles,
        listOf(OrgMember("web", "mia", null, "Designer"), OrgMember("web", "ravi", "line"), OrgMember("eng", "zoe", "head"))
    )
    private val web = orgPage("web", orgs, people)!!

    @Test
    fun aUnitListsWhatIsInItAndWhoReportsToWhom() {
        val opened = mutableListOf<String>()
        composeRule.setContent {
            BanyanTheme {
                OrgContent(orgPage("eng", orgs, people)!!, OrgActions(onOpenUnit = { opened += it }, onMember = { opened += it }))
            }
        }
        composeRule.onNodeWithText("Department, 3 people").assertIsDisplayed()
        composeRule.onNodeWithText("Web").performClick()
        composeRule.onNodeWithText("Acme").performClick()
        composeRule.onNodeWithText("Zoe").performClick()
        assertEquals(listOf("web", "acme", "zoe"), opened)
        composeRule.onNodeWithText("Mia").assertDoesNotExist()
        composeRule.onNodeWithText("Who reports to whom").performClick()
        composeRule.onNodeWithText("Mia").assertIsDisplayed()
        composeRule.onNodeWithText("Line manager · Web").assertIsDisplayed()
    }

    @Test
    fun aRoleAndAManagerCanBePicked() {
        val mia = web.members.first { it.person.id == "mia" }
        var saved: OrgMember? = null
        composeRule.setContent { BanyanTheme { MemberSheet(web, mia, { saved = it }, {}, {}, {}, {}) } }
        composeRule.onNodeWithText("Ravi").assertExists()
        composeRule.onNodeWithText("Role").performScrollTo().performClick()
        composeRule.onNodeWithText("Head").performClick()
        assertEquals("head", saved?.roleId)
        composeRule.onNodeWithText("Reports to").performScrollTo().performClick()
        composeRule.onNodeWithText("Zoe").performClick()
        assertEquals("zoe", saved?.reportsTo)
        assertEquals("Designer", saved?.title)
    }

    @Test
    fun nobodyCanReportToSomeoneUnderThem() {
        assertEquals(listOf("zoe"), web.possibleBosses("ravi").map { it.id })
        assertEquals(setOf("ravi", "zoe"), web.possibleBosses("mia").map { it.id }.toSet())
    }

    // At the class's size a text field in a dialog never goes idle under Robolectric.
    @Config(qualifiers = "w320dp-h470dp")
    @Test
    fun aUnitCanBeAnyKind() {
        var made: Pair<String, String>? = null
        composeRule.setContent { BanyanTheme { UnitDialog(inside = true, {}) { name, kind, _ -> made = name to kind } } }
        composeRule.onNodeWithText("Create").assertIsNotEnabled()
        composeRule.onNodeWithText("Name").performTextInput("Night shift")
        composeRule.onNodeWithText("Other").performScrollTo().performClick()
        composeRule.onNodeWithText("Create").assertIsNotEnabled()
        composeRule.onNodeWithText("What it's called").performScrollTo().performTextInput("Shift")
        composeRule.onNodeWithText("Create").performClick()
        assertEquals("Night shift" to "Shift", made)
    }

    @Test
    fun rolesCanBeReorderedAndOneInUseAsksBeforeGoing() {
        var now: List<OrgRole>? = null
        composeRule.setContent { BanyanTheme { RolesSheet(web.org, roles, mapOf("line" to 1), {}) { now = it } } }
        composeRule.onNodeWithContentDescription("Move Line manager up").performClick()
        assertEquals(listOf("line", "head"), now?.map { it.id })
        now = null
        composeRule.onNodeWithContentDescription("Delete Line manager").performClick()
        assertNull(now)
        composeRule.onNodeWithText("Delete").performClick()
        assertEquals(listOf("head"), now?.map { it.id })
    }

    @Test
    fun aDeletedUnitHasNoPage() = assertNull(orgPage("gone", orgs, people))
}
