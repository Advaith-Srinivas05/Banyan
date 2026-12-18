package io.github.advaithsrinivas05.banyan.data

import androidx.room3.Room
import androidx.test.core.app.ApplicationProvider
import io.github.advaithsrinivas05.banyan.data.db.Address
import io.github.advaithsrinivas05.banyan.data.db.BanyanDatabase
import io.github.advaithsrinivas05.banyan.data.db.ContactLink
import io.github.advaithsrinivas05.banyan.data.db.Email
import io.github.advaithsrinivas05.banyan.data.db.ImportantDate
import io.github.advaithsrinivas05.banyan.data.db.Interaction
import io.github.advaithsrinivas05.banyan.data.db.InteractionSource
import io.github.advaithsrinivas05.banyan.data.db.InteractionType
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.PersonDetails
import io.github.advaithsrinivas05.banyan.data.db.Phone
import io.github.advaithsrinivas05.banyan.data.db.SeedFamilyTag
import io.github.advaithsrinivas05.banyan.data.repo.KeepInTouchRepository
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.domain.DateType
import io.github.advaithsrinivas05.banyan.domain.Direction
import io.github.advaithsrinivas05.banyan.domain.PhoneEvent
import io.github.advaithsrinivas05.banyan.domain.SeenEvent
import io.github.advaithsrinivas05.banyan.domain.SourceEvent
import io.github.advaithsrinivas05.banyan.domain.YearlyDay
import io.github.advaithsrinivas05.banyan.testSync
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PhoneSyncDaoTest {
    private val db =
        Room
            .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), BanyanDatabase::class.java)
            .addCallback(SeedFamilyTag)
            .build()
    private val dao = db.phoneSyncDao()
    private val people = PersonRepository(db.personDao())
    private val keep = KeepInTouchRepository(db)
    private val asha = Person(firstName = "Asha")

    @After fun close() = db.close()

    private fun details() = runBlocking { people.details(asha.id).first()!! }

    @Test
    fun contactCopyRefreshesSkipsOwnValuesAndBecomesOwnWhenDetached() = runBlocking {
        people.save(PersonDetails(asha, phones = listOf(Phone(personId = asha.id, number = "+91 98450 12345"))))
        val phones = listOf("098450 12345" to "Mobile", "080 2222 3333" to "Home")
        dao.syncContact(asha.id, "k", phones, listOf("a@x.com" to null), YearlyDay(5, 17, 1990))
        val first = details()
        assertEquals(listOf(null, "k"), first.phones.sortedBy { it.contactKey }.map { it.contactKey })
        val birthday = first.dates.single()
        assertEquals("k", birthday.contactKey)

        // The birthday keeps its id and reminder setting when the contact changes.
        people.saveDate(birthday.copy(reminderEnabled = false))
        dao.syncContact(asha.id, "k", listOf("080 2222 4444" to "Home"), emptyList(), YearlyDay(5, 18, 1990))
        val second = details()
        assertEquals(setOf("+91 98450 12345", "080 2222 4444"), second.phones.map { it.number }.toSet())
        assertEquals(emptyList<String>(), second.emails.map { it.address })
        assertEquals(listOf(Triple(birthday.id, 18, false)), second.dates.map { Triple(it.id, it.day, it.reminderEnabled) })

        dao.detach(null)
        val third = details()
        assertEquals(listOf(null, null), third.phones.map { it.contactKey })
        assertNull(third.dates.single().contactKey)
        // Now it's Banyan's own, so syncing again doesn't duplicate it.
        dao.syncContact(asha.id, "k", listOf("080 2222 4444" to "Home"), emptyList(), YearlyDay(5, 18, 1990))
        assertEquals(2, details().phones.size)
        assertEquals(1, details().dates.size)
    }

    @Test
    fun ownBirthdayWinsOverTheContactsUntilTheyAreMerged() = runBlocking {
        people.save(PersonDetails(asha, dates = listOf(ImportantDate(personId = asha.id, type = DateType.BIRTHDAY, day = 1, month = 1))))
        dao.syncContact(asha.id, "k", emptyList(), emptyList(), YearlyDay(5, 17, null))
        assertEquals(listOf(1), details().dates.map { it.day })
        val own = details().dates.single()
        dao.syncContact(asha.id, "k", emptyList(), emptyList(), YearlyDay(5, 17, null), phoneWins = true)
        assertEquals(listOf(Triple(own.id, 17, null)), details().dates.map { Triple(it.id, it.day, it.contactKey) })
    }

    @Test
    fun addressesAndEventsComeInKeepingEventRowsAndSkippingOwnValues() = runBlocking {
        val own = Address(personId = asha.id, value = "12 MG Road")
        val anniversary = ImportantDate(personId = asha.id, type = DateType.ANNIVERSARY, day = 4, month = 6)
        people.save(PersonDetails(asha, addresses = listOf(own), dates = listOf(anniversary)))
        val events = listOf(
            PhoneEvent(DateType.ANNIVERSARY, null, YearlyDay(6, 4, null)),
            PhoneEvent(DateType.CUSTOM, "Other", YearlyDay(1, 2, null))
        )
        dao.syncContact(asha.id, "k", emptyList(), emptyList(), null, listOf("12  mg road" to "Home", "Office" to "Work"), events)
        assertEquals(setOf(null to "12 MG Road", "k" to "Office"), details().addresses.map { it.contactKey to it.value }.toSet())
        val other = details().dates.single { it.contactKey == "k" }
        assertEquals(DateType.CUSTOM to 2, other.type to other.day)

        val moved = listOf(PhoneEvent(DateType.CUSTOM, "other", YearlyDay(1, 9, null)))
        dao.syncContact(asha.id, "k", emptyList(), emptyList(), null, emptyList(), moved)
        assertEquals(listOf("12 MG Road"), details().addresses.map { it.value })
        assertEquals(listOf(other.id to 9), details().dates.filter { it.contactKey == "k" }.map { it.id to it.day })
    }

    @Test
    fun numbersBanyanWroteToThePhoneAreReplacedWhenThePhoneChangesThem() = runBlocking {
        people.save(
            PersonDetails(
                asha,
                phones = listOf(Phone(personId = asha.id, number = "98450 12345"), Phone(personId = asha.id, number = "080 1111")),
                emails = listOf(Email(personId = asha.id, address = "a@x.com"))
            )
        )
        // Only what's on the contact is adopted; 080 1111 never reached it, so it stays Banyan's.
        dao.adopt(asha.id, "k", listOf("+91 98450 12345" to null), listOf("A@x.com" to null), emptyList())
        dao.syncContact(asha.id, "k", listOf("98450 99999" to "Mobile"), emptyList(), null)
        assertEquals(setOf("98450 99999", "080 1111"), details().phones.map { it.number }.toSet())
        assertEquals(emptyList<String>(), details().emails.map { it.address })
    }

    @Test
    fun shortNumbersAreAdoptedAndReplacedToo() = runBlocking {
        people.save(PersonDetails(asha, phones = listOf(Phone(personId = asha.id, number = "1235"))))
        dao.adopt(asha.id, "k", listOf("12 35" to null), emptyList(), emptyList())
        dao.syncContact(asha.id, "k", listOf("123564" to null), emptyList(), null)
        assertEquals(listOf("123564"), details().phones.map { it.number })
    }

    @Test
    fun adoptingPullMakesSharedValuesTheContactsCopy() = runBlocking {
        people.save(PersonDetails(asha, phones = listOf(Phone(personId = asha.id, number = "98450 12345"))))
        dao.syncContact(asha.id, "k", listOf("98450 12345" to "Mobile"), emptyList(), null, adopt = true)
        assertEquals(listOf("k"), details().phones.map { it.contactKey })
        dao.syncContact(asha.id, "k", listOf("98450 99999" to "Mobile"), emptyList(), null, adopt = true)
        assertEquals(listOf("98450 99999"), details().phones.map { it.number })
    }

    @Test
    fun aContactsNewKeyMovesItsLinkAndCopies() = runBlocking {
        people.save(PersonDetails(asha))
        db.contactLinkDao().upsert(ContactLink(asha.id, "0r5-Asha", 5))
        dao.syncContact(asha.id, "0r5-Asha", listOf("080 2222 3333" to "Home"), emptyList(), YearlyDay(5, 17, null))
        dao.setPhoto(asha.id, "p.jpg", "0r5-Asha:7")
        dao.rekey("0r5-Asha", "3145i9")
        assertEquals(listOf(ContactLink(asha.id, "3145i9", 5)), db.contactLinkDao().all())
        val d = details()
        assertEquals(listOf("3145i9"), d.phones.map { it.contactKey })
        assertEquals(listOf("3145i9"), d.dates.map { it.contactKey })
        assertEquals("3145i9:7", d.person.contactPhoto)
    }

    @Test
    fun turningSyncOffKeepsTheCopyAsBanyansOwn() = runBlocking {
        people.save(PersonDetails(asha))
        db.contactLinkDao().upsert(ContactLink(asha.id, "k", 5))
        dao.syncContact(asha.id, "k", listOf("080 2222 3333" to "Home"), emptyList(), null)
        testSync(db).setSync(asha.id, "k", on = false)
        assertEquals(listOf(false), db.contactLinkDao().all().map { it.sync })
        assertEquals(listOf(null), details().phones.map { it.contactKey })
    }

    @Test
    fun unansweredCallsDontCountAndDeletedImportsStayDeleted() = runBlocking {
        people.save(PersonDetails(asha))
        fun call(id: String, at: Long, seconds: Int?, source: InteractionSource) = Interaction(
            id = id,
            personId = asha.id,
            type = InteractionType.CALL,
            timestamp = at,
            source = source,
            direction = Direction.IN,
            durationSec = seconds
        )
        dao.upsert(
            listOf(
                call("manual", 100, null, InteractionSource.MANUAL),
                call("call:1:a", 200, 30, InteractionSource.CALL_LOG),
                call("call:2:a", 300, 0, InteractionSource.CALL_LOG)
            )
        )
        assertEquals(200L, keep.lastContacts.first()[asha.id])

        keep.delete("call:1:a")
        assertEquals(listOf("call:1:a"), dao.skips())
        assertEquals(100L, keep.lastContacts.first()[asha.id])

        dao.deleteImported()
        assertEquals(emptyList<String>(), dao.skips())
        assertEquals(listOf("manual"), keep.forPerson(asha.id).first().map { it.id })
    }

    @Test
    fun sharedAnniversaryGoesOnBothAndFollowsRematchAndUnmatch() = runBlocking {
        val ravi = Person(firstName = "Ravi")
        val kavya = Person(firstName = "Kavya")
        listOf(asha, ravi, kavya).forEach { people.save(PersonDetails(it)) }
        val sync = testSync(db)
        val event = SourceEvent("ev", "cal:1", "Asha and Ravi", YearlyDay(11, 22, 2009))
        fun seen() = runBlocking {
            dao.seen().single().let { SeenEvent(it.key, it.source, it.title, it.fingerprint, it.dateId, it.partnerDateId) }
        }

        sync.match(event, asha.id, DateType.ANNIVERSARY, true, ravi.id)
        val first = seen()
        assertEquals(listOf(asha.id, ravi.id), listOf(first.dateId, first.partnerDateId).map { dao.date(it!!)!!.personId })

        // Swapping the partner keeps the second date's id; dropping them deletes it.
        sync.rematch(event, first, asha.id, DateType.ANNIVERSARY, true, kavya.id)
        assertEquals(kavya.id, dao.date(first.partnerDateId!!)!!.personId)
        sync.rematch(event, seen(), asha.id, DateType.BIRTHDAY, false, null)
        assertNull(dao.date(first.partnerDateId!!))
        assertNull(seen().partnerDateId)

        sync.unmatch(seen())
        assertNull(dao.date(first.dateId!!))
        assertEquals(0, dao.seen().size)
    }
}
