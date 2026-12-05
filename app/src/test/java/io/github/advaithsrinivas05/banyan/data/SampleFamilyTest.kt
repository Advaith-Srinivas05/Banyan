package io.github.advaithsrinivas05.banyan.data

import androidx.room3.Room
import androidx.test.core.app.ApplicationProvider
import io.github.advaithsrinivas05.banyan.data.db.BanyanDatabase
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.PersonDetails
import io.github.advaithsrinivas05.banyan.data.db.Relationship
import io.github.advaithsrinivas05.banyan.data.db.SeedFamilyTag
import io.github.advaithsrinivas05.banyan.data.db.asFamilyLink
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.data.repo.RelationshipRepository
import io.github.advaithsrinivas05.banyan.domain.RelationType.PARENT
import io.github.advaithsrinivas05.banyan.domain.RelationType.SIBLING
import io.github.advaithsrinivas05.banyan.domain.familyMembers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SampleFamilyTest {
    private val db =
        Room
            .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), BanyanDatabase::class.java)
            .addCallback(SeedFamilyTag)
            .build()

    @After fun close() = db.close()

    @Test
    fun growAddsRelativesAroundTheExistingFamilyAndLinksEveryoneIntoTheTree() = runBlocking {
        val people = PersonRepository(db.personDao())
        val links = RelationshipRepository(db)
        val me = Person(firstName = "Adu", isMe = true).also { people.save(PersonDetails(it)) }
        val mum = Person(firstName = "Lakshmi").also { people.save(PersonDetails(it)) }
        val sis = Person(firstName = "Meera").also { people.save(PersonDetails(it)) }
        links.save(Relationship(personA = mum.id, personB = me.id, type = PARENT))
        links.save(Relationship(personA = me.id, personB = sis.id, type = SIBLING))

        SampleFamily(db, PhotoStore(ApplicationProvider.getApplicationContext())).grow()

        val all = db.personDao().observeAll().first()
        // 3 existing, plus a dad and a partner, 32 relatives, and the sister's partner and child.
        assertEquals(3 + 2 + 32 + 2, all.size)
        val family = familyMembers(me.id, all.map { it.id }.toSet(), db.relationshipDao().observeAll().first().map { it.asFamilyLink() })
        assertEquals(all.size, family.size)
    }
}
