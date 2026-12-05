package io.github.advaithsrinivas05.banyan.ui

import androidx.room3.Room
import androidx.test.core.app.ApplicationProvider
import io.github.advaithsrinivas05.banyan.data.db.BanyanDatabase
import io.github.advaithsrinivas05.banyan.data.db.DateType
import io.github.advaithsrinivas05.banyan.data.db.ImportantDate
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.PersonDetails
import io.github.advaithsrinivas05.banyan.data.db.Relationship
import io.github.advaithsrinivas05.banyan.data.db.SeedFamilyTag
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.data.repo.RelationshipRepository
import io.github.advaithsrinivas05.banyan.domain.Fold
import io.github.advaithsrinivas05.banyan.domain.RelationType.FRIEND
import io.github.advaithsrinivas05.banyan.domain.RelationType.PARENT
import io.github.advaithsrinivas05.banyan.ui.tree.TreeMode
import io.github.advaithsrinivas05.banyan.ui.tree.TreeViewModel
import io.github.advaithsrinivas05.banyan.ui.tree.treeLabel
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TreeViewModelTest {
    private val db =
        Room
            .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), BanyanDatabase::class.java)
            .addCallback(SeedFamilyTag)
            .build()
    private val people = PersonRepository(db.personDao())
    private val links = RelationshipRepository(db)

    @After fun close() = db.close()

    private suspend fun add(p: Person, birthYear: Int? = null) = p.also {
        people.save(
            PersonDetails(
                it,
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
            Relationship(personA = me.id, personB = pal.id, type = FRIEND)
        ).forEach { links.save(it) }

        val state = TreeViewModel(people, links, db.tagDao(), db.layoutPositionDao()).state.filterNotNull().first()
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
        val vm = TreeViewModel(people, links, db.tagDao(), db.layoutPositionDao())

        vm.show(TreeMode.DESCENDANTS, mom.id)
        assertEquals(setOf(mom.id, me.id, kid.id), vm.state.filterNotNull().first { it.root == mom.id }.nodes.keys)

        vm.show(TreeMode.ME)
        vm.fold(me.id, Fold.UP)
        val folded = vm.state.filterNotNull().first { it.view.folds.isNotEmpty() && it.root == me.id }
        assertEquals(setOf(me.id, kid.id), folded.nodes.keys)
        assertEquals(mapOf(me.id to 2), folded.hidden)
    }
}
