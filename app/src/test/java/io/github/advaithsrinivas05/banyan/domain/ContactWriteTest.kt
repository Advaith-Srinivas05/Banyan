package io.github.advaithsrinivas05.banyan.domain

import io.github.advaithsrinivas05.banyan.data.db.Address
import io.github.advaithsrinivas05.banyan.data.db.Email
import io.github.advaithsrinivas05.banyan.data.db.ImportantDate
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.PersonDetails
import io.github.advaithsrinivas05.banyan.data.db.Phone
import io.github.advaithsrinivas05.banyan.data.repo.PhotoStep
import io.github.advaithsrinivas05.banyan.data.repo.contactWanted
import io.github.advaithsrinivas05.banyan.data.repo.photoRemoved
import io.github.advaithsrinivas05.banyan.data.repo.photoStep
import io.github.advaithsrinivas05.banyan.data.repo.withContactNames
import io.github.advaithsrinivas05.banyan.data.system.PhoneContact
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
    fun addressesRemovedInBanyanGoFromThePhoneToo() {
        val plan = planWrite(
            listOf(Wanted(ContactKind.ADDRESS, "12 MG Road,  Bengaluru")),
            listOf(row(1, ContactKind.ADDRESS, "Old flat"), row(2, ContactKind.ADDRESS, "12 mg road, bengaluru"))
        )
        assertEquals(listOf(1L), plan.delete)
        assertEquals(emptyList<Wanted>(), plan.insert)
    }

    @Test
    fun nicknamesAndNotesAreSetButNeverRemoved() {
        val note = Wanted(ContactKind.NOTE, "Likes filter coffee")
        assertEquals(listOf(1L to note), planWrite(listOf(note), listOf(row(1, ContactKind.NOTE, "Old note"))).update)
        assertEquals(listOf(note), planWrite(listOf(note), emptyList()).insert)
        assert(planWrite(emptyList(), listOf(row(1, ContactKind.NOTE, "Old note"), row(2, ContactKind.NICKNAME, "Ammu"))).isEmpty)
    }

    @Test
    fun eventsMatchByLabelAndDate() {
        val anniversary = Wanted(ContactKind.EVENT, "Anniversary\n2010-06-04", "Anniversary")
        val rows = listOf(
            row(1, ContactKind.EVENT, "anniversary\n20100604"),
            row(2, ContactKind.EVENT, "Housewarming\n--01-02"),
            row(3, ContactKind.EVENT, "Other\n--03-03", writable = false)
        )
        val plan = planWrite(listOf(anniversary, Wanted(ContactKind.EVENT, "Other\n--03-03", "Other")), rows)
        assertEquals(listOf(2L), plan.delete)
        assertEquals(emptyList<Wanted>(), plan.insert)
    }

    @Test
    fun thePhonesNameNicknameAndNotesComeInButBlanksNeverClear() {
        val p = Person(firstName = "Lakshmi", nicknames = "Amma", notes = "Ours")
        fun contact(given: String?, nickname: String? = null, note: String? = null) =
            PhoneContact("k", 1, given ?: "Amma", given, null, emptyList(), emptyList(), null, null, nickname = nickname, note = note)
        assertEquals(Person(p.id, "Lakshmi K", null, "Amma", notes = "Ours"), withContactNames(p, contact("Lakshmi K")))
        assertEquals("Theirs", withContactNames(p, contact("Lakshmi", note = "Theirs")).notes)
        assertEquals("Ammu", withContactNames(p, contact("Lakshmi", nickname = "Ammu")).nicknames)
        // Someone known only as Amma here keeps having no name.
        val amma = Person(nicknames = "Amma")
        assertEquals(amma, withContactNames(amma, contact("Amma")))
    }

    @Test
    fun aPhotoRemovedOnEitherSideGoesFromTheOther() {
        val synced = Person(photoPath = "/a.jpg", contactPhoto = "k:1")
        assertEquals(PhotoStep.CLEAR, photoStep(synced, null, force = false))
        assertEquals(PhotoStep.KEEP, photoStep(synced, "k:1", force = false))
        assertEquals(PhotoStep.FETCH, photoStep(synced, "k:2", force = false))
        // Set in Banyan: it wins, unless the two are merged.
        val own = Person(photoPath = "/b.jpg")
        assertEquals(PhotoStep.KEEP, photoStep(own, "k:1", force = false))
        assertEquals(PhotoStep.KEEP, photoStep(own, null, force = false))
        assertEquals(PhotoStep.FETCH, photoStep(own, "k:1", force = true))
        // Removed in Banyan: it isn't fetched again, and the contact loses it on the next write.
        val removed = Person(contactPhoto = "k:1")
        assert(photoRemoved(removed))
        assertEquals(PhotoStep.KEEP, photoStep(removed, "k:1", force = false))
        assert(!photoRemoved(own) && !photoRemoved(Person()))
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
    fun datesBanyanCantReadStayOnThePhone() {
        val rows = listOf(
            row(1, ContactKind.BIRTHDAY, "5/17/1990"),
            row(2, ContactKind.EVENT, "Anniversary\nMay 17"),
            row(3, ContactKind.EVENT, "Other\n1990-02-30")
        )
        assert(planWrite(emptyList(), rows).isEmpty)
        val birthday = Wanted(ContactKind.BIRTHDAY, "1991-01-01")
        assertEquals(WritePlan(emptyList(), emptyList(), listOf(birthday)), planWrite(listOf(birthday), rows))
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
    fun banyanWritesEveryFieldItHolds() {
        val p = Person(firstName = "Asha", lastName = null, nicknames = "Ashu", notes = "Met at college")
        val d = PersonDetails(
            p,
            phones = listOf(Phone(personId = p.id, number = "123", label = "Mobile")),
            emails = listOf(Email(personId = p.id, address = "a@b.com", label = "Work")),
            addresses = listOf(Address(personId = p.id, value = "Home")),
            dates = listOf(
                ImportantDate(personId = p.id, type = DateType.BIRTHDAY, day = 2, month = 3, year = null, contactKey = "k"),
                ImportantDate(personId = p.id, type = DateType.BIRTHDAY, day = 1, month = 2, year = 1990),
                ImportantDate(personId = p.id, type = DateType.ANNIVERSARY, day = 1, month = 1),
                ImportantDate(personId = p.id, type = DateType.CUSTOM, label = "Housewarming", day = 9, month = 9, year = 2020),
                ImportantDate(personId = p.id, type = DateType.DEATH, day = 3, month = 3)
            )
        )
        assertEquals(
            listOf(
                Wanted(ContactKind.NAME, "Asha\n"),
                Wanted(ContactKind.PHONE, "123", "Mobile"),
                Wanted(ContactKind.EMAIL, "a@b.com", "Work"),
                Wanted(ContactKind.BIRTHDAY, "1990-02-01"),
                Wanted(ContactKind.ADDRESS, "Home"),
                Wanted(ContactKind.NICKNAME, "Ashu"),
                Wanted(ContactKind.NOTE, "Met at college"),
                Wanted(ContactKind.EVENT, "Anniversary\n--01-01", "Anniversary"),
                Wanted(ContactKind.EVENT, "Housewarming\n2020-09-09", "Housewarming")
            ),
            contactWanted(d)
        )
    }
}
