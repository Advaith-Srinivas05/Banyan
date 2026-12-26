package io.github.advaithsrinivas05.banyan.data

import androidx.test.core.app.ApplicationProvider
import io.github.advaithsrinivas05.banyan.data.db.ImportantDate
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.PersonDetails
import io.github.advaithsrinivas05.banyan.data.db.Phone
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.domain.DateType
import io.github.advaithsrinivas05.banyan.testDb
import io.github.advaithsrinivas05.banyan.testSync
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** What Banyan does to the phone's real contacts. */
@RunWith(RobolectricTestRunner::class)
class PhoneContactsTest {
    private val db = testDb()
    private val people = PersonRepository(db.personDao())
    private val settings = AppSettings(ApplicationProvider.getApplicationContext()).apply { setContacts(true) }
    private val sync = testSync(db, settings)

    @After fun close() = db.close()

    private suspend fun person(name: String, vararg numbers: String): Person {
        val p = Person(firstName = name)
        people.save(PersonDetails(p, phones = numbers.map { Phone(personId = p.id, number = it) }))
        return p
    }

    private suspend fun numbers(id: String) = people.details(id).first()!!.phones.map { it.number }.sorted()

    private suspend fun linkOf(id: String) = db.contactLinkDao().all().firstOrNull { it.personId == id }?.lookupKey

    @Test
    fun anEditReachesThePhoneAndLeavesTheRestOfTheContactAlone() = runBlocking {
        val phone = FakeContacts.install()
        val asha = phone.contact("Asha", "98450 11111", birthday = "5/17/1990")
        val other = phone.contact("Ravi", "98450 22222")
        phone.readOnlyCopy(asha, "+91 98450 11111")
        val id = sync.importContact(asha, null, null)!!
        assertEquals("The same number twice comes in once", listOf("98450 11111"), numbers(id))

        val d = people.details(id).first()!!
        people.save(
            d.copy(
                person = d.person.copy(firstName = "Aasha"),
                phones = d.phones.map { if (it.number == "98450 11111") it.copy(number = "98450 33333") else it }
            )
        )
        sync.saved(id)
        assertEquals(
            "The unreadable birthday and WhatsApp's own number stay",
            listOf("+91 98450 11111", "5/17/1990", "98450 33333", "Aasha"),
            phone.rows(asha)
        )
        assertEquals(listOf("98450 22222", "Ravi"), phone.rows(other))
    }

    @Test
    fun withoutLeaveToWriteNothingOnThePhoneChanges() = runBlocking {
        val phone = FakeContacts.install(writing = false)
        val asha = phone.contact("Asha", "98450 11111")
        val id = sync.importContact(asha, null, null)!!
        val d = people.details(id).first()!!
        people.save(d.copy(person = d.person.copy(firstName = "Aasha")))
        sync.saved(id)
        sync.star(id, true)
        sync.createContact(person("Meera").id, null)
        assertTrue(sync.needsWrite(listOf(id)))
        sync.delete(people.details(id).first()!!.person)
        assertEquals(listOf("98450 11111", "Asha"), phone.rows(asha))
        assertFalse(phone.starred(asha))
        assertEquals(listOf(asha), phone.keys())
        assertFalse("Only in Banyan", sync.needsWrite(listOf(person("Dev").id)))
    }

    @Test
    fun aNewPersonIsSavedAsAContactLinkedToThem() = runBlocking {
        val phone = FakeContacts.install()
        val meera = person("Meera", "98450 44444")
        people.saveDate(ImportantDate(personId = meera.id, type = DateType.BIRTHDAY, day = 12, month = 12, year = 1996))
        sync.createContact(meera.id, null)
        val key = phone.keys().single()
        assertEquals(listOf("1996-12-12", "98450 44444", "Meera"), phone.rows(key))
        assertEquals(key, linkOf(meera.id))
        sync.star(meera.id, true)
        assertTrue(phone.starred(key))
    }

    @Test
    fun deletingSomeoneDeletesOnlyTheirContactAndNotOtherAppsCopies() = runBlocking {
        val phone = FakeContacts.install()
        val asha = phone.contact("Asha", "98450 11111")
        val ravi = phone.contact("Ravi", "98450 22222")
        phone.readOnlyCopy(ravi, "+91 98450 22222")
        val saved = listOf(asha, ravi).map { people.details(sync.importContact(it, null, null)!!).first()!!.person }
        sync.delete(saved[1])
        assertEquals(listOf("+91 98450 22222"), phone.rows(ravi))
        assertEquals(listOf("98450 11111", "Asha"), phone.rows(asha))
        sync.delete(saved[0])
        assertEquals(emptyList<String>(), phone.rows(asha))
        assertTrue(people.people().first().isEmpty())
    }

    @Test
    fun turningSyncBackOnKeepsNumbersFromBothSides() = runBlocking {
        val phone = FakeContacts.install()
        val asha = phone.contact("Asha", "98450 11111")
        val id = sync.importContact(asha, null, null)!!
        sync.setSync(id, asha, false)
        people.addPhone(id, "98450 55555")
        sync.saved(id)
        assertEquals("Off, so nothing goes out", listOf("98450 11111", "Asha"), phone.rows(asha))
        sync.setSync(id, asha, true)
        assertEquals(listOf("98450 11111", "98450 55555", "Asha"), phone.rows(asha))
        assertEquals(listOf("98450 11111", "98450 55555"), numbers(id))
    }

    @Test
    fun anUnlinkedPersonStaysUnlinkedUntilLinkedByHand() = runBlocking {
        val phone = FakeContacts.install()
        val asha = phone.contact("Asha", "98450 11111")
        val id = person("Asha", "98450 11111").id
        sync.run()
        assertEquals("A shared number links them", asha, linkOf(id))
        sync.unlink(id, asha)
        sync.run()
        assertEquals(null, linkOf(id))
        sync.link(id, asha)
        assertEquals(asha, linkOf(id))
        assertEquals(emptySet<String>(), settings.unlinked.value)
    }
}
