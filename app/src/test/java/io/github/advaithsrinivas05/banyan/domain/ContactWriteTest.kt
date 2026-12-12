package io.github.advaithsrinivas05.banyan.domain

import io.github.advaithsrinivas05.banyan.data.db.Address
import io.github.advaithsrinivas05.banyan.data.db.Email
import io.github.advaithsrinivas05.banyan.data.db.ImportantDate
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.PersonDetails
import io.github.advaithsrinivas05.banyan.data.db.Phone
import io.github.advaithsrinivas05.banyan.data.repo.contactWanted
import org.junit.Assert.assertEquals
import org.junit.Test

class ContactWriteTest {
    private fun row(id: Long, kind: ContactKind, value: String, writable: Boolean = true) = ExistingRow(id, kind, value, writable)

    @Test
    fun numbersRemovedInBanyanGoAndNewOnesAreAddedOnce() {
        val plan = planWrite(
            listOf(Wanted(ContactKind.PHONE, "+91 98450 12345", "Mobile"), Wanted(ContactKind.PHONE, "080 2222 3333", "Home")),
            listOf(
                row(1, ContactKind.PHONE, "09845012345"),
                row(2, ContactKind.PHONE, "1111111111"),
                row(3, ContactKind.PHONE, "080 22223333", false)
            )
        )
        assertEquals(listOf(2L), plan.delete)
        assertEquals(emptyList<Wanted>(), plan.insert)
    }

    @Test
    fun readOnlyRowsAreNeverDeletedButStillCountAsThere() {
        val rows = listOf(row(1, ContactKind.EMAIL, "a@b.com", writable = false), row(2, ContactKind.EMAIL, "c@d.com"))
        val plan = planWrite(emptyList(), rows)
        assertEquals(listOf(2L), plan.delete)
        val again = planWrite(listOf(Wanted(ContactKind.EMAIL, "A@B.com")), listOf(row(1, ContactKind.EMAIL, "a@b.com", writable = false)))
        assert(again.isEmpty)
    }

    @Test
    fun addressesAreOnlyAdded() {
        val plan = planWrite(listOf(Wanted(ContactKind.ADDRESS, "12 MG Road,  Bengaluru")), listOf(row(1, ContactKind.ADDRESS, "Old flat")))
        assertEquals(emptyList<Long>(), plan.delete)
        assertEquals(listOf("12 MG Road,  Bengaluru"), plan.insert.map { it.value })
    }

    @Test
    fun theNameIsChangedOnWritableRowsAndNeverRemoved() {
        val want = Wanted(ContactKind.NAME, "Asha\nRao")
        val plan = planWrite(listOf(want), listOf(row(1, ContactKind.NAME, "Asha\n"), row(2, ContactKind.NAME, "Asha\n", writable = false)))
        assertEquals(listOf(1L to want), plan.update)
        assert(planWrite(emptyList(), listOf(row(1, ContactKind.NAME, "Asha\n"))).isEmpty)
        assertEquals(listOf(want), planWrite(listOf(want), emptyList()).insert)
    }

    @Test
    fun theBirthdayIsMatchedByDateNotText() {
        val want = Wanted(ContactKind.BIRTHDAY, birthdayValue(YearlyDay(5, 17, 1990)))
        assertEquals("1990-05-17", want.value)
        assertEquals("--05-17", birthdayValue(YearlyDay(5, 17, null)))
        assert(planWrite(listOf(want), listOf(row(1, ContactKind.BIRTHDAY, "19900517"))).isEmpty)
        val changed = planWrite(listOf(want), listOf(row(1, ContactKind.BIRTHDAY, "1991-01-01"), row(2, ContactKind.BIRTHDAY, "--02-02")))
        assertEquals(listOf(1L to want), changed.update)
        assertEquals(listOf(2L), changed.delete)
        assertEquals(listOf(1L), planWrite(emptyList(), listOf(row(1, ContactKind.BIRTHDAY, "1991-01-01"))).delete)
    }

    @Test
    fun theNewerEditWins() {
        // Banyan edited after the last sync and after the phone did.
        assertEquals(SyncWay.PUSH, syncWay(writes = true, personUpdated = 300, contactUpdated = 200, lastSynced = 100))
        // The phone edited after Banyan.
        assertEquals(SyncWay.PULL, syncWay(writes = true, personUpdated = 300, contactUpdated = 400, lastSynced = 100))
        // Neither changed since they last agreed, including Banyan's own write coming back.
        assertEquals(SyncWay.PULL, syncWay(writes = true, personUpdated = 300, contactUpdated = 350, lastSynced = 350))
        // Writing off: always read.
        assertEquals(SyncWay.PULL, syncWay(writes = false, personUpdated = 300, contactUpdated = 200, lastSynced = 100))
    }

    @Test
    fun banyanWritesNameNumbersEmailsBirthdayAndAddresses() {
        val p = Person(firstName = "Asha", lastName = null, notes = "not written")
        val d = PersonDetails(
            p,
            phones = listOf(Phone(personId = p.id, number = "123", label = "Mobile")),
            emails = listOf(Email(personId = p.id, address = "a@b.com", label = "Work")),
            addresses = listOf(Address(personId = p.id, value = "Home")),
            dates = listOf(
                ImportantDate(personId = p.id, type = DateType.BIRTHDAY, day = 2, month = 3, year = null, contactKey = "k"),
                ImportantDate(personId = p.id, type = DateType.BIRTHDAY, day = 1, month = 2, year = 1990),
                ImportantDate(personId = p.id, type = DateType.ANNIVERSARY, day = 1, month = 1)
            )
        )
        assertEquals(
            listOf(
                Wanted(ContactKind.NAME, "Asha\n"),
                Wanted(ContactKind.PHONE, "123", "Mobile"),
                Wanted(ContactKind.EMAIL, "a@b.com", "Work"),
                Wanted(ContactKind.BIRTHDAY, "1990-02-01"),
                Wanted(ContactKind.ADDRESS, "Home")
            ),
            contactWanted(d)
        )
    }
}
