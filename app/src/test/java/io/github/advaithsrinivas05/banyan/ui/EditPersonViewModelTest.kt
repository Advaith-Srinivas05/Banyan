package io.github.advaithsrinivas05.banyan.ui

import androidx.room3.Room
import androidx.test.core.app.ApplicationProvider
import io.github.advaithsrinivas05.banyan.data.PhotoStore
import io.github.advaithsrinivas05.banyan.data.db.BanyanDatabase
import io.github.advaithsrinivas05.banyan.data.db.DateType
import io.github.advaithsrinivas05.banyan.data.db.FAMILY_TAG_ID
import io.github.advaithsrinivas05.banyan.data.db.ImportantDate
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.PersonDetails
import io.github.advaithsrinivas05.banyan.data.db.Phone
import io.github.advaithsrinivas05.banyan.data.db.SeedFamilyTag
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.data.repo.RelationshipRepository
import io.github.advaithsrinivas05.banyan.domain.RelationType
import io.github.advaithsrinivas05.banyan.ui.edit.EditPersonViewModel
import io.github.advaithsrinivas05.banyan.ui.nav.EditPersonRoute
import io.github.advaithsrinivas05.banyan.ui.nav.NewLink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class EditPersonViewModelTest {
    private val db =
        Room
            .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), BanyanDatabase::class.java)
            .addCallback(SeedFamilyTag)
            .build()
    private val people = PersonRepository(db.personDao())

    private fun viewModel(route: EditPersonRoute = EditPersonRoute()) =
        EditPersonViewModel(route, people, RelationshipRepository(db), db.tagDao(), PhotoStore(ApplicationProvider.getApplicationContext()))

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        db.close()
    }

    @Test
    fun newPersonIsLinkedOnSave() = runBlocking {
        val mom = Person(firstName = "Mom")
        people.save(PersonDetails(mom))
        val vm = viewModel(EditPersonRoute(link = NewLink(mom.id, RelationType.CHILD)))
        vm.updatePerson { it.copy(firstName = "Kid") }
        val id = vm.save()!!
        val r = RelationshipRepository(db).forPerson(id).first().single()
        // Stored canonically: Mom PARENT Kid.
        assertEquals(Triple(mom.id, id, RelationType.PARENT), Triple(r.personA, r.personB, r.type))
    }

    @Test
    fun blankNameIsRejected() = runBlocking {
        val vm = viewModel()
        vm.updatePerson { it.copy(firstName = "  ") }
        assertNull(vm.save())
        assertTrue(vm.nameError)
    }

    @Test
    fun savesTrimmedFieldsAndDropsBlankRows() = runBlocking {
        val vm = viewModel()
        vm.updatePerson { it.copy(firstName = "  Asha ") }
        vm.update { f ->
            f.copy(
                phones = listOf(
                    Phone(personId = f.person.id, number = " "),
                    Phone(personId = f.person.id, number = " 98450 ", label = " ")
                )
            )
        }
        val saved = people.details(vm.save()!!).first()!!
        assertEquals("Asha", saved.person.firstName)
        assertEquals(listOf("98450"), saved.phones.map { it.number })
        assertNull(saved.phones.single().label)
    }

    @Test
    fun impossibleDateBlocksSave() = runBlocking {
        val vm = viewModel()
        vm.updatePerson { it.copy(nicknames = "Ammu") }
        vm.update { f -> f.copy(dates = listOf(ImportantDate(personId = f.person.id, type = DateType.BIRTHDAY, day = 31, month = 4))) }
        assertNull(vm.save())
        assertTrue(vm.dateError)
    }

    @Test
    fun firstRunFormIsMeWithAnEmptyBirthdayThatIsDroppedIfUnused() = runBlocking {
        val vm = viewModel(EditPersonRoute(asMe = true))
        assertEquals(DateType.BIRTHDAY, vm.form!!.dates.single().type)
        vm.updatePerson { it.copy(firstName = "Asha") }
        vm.save()
        val me = people.me().first()!!
        assertTrue(people.details(me.id).first()!!.dates.isEmpty())
    }

    @Test
    fun tagFromRouteIsPreselected() {
        val vm = viewModel(EditPersonRoute(tagId = FAMILY_TAG_ID))
        assertEquals(listOf(FAMILY_TAG_ID), vm.form!!.tags.map { it.tagId })
    }
}
