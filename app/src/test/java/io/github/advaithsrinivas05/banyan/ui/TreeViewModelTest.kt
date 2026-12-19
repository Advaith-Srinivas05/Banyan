package io.github.advaithsrinivas05.banyan.ui

import androidx.lifecycle.viewModelScope
import androidx.room3.Room
import androidx.test.core.app.ApplicationProvider
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.db.BanyanDatabase
import io.github.advaithsrinivas05.banyan.data.db.FAMILY_TAG_ID
import io.github.advaithsrinivas05.banyan.data.db.ImportantDate
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.PersonDetails
import io.github.advaithsrinivas05.banyan.data.db.PersonTag
import io.github.advaithsrinivas05.banyan.data.db.Relationship
import io.github.advaithsrinivas05.banyan.data.db.SeedFamilyTag
import io.github.advaithsrinivas05.banyan.data.repo.ConnectionSaver
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.data.repo.RelationshipRepository
import io.github.advaithsrinivas05.banyan.domain.DateType
import io.github.advaithsrinivas05.banyan.domain.Fold
import io.github.advaithsrinivas05.banyan.domain.RelationChoice
import io.github.advaithsrinivas05.banyan.domain.RelationType.KNOWS
import io.github.advaithsrinivas05.banyan.domain.RelationType.PARENT
import io.github.advaithsrinivas05.banyan.domain.RelationType.SIBLING
import io.github.advaithsrinivas05.banyan.domain.RelationType.SPOUSE
import io.github.advaithsrinivas05.banyan.ui.tree.TreeMode
import io.github.advaithsrinivas05.banyan.ui.tree.TreeViewModel
import io.github.advaithsrinivas05.banyan.ui.tree.treeLabel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class TreeViewModelTest {
    private val db =
        Room
            .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), BanyanDatabase::class.java)
            .addCallback(SeedFamilyTag)
            .build()
    private val people = PersonRepository(db.personDao())
    private val links = RelationshipRepository(db)

    private val open = mutableListOf<TreeViewModel>()

    private fun treeViewModel() = TreeViewModel(
        people,
        links,
        db.tagDao(),
        db.layoutPositionDao(),
        AppSettings(ApplicationProvider.getApplicationContext()),
        ConnectionSaver(links, db.personDao())
    ).also { open += it }

    // The view model's own writes run on Main, which a blocked test thread never gets to.
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    /** View models left running would still use Main while it is being put back. */
    @After fun close() {
        runBlocking { open.forEach { it.viewModelScope.coroutineContext.job.cancelAndJoin() } }
        db.close()
        Dispatchers.resetMain()
    }

    private suspend fun add(p: Person, birthYear: Int? = null, family: Boolean = false) = p.also {
        people.save(
            PersonDetails(
                it,
                tags = listOfNotNull(PersonTag(p.id, FAMILY_TAG_ID).takeIf { family }),
                dates = listOfNotNull(
                    birthYear?.let { y ->
                        ImportantDate(personId = p.id, type = DateType.BIRTHDAY, day = 1, month = 1, year = y)
                    }
                )
            )
        )
    }

    @Test
    fun labelsPreferTheFirstNickname() {
        assertEquals("Ammamma", treeLabel(Person(firstName = "Kamala", nicknames = " Ammamma, Amma ")))
        assertEquals("Kamala", treeLabel(Person(firstName = "Kamala", nicknames = " ")))
        assertEquals("Rao", treeLabel(Person(lastName = "Rao")))
    }

    @Test
    fun showsFamilyOnlyWithOlderSiblingsFirst() = runBlocking {
        val me = add(Person(firstName = "Arjun", isMe = true), 1994)
        val mom = add(Person(firstName = "Lakshmi"))
        // Alphabetically Zara comes after Arjun, but she's older so she goes first.
        val older = add(Person(firstName = "Zara"), 1990)
        val pal = add(Person(firstName = "Kabir"))
        listOf(
            Relationship(personA = mom.id, personB = me.id, type = PARENT),
            Relationship(personA = mom.id, personB = older.id, type = PARENT),
            Relationship(personA = me.id, personB = pal.id, type = KNOWS)
        ).forEach { links.save(it) }

        val state = treeViewModel().state.filterNotNull().first()
        assertEquals(setOf(me.id, mom.id, older.id), state.nodes.keys)
        assertTrue(state.layout.x.getValue(older.id) < state.layout.x.getValue(me.id))
        assertEquals(me.id, state.meId)
    }

    @Test
    fun descendantsModeAndFoldsChangeWhoIsShown() = runBlocking {
        val me = add(Person(firstName = "Arjun", isMe = true))
        val mom = add(Person(firstName = "Lakshmi"))
        val gran = add(Person(firstName = "Kamala"))
        val kid = add(Person(firstName = "Anika"))
        listOf(gran to mom, mom to me, me to kid).forEach { (a, b) ->
            links.save(Relationship(personA = a.id, personB = b.id, type = PARENT))
        }
        val vm = treeViewModel()

        vm.show(TreeMode.DESCENDANTS, mom.id)
        assertEquals(setOf(mom.id, me.id, kid.id), vm.state.filterNotNull().first { it.root == mom.id }.nodes.keys)

        vm.show(TreeMode.ME)
        vm.fold(me.id, Fold.UP)
        val folded = vm.state.filterNotNull().first { it.view.folds.isNotEmpty() && it.root == me.id }
        assertEquals(setOf(me.id, kid.id), folded.nodes.keys)
        assertEquals(mapOf(me.id to 2), folded.hidden)
    }

    @Test
    fun familyOutsideYourTreeWaitsInTheDrawerThenIsPlacedAndJoins() = runBlocking {
        val me = add(Person(firstName = "Arjun", isMe = true))
        val x = add(Person(firstName = "Xavier"), family = true)
        val y = add(Person(firstName = "Yamini"), family = true)
        add(Person(firstName = "Kabir"))
        links.save(Relationship(personA = y.id, personB = x.id, type = SPOUSE))
        val vm = treeViewModel()

        val start = withTimeout(5_000) { vm.state.filterNotNull().first() }
        assertEquals(setOf(x.id, y.id), start.drawer.map { it.person.id }.toSet())
        assertEquals(setOf(me.id), start.nodes.keys)

        vm.place(x.id, 5f, 2f)
        val placed = withTimeout(5_000) { vm.state.filterNotNull().first { it.positions.isNotEmpty() } }
        assertEquals(setOf(me.id, x.id, y.id), placed.nodes.keys)
        assertTrue(placed.drawer.isEmpty())
        assertEquals(5f to 2f, placed.positions[x.id])

        assertEquals(null, vm.link(x, me.id, RelationChoice(SIBLING), null, emptyList()))
        val joined = withTimeout(5_000) { vm.state.filterNotNull().first { x.id in it.family } }
        assertTrue(joined.smallTrees.isEmpty())
        assertEquals(setOf(me.id, x.id, y.id), joined.layout.x.keys)
    }

    @Test
    fun aSmallTreeDroppedOnSomeoneSlidesClearOfThem() = runBlocking {
        val me = add(Person(firstName = "Arjun", isMe = true))
        val x = add(Person(firstName = "Xavier"), family = true)
        val y = add(Person(firstName = "Yamini"), family = true)
        links.save(Relationship(personA = y.id, personB = x.id, type = SPOUSE))
        val vm = treeViewModel()
        val start = withTimeout(5_000) { vm.state.filterNotNull().first() }
        val mine = start.layout.x.getValue(me.id) to start.layout.generation.getValue(me.id).toFloat()

        vm.place(x.id, mine.first + 0.2f, mine.second - 0.3f)
        val placed = withTimeout(5_000) { vm.state.filterNotNull().first { it.positions.isNotEmpty() } }
        for (id in listOf(x.id, y.id)) {
            val (px, py) = placed.positions.getValue(id)
            assertEquals(mine.second, py)
            assertTrue("$id lands on me at $px", kotlin.math.abs(px - mine.first) >= 1.5f)
        }
    }

    @Test
    fun placingShowsAtOnceWhereItSaysAndTheLastMoveWins() = runBlocking {
        add(Person(firstName = "Arjun", isMe = true))
        val x = add(Person(firstName = "Xavier"), family = true)
        val vm = treeViewModel()
        withTimeout(5_000) { vm.state.filterNotNull().first() }

        val first = vm.place(x.id, 5f, 2f)
        val second = vm.place(x.id, 9f, 3f)
        assertEquals(9f to 3f, second)
        val placed = withTimeout(5_000) { vm.state.filterNotNull().first { it.positions[x.id] == second } }
        assertTrue(first != second)
        assertEquals(setOf(x.id), placed.positions.keys)
        assertTrue(placed.drawer.isEmpty())
    }

    @Test
    fun theLastOfManyQuickMovesIsTheOneSaved() = runBlocking {
        add(Person(firstName = "Arjun", isMe = true))
        val x = add(Person(firstName = "Xavier"), family = true)
        val vm = treeViewModel()
        withTimeout(5_000) { vm.state.filterNotNull().first() }
        repeat(20) { i ->
            vm.place(x.id, 5f + i, 2f)
            val last = vm.place(x.id, 9f + i, 3f)
            // Well under the time an unfinished move is kept, so an older one can't hide behind it.
            withTimeout(2_000) { vm.state.filterNotNull().first { it.positions[x.id] == last } }
            val rows = db.layoutPositionDao().observe("island").map { r -> r.map { it.x to it.y } }
            withTimeout(2_000) { rows.first { it == listOf(last) } }
        }
    }
}
