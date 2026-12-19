package io.github.advaithsrinivas05.banyan.ui

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.room3.Room
import androidx.test.core.app.ApplicationProvider
import io.github.advaithsrinivas05.banyan.data.PhotoStore
import io.github.advaithsrinivas05.banyan.data.db.BanyanDatabase
import io.github.advaithsrinivas05.banyan.data.db.CustomField
import io.github.advaithsrinivas05.banyan.data.db.FAMILY_TAG_ID
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.PersonDetails
import io.github.advaithsrinivas05.banyan.data.db.PersonTag
import io.github.advaithsrinivas05.banyan.data.db.SeedFamilyTag
import io.github.advaithsrinivas05.banyan.data.db.Tag
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.data.system.ContactRow
import io.github.advaithsrinivas05.banyan.testSync
import io.github.advaithsrinivas05.banyan.ui.people.PeopleActions
import io.github.advaithsrinivas05.banyan.ui.people.PeopleContent
import io.github.advaithsrinivas05.banyan.ui.people.PeoplePick
import io.github.advaithsrinivas05.banyan.ui.people.PeopleState
import io.github.advaithsrinivas05.banyan.ui.people.PeopleViewModel
import io.github.advaithsrinivas05.banyan.ui.people.PersonRow
import io.github.advaithsrinivas05.banyan.ui.people.peopleList
import io.github.advaithsrinivas05.banyan.ui.theme.BanyanTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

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
    @Config(qualifiers = "w384dp-h832dp")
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
    fun addingToAGroupShowsMembersTickedAndOnlyPicksTheOthers() {
        val group = Tag(name = "Cousins", color = 0)
        val inGroup = PersonRow(Person(firstName = "Rahul"), listOf(group))
        val rows = listOf(inGroup, PersonRow(Person(firstName = "Zoya"), emptyList()))
        val list = peopleList(rows, emptyList(), emptyMap(), emptyMap(), searching = false, phone = true)
        val picked = mutableListOf<String>()
        var added = false
        val actions = PeopleActions({}, {}, {}, {}, {}, {}, onSelect = { picked += it.name }, onGroupPicked = { added = true })
        val state = PeopleState(tags = listOf(group), list = list, loaded = true, locked = setOf(inGroup.person.id))
        composeRule.setContent { BanyanTheme { PeopleContent(state, actions, PeoplePick.Group(group.id)) } }

        composeRule.onNodeWithText("Add to Cousins").assertIsDisplayed()
        composeRule.onNodeWithText("Rahul").performClick()
        composeRule.onNodeWithText("Zoya").performClick()
        assertEquals(listOf("Zoya"), picked)
        composeRule.onNodeWithText("Add 0 people").assertIsNotEnabled()
        assertEquals(false, added)
    }

    @Test
    fun aNewGroupStartsWithYouTickedOnTopAndYouCanUntick() = runBlocking {
        val trek = Tag(name = "Trek", color = 0)
        val sub = Tag(name = "Guides", color = 0, parentTagId = trek.id)
        db.tagDao().upsert(trek)
        db.tagDao().upsert(sub)
        val me = Person(firstName = "Advaith", isMe = true)
        people.save(PersonDetails(me))
        fun vm() = PeopleViewModel(people, db.tagDao(), testSync(db), PhotoStore(ApplicationProvider.getApplicationContext()))

        // Ticking you resumes on the main looper, which this blocking test holds, so it's run by hand.
        suspend fun PeopleViewModel.wait(check: (PeopleState) -> Boolean) = withTimeout(5_000) {
            val job = launch { state.collect {} }
            while (!state.value.let { it.loaded && check(it) }) {
                ShadowLooper.idleMainLooper()
                delay(20)
            }
            job.cancel()
            state.value
        }
        val new = vm()
        new.pickFor(sub.id, withMe = true)
        val state = mutableStateOf(new.wait { it.selected == setOf(me.id) })
        val actions = PeopleActions({}, {}, {}, {}, {}, {}, onSelect = new::toggle)
        composeRule.setContent { BanyanTheme { PeopleContent(state.value, actions, PeoplePick.Group(sub.id)) } }
        // The parent group's list leaves you out, but you stay on top.
        assertEquals(true, state.value.scope!!.inParent)
        composeRule.onNodeWithText("Add to Guides").assertIsDisplayed()
        composeRule.onNodeWithText("Joins Trek too").assertIsDisplayed()
        composeRule.onNodeWithText("Add 1 person").assertIsDisplayed()
        composeRule.onNodeWithText("Advaith").performClick()
        state.value = new.wait { it.selected.isEmpty() }
        composeRule.onNodeWithText("Add 0 people").assertIsNotEnabled()

        val existing = vm()
        existing.pickFor(trek.id)
        assertEquals(emptySet<String>(), existing.wait { it.selectMode }.selected)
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

    @Test
    fun typingStaysPutWhileTheQueryIsStillOnItsWay() {
        val sent = mutableListOf<String>()
        val actions = PeopleActions(onQuery = { sent += it }, onSearch = {}, onOpen = {}, onAdd = {}, onFilter = {}, onAskContacts = {})
        // The state's query never catches up, as when typing outpaces the view model.
        composeRule.setContent { BanyanTheme { PeopleContent(PeopleState(searching = true, loaded = true), actions) } }
        val field = composeRule.onNode(hasSetTextAction())
        field.performTextInput("Ra")
        field.performTextInput("hul")
        field.assertTextContains("Rahul")
        assertEquals("Rahul", sent.last())
        composeRule.onNodeWithContentDescription("Clear search").performClick()
        assertEquals("", sent.last())
    }

    @Test
    @Config(qualifiers = "w384dp-h832dp")
    fun twoGroupsShowAnyoneInEitherAndTheirPillsDropThem() = runBlocking {
        val cousins = Tag(name = "Cousins", color = 0, parentTagId = FAMILY_TAG_ID)
        val work = Tag(name = "Work", color = 0)
        db.tagDao().upsert(cousins)
        db.tagDao().upsert(work)
        listOf("Lakshmi" to FAMILY_TAG_ID, "Arjun" to cousins.id, "Nina" to work.id, "Kabir" to null).forEach { (name, tag) ->
            val p = Person(firstName = name)
            people.save(PersonDetails(p, tags = listOfNotNull(tag?.let { PersonTag(p.id, it) })))
        }
        val vm = PeopleViewModel(people, db.tagDao(), testSync(db), PhotoStore(ApplicationProvider.getApplicationContext()))
        suspend fun names(groups: Set<String>) = withTimeout(5_000) { vm.state.first { it.loaded && it.groups == groups } }
            .list.sections.flatMap { s -> s.entries.map { it.name } }.toSet()
        assertEquals(setOf("Lakshmi", "Arjun", "Nina", "Kabir"), names(emptySet()))
        assertEquals(2, vm.state.value.sizes[FAMILY_TAG_ID])
        vm.toggleGroup(FAMILY_TAG_ID)
        assertEquals(setOf("Lakshmi", "Arjun"), names(setOf(FAMILY_TAG_ID)))
        vm.toggleGroup(work.id)
        assertEquals(setOf("Lakshmi", "Arjun", "Nina"), names(setOf(FAMILY_TAG_ID, work.id)))

        val dropped = mutableListOf<String>()
        val actions = PeopleActions({}, {}, {}, {}, {}, {}, onGroup = { dropped += it }, onClearGroups = { dropped += "all" })
        val state = vm.state.value
        composeRule.setContent { BanyanTheme { PeopleContent(state, actions) } }
        composeRule.onNode(hasText("Work") and hasContentDescription("Remove")).performClick()
        composeRule.onNodeWithText("Clear").performClick()
        assertEquals(listOf(work.id, "all"), dropped)
    }

    @Test
    @Config(qualifiers = "w384dp-h832dp")
    fun theBannerScrollsAwayLeavingFloatingIconsAndPicksWithoutMovingTheList() {
        val rows = ('A'..'Z').map { PersonRow(Person(firstName = "$it name"), emptyList()) }
        val list = peopleList(rows, emptyList(), emptyMap(), emptyMap(), searching = false, phone = true)
        val state = mutableStateOf(PeopleState(list = list, loaded = true))
        var cancelled = 0
        var onBanner: Boolean? = null
        val actions = PeopleActions({}, {}, {}, {}, {}, {}, onClearSelection = { cancelled++ })
        composeRule.setContent { BanyanTheme { PeopleContent(state.value, actions) { onBanner = it } } }
        val top = composeRule.onNodeWithText("A name").getBoundsInRoot()
        state.value = state.value.copy(selected = setOf(rows[0].person.id, rows[1].person.id))
        assertEquals(top, composeRule.onNodeWithText("A name").getBoundsInRoot())
        composeRule.onNodeWithText("People").assertIsNotDisplayed()
        composeRule.onNodeWithText("2 selected").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").performClick()
        assertEquals(true, onBanner)

        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(20)
        composeRule.onNodeWithText("2 selected").assertDoesNotExist()
        composeRule.onNodeWithText("2").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").performClick()
        assertEquals(2, cancelled)
        assertEquals(false, onBanner)
        state.value = state.value.copy(selected = emptySet())
        composeRule.onNodeWithContentDescription("Add person").assertIsDisplayed()
    }

    @Test
    fun aSubGroupsPickerStartsOnItsGroupAndAddsOutsidersToThatToo() = runBlocking {
        val cousins = Tag(name = "Cousins", color = 0, parentTagId = FAMILY_TAG_ID)
        db.tagDao().upsert(cousins)
        val amma = Person(firstName = "Lakshmi")
        val friend = Person(firstName = "Kabir")
        people.save(PersonDetails(amma, tags = listOf(PersonTag(amma.id, FAMILY_TAG_ID))))
        people.save(PersonDetails(friend))
        val vm = PeopleViewModel(people, db.tagDao(), testSync(db), PhotoStore(ApplicationProvider.getApplicationContext()))
        suspend fun names(check: (PeopleState) -> Boolean) =
            withTimeout(5_000) { vm.state.first { it.loaded && it.scope != null && check(it) } }.list.sections.map { s ->
                s.letter to
                    s.entries.map { it.name }
            }
        vm.pickFor(cousins.id)
        assertEquals(listOf("L" to listOf("Lakshmi")), names { it.scope!!.inParent })
        vm.inParent(false)
        assertEquals(listOf("K" to listOf("Kabir"), "L" to listOf("Lakshmi")), names { !it.scope!!.inParent })
        vm.inParent(true)
        vm.search(true)
        vm.setQuery("a")
        val found = names { it.query == "a" && it.list.sections.size == 2 }
        assertEquals(listOf("L" to listOf("Lakshmi"), "Not in Family yet" to listOf("Kabir")), found)

        val state = vm.state.value
        vm.toggle(state.list.sections.last().entries.single())
        withTimeout(5_000) { vm.state.first { it.selected.isNotEmpty() } }
        vm.addPickedTo(setOf(cousins.id))
        // The adding resumes on the main looper, which this blocking test holds, so it's run by hand.
        val tags = withTimeout(5_000) {
            var t: Set<String>
            do {
                ShadowLooper.idleMainLooper()
                delay(20)
                t = people.personTags().first().filter { it.personId == friend.id }.map { it.tagId }.toSet()
            } while (t.size < 2)
            t
        }
        assertEquals(setOf(cousins.id, FAMILY_TAG_ID), tags)
    }

    @Test
    fun theTreesSearchListsOnlyWhoIsOnTheTreeWithNobodyToAdd() = runBlocking {
        val me = Person(firstName = "Arjun", isMe = true)
        val amma = Person(firstName = "Lakshmi")
        val friend = Person(firstName = "Kabir")
        listOf(me, amma, friend).forEach { people.save(PersonDetails(it)) }
        val vm = PeopleViewModel(people, db.tagDao(), testSync(db), PhotoStore(ApplicationProvider.getApplicationContext()))
        vm.pickFrom(setOf(me.id, amma.id))
        val state = withTimeout(5_000) { vm.state.first { s -> s.loaded && s.list.sections.isNotEmpty() } }
        val names = state.list.sections.flatMap { it.entries }.map { it.name }
        assertEquals(listOf("Lakshmi"), names)
        assertEquals(me.id, state.me?.id)

        var opened: String? = null
        val actions = PeopleActions(onQuery = {}, onSearch = {}, onOpen = { opened = it }, onAdd = {}, onFilter = {}, onAskContacts = {})
        composeRule.setContent { BanyanTheme { PeopleContent(state, actions, PeoplePick.Find(setOf(me.id, amma.id))) } }
        composeRule.onNodeWithText("Find in tree").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Add person").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Search people").assertIsDisplayed()
        composeRule.onNodeWithText("Lakshmi").performClick()
        assertEquals(amma.id, opened)
    }
}
