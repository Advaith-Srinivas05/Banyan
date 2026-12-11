package io.github.advaithsrinivas05.banyan.data

import androidx.room3.Room
import androidx.test.core.app.ApplicationProvider
import io.github.advaithsrinivas05.banyan.data.db.BanyanDatabase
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
import io.github.advaithsrinivas05.banyan.domain.YearlyDay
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
    fun ownBirthdayWinsOverTheContacts() = runBlocking {
        people.save(PersonDetails(asha, dates = listOf(ImportantDate(personId = asha.id, type = DateType.BIRTHDAY, day = 1, month = 1))))
        dao.syncContact(asha.id, "k", emptyList(), emptyList(), YearlyDay(5, 17, null))
        assertEquals(listOf(1), details().dates.map { it.day })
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
}
