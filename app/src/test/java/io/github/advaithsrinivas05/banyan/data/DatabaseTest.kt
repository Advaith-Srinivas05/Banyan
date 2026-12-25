package io.github.advaithsrinivas05.banyan.data

import androidx.room3.Room
import androidx.test.core.app.ApplicationProvider
import io.github.advaithsrinivas05.banyan.data.db.BanyanDatabase
import io.github.advaithsrinivas05.banyan.data.db.FAMILY_TAG_ID
import io.github.advaithsrinivas05.banyan.data.db.ImportantDate
import io.github.advaithsrinivas05.banyan.data.db.Interaction
import io.github.advaithsrinivas05.banyan.data.db.InteractionType
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.PersonDetails
import io.github.advaithsrinivas05.banyan.data.db.PersonTag
import io.github.advaithsrinivas05.banyan.data.db.Phone
import io.github.advaithsrinivas05.banyan.data.db.Relationship
import io.github.advaithsrinivas05.banyan.data.db.SeedFamilyTag
import io.github.advaithsrinivas05.banyan.data.db.Tag
import io.github.advaithsrinivas05.banyan.data.repo.GroupRepository
import io.github.advaithsrinivas05.banyan.data.repo.KeepInTouchRepository
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.data.repo.RelationshipRepository
import io.github.advaithsrinivas05.banyan.domain.DAY_MS
import io.github.advaithsrinivas05.banyan.domain.DateType
import io.github.advaithsrinivas05.banyan.domain.LinkProblem
import io.github.advaithsrinivas05.banyan.domain.RelationType
import io.github.advaithsrinivas05.banyan.domain.SNOOZE_FOREVER
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

// Unencrypted: SQLCipher's native library can't load on the JVM. Encryption is covered by an instrumented test.
@RunWith(RobolectricTestRunner::class)
class DatabaseTest {
    private val db =
        Room
            .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), BanyanDatabase::class.java)
            .addCallback(SeedFamilyTag)
            .build()
    private val people = PersonRepository(db.personDao())
    private val relationships = RelationshipRepository(db)
    private val groups = GroupRepository(db)

    @After fun close() = db.close()

    private fun person(name: String, isMe: Boolean = false) =
        Person(firstName = name, isMe = isMe).also { runBlocking { people.save(PersonDetails(it)) } }

    @Test
    fun savesAndReplacesAllFields() = runBlocking {
        val p = Person(firstName = "Asha")
        people.save(
            PersonDetails(
                p,
                phones = listOf(Phone(personId = p.id, number = "1"), Phone(personId = p.id, number = "2")),
                dates = listOf(ImportantDate(personId = p.id, type = DateType.BIRTHDAY, day = 3, month = 4)),
                tags = listOf(PersonTag(p.id, FAMILY_TAG_ID))
            ),
            now = 100
        )
        val saved = people.details(p.id).first()!!
        assertEquals(2, saved.phones.size)
        assertEquals(1, saved.dates.size)
        assertEquals(100L, saved.person.createdAt)

        people.save(saved.copy(phones = saved.phones.take(1), tags = emptyList()), now = 200)
        val edited = people.details(p.id).first()!!
        assertEquals(listOf("1"), edited.phones.map { it.number })
        assertTrue(edited.tags.isEmpty())
        assertEquals(100L, edited.person.createdAt)
        assertEquals(200L, edited.person.updatedAt)
    }

    @Test
    fun addsANumberFromThePeekSheet() = runBlocking {
        val p = person("Raj")
        people.addPhone(p.id, " +91 98450 12345 ")
        assertEquals(listOf("+91 98450 12345"), people.details(p.id).first()!!.phones.map { it.number })
    }

    @Test
    fun knowingAndNotKnowingReplaceEachOther() = runBlocking {
        val a = person("Raj")
        val b = person("Leo")
        relationships.save(Relationship(personA = a.id, personB = b.id, type = RelationType.KNOWS))
        relationships.save(Relationship(personA = b.id, personB = a.id, type = RelationType.NOT_KNOWS))
        assertEquals(listOf(RelationType.NOT_KNOWS), relationships.all().first().map { it.type })
        relationships.save(Relationship(personA = a.id, personB = b.id, type = RelationType.KNOWS))
        assertEquals(listOf(RelationType.KNOWS), relationships.all().first().map { it.type })
    }

    @Test(expected = IllegalArgumentException::class)
    fun requiresANameOrNickname() = runBlocking { people.save(PersonDetails(Person(firstName = " "))) }

    @Test
    fun onlyOnePersonIsMe() = runBlocking {
        person("A", isMe = true)
        val b = person("B", isMe = true)
        assertEquals(b.id, people.me().first()!!.id)
    }

    @Test
    fun editingAPersonKeepsTheirRelationships() = runBlocking {
        val mom = person("Mom")
        val me = person("Me")
        assertNull(relationships.save(Relationship(personA = me.id, personB = mom.id, type = RelationType.CHILD)))
        people.save(PersonDetails(mom.copy(lastName = "R")))
        val stored = relationships.all().first().single()
        assertEquals(listOf(mom.id, me.id, RelationType.PARENT), listOf(stored.personA, stored.personB, stored.type))
    }

    @Test
    fun rejectsDuplicateAndContradictoryRelationships() = runBlocking {
        val mom = person("Mom")
        val me = person("Me")
        val link = Relationship(personA = mom.id, personB = me.id, type = RelationType.PARENT)
        assertNull(relationships.save(link))
        assertEquals(
            LinkProblem.DUPLICATE,
            relationships.save(Relationship(personA = me.id, personB = mom.id, type = RelationType.CHILD))
        )
        assertEquals(
            LinkProblem.CONTRADICTION,
            relationships.save(Relationship(personA = me.id, personB = mom.id, type = RelationType.PARENT))
        )
        assertNull(relationships.save(link.copy(startDate = "2001")))
        assertEquals(1, relationships.all().first().size)
    }

    @Test
    fun knowsAndGroupLinksComeAndGo() = runBlocking {
        val a = person("A")
        val b = person("B")
        val friends = Tag(name = "Friends", color = 1)
        groups.save(friends)
        assertNull(relationships.save(Relationship(personA = b.id, personB = a.id, type = RelationType.KNOWS)))
        groups.linkToGroup(a.id, friends.id)
        groups.linkToGroup(a.id, friends.id)
        assertEquals(1, groups.groupLinks().first().size)
        relationships.unlink(a.id, b.id, RelationType.KNOWS)
        groups.unlinkFromGroup(a.id, friends.id)
        assertTrue(relationships.all().first().isEmpty())
        assertTrue(groups.groupLinks().first().isEmpty())
        assertTrue(Tag(name = "Gym", color = 1).everyoneKnows)
    }

    @Test
    fun deletingAPersonCascades() = runBlocking {
        val a = person("A")
        val b = person("B")
        relationships.save(Relationship(personA = a.id, personB = b.id, type = RelationType.KNOWS))
        people.delete(a.id)
        assertTrue(relationships.all().first().isEmpty())
    }

    @Test
    fun familyTagIsSeededAndCannotBeDeleted() = runBlocking {
        db.tagDao().delete(FAMILY_TAG_ID)
        assertEquals(listOf("Family"), db.tagDao().observeAll().first().map { it.name })
    }

    @Test
    fun handlesTwoThousandPeople() = runBlocking {
        repeat(2_000) { i ->
            val p = Person(firstName = "Person $i")
            people.save(
                PersonDetails(p, phones = listOf(Phone(personId = p.id, number = "$i")), tags = listOf(PersonTag(p.id, FAMILY_TAG_ID)))
            )
        }
        val start = System.nanoTime()
        val all = people.people().first()
        val ms = (System.nanoTime() - start) / 1_000_000
        assertEquals(2_000, all.size)
        // Generous bound for slow CI machines; this guards against accidental N+1 queries, not tuning.
        assertTrue("Loading 2,000 people took $ms ms", ms < 1_000)
    }

    @Test
    fun addingMembersTwiceKeepsOneRowAndRemovingTakesItOut() = runBlocking {
        val a = person("Asha")
        val b = person("Ben")
        val friends = Tag(name = "Friends", color = 1)
        groups.save(friends)
        groups.addMembers(friends.id, listOf(a.id, b.id))
        groups.addMembers(friends.id, listOf(a.id))
        assertEquals(2, people.personTags().first().count { it.tagId == friends.id })
        groups.removeMember(friends.id, a.id)
        assertEquals(listOf(b.id), people.personTags().first().filter { it.tagId == friends.id }.map { it.personId })
    }

    @Test
    fun deletingAGroupCanKeepItsSubGroupsAsGroups() = runBlocking {
        val friends = Tag(name = "Friends", color = 1)
        val college = Tag(name = "College", color = 2, parentTagId = friends.id)
        val work = Tag(name = "Work", color = 3)
        val lunch = Tag(name = "Lunch", color = 4, parentTagId = work.id)
        listOf(friends, college, work, lunch).forEach { groups.save(it) }
        groups.delete(friends.id, keepSubGroups = true)
        groups.delete(work.id, keepSubGroups = false)
        val left = groups.all().first()
        assertEquals(setOf("Family", "College"), left.map { it.name }.toSet())
        assertNull(left.first { it.name == "College" }.parentTagId)
    }

    @Test
    fun familyCantBeDeleted() = runBlocking {
        groups.delete(FAMILY_TAG_ID, keepSubGroups = false)
        assertTrue(groups.all().first().any { it.id == FAMILY_TAG_ID })
    }

    @Test
    fun keepInTouchFollowsGroupsUntilOverriddenOrTurnedOff() = runBlocking {
        val keep = KeepInTouchRepository(db)
        val friends = Tag(name = "Friends", color = 1)
        val college = Tag(name = "College", color = 2, parentTagId = friends.id)
        groups.save(friends)
        groups.save(college)
        val a = person("Asha")
        val b = person("Bala")
        groups.addMembers(college.id, listOf(a.id, b.id))
        keep.setGroup(friends.id, 30)
        // Sub-group members count as being in the parent.
        assertEquals(30, keep.state.first().intervals[a.id]?.days)
        keep.setPerson(a.id, 7)
        assertEquals(7, keep.state.first().intervals[a.id]?.days)
        val old = keep.turnOff(b.id)
        assertNull(keep.state.first().intervals[b.id])
        keep.restore(b.id, old)
        assertEquals(30, keep.state.first().intervals[b.id]?.days)
        keep.setGroup(friends.id, null)
        assertNull(keep.state.first().intervals[b.id])
    }

    @Test
    fun snoozingKeepsSomeoneListedAndEndingItLeavesNoRule() = runBlocking {
        val keep = KeepInTouchRepository(db)
        val a = person("Asha")
        groups.addMembers(FAMILY_TAG_ID, listOf(a.id))
        keep.setGroup(FAMILY_TAG_ID, 7)
        val later = System.currentTimeMillis() + 30 * DAY_MS
        keep.snooze(a.id, SNOOZE_FOREVER)
        assertTrue(keep.state.first().overdue(later).single().snoozed)
        keep.snooze(a.id, null)
        assertTrue(keep.state.first().personRules.isEmpty())
        assertEquals(false, keep.state.first().overdue(later).single().snoozed)
    }

    @Test
    fun aSharedCatchUpIsEditedAndDeletedForEveryone() = runBlocking {
        val keep = KeepInTouchRepository(db)
        val (a, b, c) = listOf("Asha", "Bala", "Chitra").map { person(it) }
        val meet = Interaction(personId = a.id, type = InteractionType.MEET, timestamp = 100)
        val logged = keep.logTogether(meet, listOf(a.id, b.id))
        assertEquals(mapOf(a.id to 100L, b.id to 100L), keep.lastContacts.first())
        assertEquals(logged.toSet(), keep.sharedBy(a.id).first().toSet())
        assertEquals(logged.toSet(), keep.together(logged.last()).toSet())

        // Chitra takes Bala's place, and it was a day later.
        val changed = keep.logTogether(meet.copy(timestamp = 200), listOf(a.id, c.id), logged)
        assertEquals(logged.first().let { it.id to it.sharedId }, changed.first().let { it.id to it.sharedId })
        assertEquals(mapOf(a.id to 200L, c.id to 200L), keep.lastContacts.first())

        keep.deleteTogether(changed)
        assertEquals(emptyMap<String, Long>(), keep.lastContacts.first())
        keep.restoreTogether(changed)
        assertEquals(2, keep.together(changed.first()).size)

        // With one person left it's shared with nobody.
        val alone = keep.logTogether(meet, listOf(a.id), changed).single()
        assertEquals(null, alone.sharedId)
        assertEquals(emptyList<Interaction>(), keep.sharedBy(a.id).first())
        assertEquals(listOf(alone), keep.together(alone))
    }

    @Test
    fun notesDontCountAsTalking() = runBlocking {
        val keep = KeepInTouchRepository(db)
        val a = person("Asha")
        keep.log(Interaction(personId = a.id, type = InteractionType.CALL, timestamp = 100))
        keep.log(Interaction(personId = a.id, type = InteractionType.NOTE, timestamp = 200))
        assertEquals(mapOf(a.id to 100L), keep.lastContacts.first())
    }
}
