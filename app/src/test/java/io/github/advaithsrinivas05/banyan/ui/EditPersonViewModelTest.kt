package io.github.advaithsrinivas05.banyan.ui

import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.FakeCalendars
import io.github.advaithsrinivas05.banyan.data.PhotoStore
import io.github.advaithsrinivas05.banyan.data.db.FAMILY_TAG_ID
import io.github.advaithsrinivas05.banyan.data.db.ImportantDate
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.PersonDetails
import io.github.advaithsrinivas05.banyan.data.db.Phone
import io.github.advaithsrinivas05.banyan.data.repo.ConnectionSaver
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.data.repo.RelationshipRepository
import io.github.advaithsrinivas05.banyan.domain.DateType
import io.github.advaithsrinivas05.banyan.domain.Link
import io.github.advaithsrinivas05.banyan.domain.NEW_PERSON
import io.github.advaithsrinivas05.banyan.domain.RelationType
import io.github.advaithsrinivas05.banyan.domain.Sex
import io.github.advaithsrinivas05.banyan.testDb
import io.github.advaithsrinivas05.banyan.testSender
import io.github.advaithsrinivas05.banyan.testSync
import io.github.advaithsrinivas05.banyan.ui.edit.EditPersonViewModel
import io.github.advaithsrinivas05.banyan.ui.nav.EditPersonRoute
import io.github.advaithsrinivas05.banyan.ui.nav.NewLink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class EditPersonViewModelTest {
    private val db = testDb()
    private val people = PersonRepository(db.personDao())
    private val settings = AppSettings(ApplicationProvider.getApplicationContext())

    private val open = mutableListOf<EditPersonViewModel>()

    private fun viewModel(route: EditPersonRoute = EditPersonRoute()) = EditPersonViewModel(
        route,
        people,
        ConnectionSaver(RelationshipRepository(db), db.personDao()),
        db.tagDao(),
        PhotoStore(ApplicationProvider.getApplicationContext()),
        testSync(db),
        settings,
        testSender(db, settings)
    ).also { open += it }

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    /** View models left running would still use Main while it is being put back. */
    @After
    fun tearDown() {
        runBlocking { open.forEach { it.viewModelScope.coroutineContext.job.cancelAndJoin() } }
        Dispatchers.resetMain()
        db.close()
    }

    @Test
    fun theCamerasFullSizePhotoIsNeverKept() = runBlocking {
        val vm = viewModel()
        listOf(true, false).forEach { taken ->
            vm.cameraFile.writeBytes(byteArrayOf(1))
            vm.loadCapture(taken)
            assertFalse(vm.cameraFile.exists())
        }
    }

    @Test
    fun aDatesCalendarFollowsSettingsUntilPicked() = runBlocking {
        FakeCalendars.install().apply {
            calendar(1, "Family")
            calendar(2, "Trips")
        }
        val (family, trips) = listOf("Family", "Trips").map { "asha@example.com/$it@group" }
        settings.setSending { it.copy(on = true, calendar = family) }
        val p = Person(firstName = "Asha")
        val birthday = ImportantDate("d", p.id, DateType.BIRTHDAY, day = 14, month = 3)
        people.save(PersonDetails(p, dates = listOf(birthday)))
        val vm = viewModel(EditPersonRoute(p.id))
        withTimeout(5_000) { while (vm.form == null || vm.calendars == null) delay(10) }
        fun date() = vm.form!!.dates.single()

        assertEquals(family, vm.calendarOf(date()))
        vm.setCalendar(date(), trips)
        assertEquals(trips, vm.calendarOf(date()))
        vm.save()
        assertEquals(trips, people.details(p.id).first()!!.dates.single().calendar)
        vm.setCalendar(date(), null)
        assertNull(vm.calendarOf(date()))
        vm.setCalendar(date(), family)
        assertNull("Back to following Settings", date().calendar)
    }

    @Test
    fun newPersonIsLinkedOnSave() = runBlocking {
        val mom = Person(firstName = "Mom")
        people.save(PersonDetails(mom))
        val vm = viewModel(EditPersonRoute(link = NewLink(mom.id, RelationType.CHILD)))
        vm.updatePerson { it.copy(firstName = "Kid") }
        val id = vm.save()!!
        val r = RelationshipRepository(db).all().first().single()
        // Stored canonically: Mom PARENT Kid.
        assertEquals(Triple(mom.id, id, RelationType.PARENT), Triple(r.personA, r.personB, r.type))
    }

    @Test
    fun followOnLinksAndSexComeAlongWithANewPerson() = runBlocking {
        val mom = Person(firstName = "Mom")
        val me = Person(firstName = "Me")
        listOf(mom, me).forEach { people.save(PersonDetails(it)) }
        val links = RelationshipRepository(db)
        val also = listOf(Link(mom.id, NEW_PERSON, RelationType.PARENT))
        val vm = viewModel(EditPersonRoute(link = NewLink(me.id, RelationType.SIBLING, sex = Sex.FEMALE, also = also)))
        vm.updatePerson { it.copy(firstName = "Sis") }
        val id = vm.save()!!
        assertEquals(Sex.FEMALE, people.details(id).first()!!.person.sex)
        assertTrue(links.all().first().any { it.personA == mom.id && it.type == RelationType.PARENT })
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
    fun copiedRowsStayMarkedWithContactsOffUntilTheyAreEdited() = runBlocking {
        val asha = Person(firstName = "Asha", contactPhoto = "k:1")
        people.save(PersonDetails(asha, phones = listOf(Phone(personId = asha.id, number = "98450", contactKey = "k"))))
        testSync(db).run()
        assertEquals(listOf("k"), people.details(asha.id).first()!!.phones.map { it.contactKey })

        val vm = viewModel(EditPersonRoute(asha.id))
        withTimeout(5_000) { while (vm.form == null) delay(10) }
        assertFalse(vm.changed)
        vm.save()
        val saved = people.details(asha.id).first()!!
        assertEquals(listOf("98450" to null), saved.phones.map { it.number to it.contactKey })
        assertNull(saved.person.contactPhoto)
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
